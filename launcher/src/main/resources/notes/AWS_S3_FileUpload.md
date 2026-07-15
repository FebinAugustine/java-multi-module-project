To transition your architecture from Cloudinary to AWS S3 while maintaining the exact same elite standard (asynchronous post-commit deletion, exponential retries, and a dead-letter cron sweep), we leverage the loose coupling we built earlier.
Because we decoupled our layers using the FileStorageService interface, your Controller, Business Service, Async Cleanup Service, and Cron Job code require zero changes. We only need to replace the Cloudinary implementation with an AWS S3 implementation. [1]
Here is the production-ready AWS S3 configuration and implementation using the modern AWS SDK for Java v2. [2, 3, 4]
------------------------------
## 1. AWS S3 Dependencies & Configuration
Add the official AWS S3 v2 SDK dependency to your pom.xml: [5]

<dependency>
    <groupId>software.amazon.awssdk</groupId>
    <artifactId>s3</artifactId>
    <version>2.25.15</version> <!-- Use the latest stable v2 version available -->
</dependency>

Add your S3 credentials and bucket details to application.properties:

aws.access-key=your_aws_access_key
aws.secret-key=your_aws_secret_key
aws.region=us-east-1
aws.bucket-name=your-production-bucket-name

Create a configuration bean to initialize the thread-safe S3Client:

import org.springframework.beans.factory.annotation.Value;import org.springframework.context.annotation.Bean;import org.springframework.context.annotation.Configuration;import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;import software.amazon.awssdk.regions.Region;import software.amazon.awssdk.services.s3.S3Client;

@Configurationpublic class S3Config {

    @Value("${aws.access-key}")
    private String accessKey;

    @Value("${aws.secret-key}")
    private String secretKey;

    @Value("${aws.region}")
    private String region;

    @Bean
    public S3Client s3Client() {
        return S3Client.builder()
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(accessKey, secretKey)
                ))
                .build();
    }
}

------------------------------
## 2. The AWS S3 Storage Implementation
Now, create S3StorageServiceImpl to replace the old Cloudinary implementation.
Unlike Cloudinary, AWS S3 does not automatically optimize or compress images for you on upload. To maintain the exact behavior you requested earlier (compressing files under 2MB down to ~200KB), we reintroduce our custom local compression helper directly inside this implementation layer. [6, 7]

import org.springframework.beans.factory.annotation.Value;import org.springframework.lang.NonNull;import org.springframework.stereotype.Service;import org.springframework.web.multipart.MultipartFile;import software.amazon.awssdk.core.sync.RequestBody;import software.amazon.awssdk.services.s3.S3Client;import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import java.awt.image.BufferedImage;import java.io.*;import java.util.ArrayList;import java.util.Iterator;import java.util.List;import java.util.UUID;import javax.imageio.IIOImage;import javax.imageio.ImageIO;import javax.imageio.ImageWriteParam;import javax.imageio.ImageWriter;import javax.imageio.stream.ImageOutputStream;

@Servicepublic class S3StorageServiceImpl implements FileStorageService {

    private final S3Client s3Client;
    
    @Value("${aws.bucket-name}")
    private String bucketName;
    
    @Value("${aws.region}")
    private String region;

    private static final long MAX_SIZE_BYTES = 2 * 1024 * 1024; // 2MB
    private static final long TARGET_SIZE_BYTES = 200 * 1024;   // 200KB

    public S3StorageServiceImpl(S3Client s3Client) {
        this.s3Client = s3Client;
    }

    @Override
    public String uploadFile(MultipartFile file, String folder) throws IOException {
        validateFile(file);

        String extension = getExtension(file);
        String fileName = UUID.randomUUID().toString().concat(extension);
        String s3Key = folder + "/" + fileName; // S3 treats slashes as virtual folders
        String formatName = extension.substring(1).toLowerCase();

        byte[] finalBytes;

        // Apply your requested 200KB compression logic locally before shipping to AWS S3
        if (file.getSize() > TARGET_SIZE_BYTES && ("jpg".equals(formatName) || "jpeg".equals(formatName))) {
            finalBytes = compressImage(file.getBytes(), formatName, TARGET_SIZE_BYTES);
        } else {
            finalBytes = file.getBytes();
        }

        // Prepare metadata (ensures the browser views the image directly instead of downloading it)
        String contentType = file.getContentType() != null ? file.getContentType() : "image/" + formatName;

        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(s3Key)
                .contentType(contentType)
                .build();

        // Ship bytes to S3 bucket
        s3Client.putObject(putObjectRequest, RequestBody.fromBytes(finalBytes));

        // Construct standard, absolute AWS S3 public endpoint URL
        return String.format("https://%s.s3.%://amazonaws.com", bucketName, region, s3Key);
    }

    @Override
    public List<String> uploadFiles(List<MultipartFile> files, String folder) throws IOException {
        if (files == null || files.isEmpty()) {
            return List.of();
        }

        for (MultipartFile file : files) {
            validateFile(file);
        }

        List<String> urls = new ArrayList<>();
        for (MultipartFile file : files) {
            urls.add(uploadFile(file, folder));
        }
        return urls;
    }

    @Override
    public void deleteFile(String fileUrlOrKey) throws IOException {
        if (fileUrlOrKey == null || fileUrlOrKey.isEmpty()) {
            return;
        }

        // Extract object key if the full HTTP URL was stored in the database
        String s3Key = extractS3Key(fileUrlOrKey);

        try {
            DeleteObjectRequest deleteObjectRequest = DeleteObjectRequest.builder()
                    .bucket(bucketName)
                    .key(s3Key)
                    .build();

            s3Client.deleteObject(deleteObjectRequest);
        } catch (Exception e) {
            // Translate SDK runtime exceptions to IOException to fit interface contract and trigger Spring Retry
            throw new IOException("Failed to delete object from S3: " + s3Key, e);
        }
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File cannot be empty");
        }
        if (file.getSize() > MAX_SIZE_BYTES) {
            throw new IllegalArgumentException("image size too large");
        }
    }

    private String getExtension(MultipartFile file) {
        String originalFileName = file.getOriginalFilename();
        if (originalFileName == null || originalFileName.isEmpty()) {
            throw new IllegalArgumentException("The file contains null or empty names");
        }
        int dotIndex = originalFileName.lastIndexOf('.');
        if (dotIndex == -1) {
            throw new IllegalArgumentException("File must have an extension");
        }
        return originalFileName.substring(dotIndex);
    }

    private byte[] compressImage(byte[] imageBytes, String formatName, long targetSize) throws IOException {
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(imageBytes));
        if (image == null) return imageBytes;

        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName(formatName);
        if (!writers.hasNext()) return imageBytes;
        ImageWriter writer = writers.next();

        ImageWriteParam param = writer.getDefaultWriteParam();
        if (param.canWriteCompressed()) {
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        }

        byte[] resultBytes = imageBytes;
        float quality = 0.9f;

        while (quality > 0.1f) {
            try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
                 ImageOutputStream ios = ImageIO.createImageOutputStream(baos)) {
                writer.setOutput(ios);
                if (param.canWriteCompressed()) {
                    param.setCompressionQuality(quality);
                }
                writer.write(null, new IIOImage(image, null, null), param);
                ios.flush();
                resultBytes = baos.toByteArray();

                if (resultBytes.length <= targetSize) break;
            }
            quality -= 0.1f;
        }
        writer.dispose();
        return resultBytes;
    }

    private String extractS3Key(String urlOrKey) {
        // If it's already a key (e.g. "user_profiles/abc.jpg"), return it
        if (!urlOrKey.startsWith("http")) {
            return urlOrKey;
        }
        // Extract key out of: https://amazonaws.com
        String domainDelimiter = "://";
        int index = urlOrKey.indexOf(domainDelimiter);
        if (index != -1) {
            return urlOrKey.substring(index + domainDelimiter.length());
        }
        return urlOrKey;
    }
}

------------------------------
## What Makes This Seamless?

1. Zero Domain Spillover: Your transactional controllers, database dirty-checking logic, background @Async threads, and dead letter fallback queue system don't notice any shift. They continue calling fileStorageService.uploadFile or .deleteFile, completely unaware that bytes are moving to AWS instead of Cloudinary.
2. Correct Content Type Handling: By explicitly passing .contentType(contentType) to AWS S3, images render natively in browsers when frontend apps reference the URL. Without this configuration, S3 defaults file storage content to binary/octet-stream, forcing browsers to download the image file directly rather than displaying it on-screen. [8]

Ready to proceed to Spring Security endpoint security and role validation rules to secure these asset endpoints?

[1] [https://lowcloud.io](https://lowcloud.io/en/blog/s3-compatible-object-storage)
[2] [https://transloadit.com](https://transloadit.com/devtips/import-files-from-amazon-s3-in-java/)
[3] [https://cloudian.com](https://cloudian.com/blog/scale-your-data-independently-of-compute-with-on-prem-s3-compatible-storage/)
[4] [https://github.com](https://github.com/elastic/elasticsearch-cloud-aws/issues/223)
[5] [https://blog.stackademic.com](https://blog.stackademic.com/download-and-upload-from-to-aws-s3-with-reactive-spring-and-web-flux-ea37d1aff800)
[6] [https://oneuptime.com](https://oneuptime.com/blog/post/2026-01-25-s3-backup-strategies/view)
[7] [https://praveenax.medium.com](https://praveenax.medium.com/media-hosting-in-aws-s3-vs-cloudinary-e9a42b001111)
[8] [https://github.com](https://github.com/tus/tus-node-server/issues/621)
