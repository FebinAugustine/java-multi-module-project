To transition your architecture to Cloudflare R2, we take advantage of a powerful industry shortcut: Cloudflare R2 is fully S3-compatible. R2 uses the exact same Amazon S3 API protocols, meaning we can continue using the AWS SDK v2 for Java that we just configured. [1, 2, 3]
Because of this compatibility and our decoupled architecture, your business logic, database transactions, background async retries, and dead letter queues still require zero changes. We only need to adjust the configuration properties and customize the S3Client bean to point to your specific Cloudflare R2 endpoint. [4, 5, 6]
------------------------------
## 1. Cloudflare R2 Properties Setup
Update your application.properties file with your Cloudflare R2 credentials. You can generate an S3 API token directly from your Cloudflare dashboard under R2 > Manage R2 API Tokens. [7, 8]

# Cloudflare R2 Credentials (S3 API Compatible)
cloudflare.r2.access-key=your_r2_access_key_id
cloudflare.r2.secret-key=your_r2_secret_access_key
cloudflare.r2.bucket-name=your-production-r2-bucket

# Cloudflare Account ID (Found on your dashboard homepage or R2 overview page)
cloudflare.r2.account-id=your_cloudflare_account_id

# Optional: If you mapped a fast, custom subdomain to your R2 bucket for asset serving
cloudflare.r2.custom-domain-url=https://yourdomain.com

------------------------------
## 2. Update the S3Config Client for Cloudflare R2
Instead of letting the AWS SDK look for default Amazon servers, we explicitly override the endpoint URI to point directly to Cloudflare's server matrix (https://<account-id>.r2.cloudflarestorage.com). [9, 10]

import org.springframework.beans.factory.annotation.Value;import org.springframework.context.annotation.Bean;import org.springframework.context.annotation.Configuration;import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;import software.amazon.awssdk.regions.Region;import software.amazon.awssdk.services.s3.S3Client;import software.amazon.awssdk.services.s3.S3Configuration;import java.net.URI;

@Configurationpublic class R2StorageConfig {

    @Value("${cloudflare.r2.access-key}")
    private String accessKey;

    @Value("${cloudflare.r2.secret-key}")
    private String secretKey;

    @Value("${cloudflare.r2.account-id}")
    private String accountId;

    @Bean
    public S3Client s3Client() {
        // Construct Cloudflare's unique S3-compatible API endpoint
        String r2Endpoint = String.format("https://%://cloudflarestorage.com", accountId);

        return S3Client.builder()
                .endpointOverride(URI.create(r2Endpoint))
                // Cloudflare R2 ignores standard AWS region strings, but the SDK requires it to be set
                .region(Region.US_EAST_1) 
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(accessKey, secretKey)
                ))
                // Critical configuration: Forces the bucket name into the path structure 
                // instead of prefixing it to the domain name (which R2 endpoints don't support)
                .serviceConfiguration(S3Configuration.builder()
                        .pathStyleAccessEnabled(true)
                        .build())
                .build();
    }
}

------------------------------
## 3. The Cloudflare R2 Storage Service Implementation
Now, we create the implementation class. The core image validation, optimization, and compression rules remain identical to the AWS S3 version, but we update the URL builder to use Cloudflare's high-speed file distribution pattern.

import org.springframework.beans.factory.annotation.Value;import org.springframework.stereotype.Service;import org.springframework.web.multipart.MultipartFile;import software.amazon.awssdk.core.sync.RequestBody;import software.amazon.awssdk.services.s3.S3Client;import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import java.awt.image.BufferedImage;import java.io.*;import java.util.ArrayList;import java.util.Iterator;import java.util.List;import java.util.UUID;import javax.imageio.IIOImage;import javax.imageio.ImageIO;import javax.imageio.ImageWriteParam;import javax.imageio.ImageWriter;import javax.imageio.stream.ImageOutputStream;

@Servicepublic class R2StorageServiceImpl implements FileStorageService {

    private final S3Client s3Client;
    
    @Value("${cloudflare.r2.bucket-name}")
    private String bucketName;
    
    @Value("${cloudflare.r2.account-id}")
    private String accountId;

    @Value("${cloudflare.r2.custom-domain-url:}")
    private String customDomainUrl;

    private static final long MAX_SIZE_BYTES = 2 * 1024 * 1024; // 2MB
    private static final long TARGET_SIZE_BYTES = 200 * 1024;   // 200KB

    public R2StorageServiceImpl(S3Client s3Client) {
        this.s3Client = s3Client;
    }

    @Override
    public String uploadFile(MultipartFile file, String folder) throws IOException {
        validateFile(file);

        String extension = getExtension(file);
        String fileName = UUID.randomUUID().toString().concat(extension);
        String r2Key = folder + "/" + fileName;
        String formatName = extension.substring(1).toLowerCase();

        byte[] finalBytes;

        // Apply local 200KB compression before uploading
        if (file.getSize() > TARGET_SIZE_BYTES && ("jpg".equals(formatName) || "jpeg".equals(formatName))) {
            finalBytes = compressImage(file.getBytes(), formatName, TARGET_SIZE_BYTES);
        } else {
            finalBytes = file.getBytes();
        }

        String contentType = file.getContentType() != null ? file.getContentType() : "image/" + formatName;

        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(r2Key)
                .contentType(contentType)
                .build();

        s3Client.putObject(putObjectRequest, RequestBody.fromBytes(finalBytes));

        // Industry standard URL resolution for R2
        if (customDomainUrl != null && !customDomainUrl.isEmpty()) {
            return String.format("%s/%s", customDomainUrl.replaceAll("/$", ""), r2Key);
        }
        
        // Fallback to Cloudflare's public R2 dev endpoint format if no custom domain is provided
        return String.format("https://pub-%s.r2.dev/%s", accountId, r2Key);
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

        String r2Key = extractR2Key(fileUrlOrKey);

        try {
            DeleteObjectRequest deleteObjectRequest = DeleteObjectRequest.builder()
                    .bucket(bucketName)
                    .key(r2Key)
                    .build();

            s3Client.deleteObject(deleteObjectRequest);
        } catch (Exception e) {
            throw new IOException("Failed to delete object from Cloudflare R2: " + r2Key, e);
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

    private String extractR2Key(String urlOrKey) {
        if (!urlOrKey.startsWith("http")) {
            return urlOrKey;
        }
        // If using custom domain, extract key after custom domain string
        if (customDomainUrl != null && !customDomainUrl.isEmpty() && urlOrKey.startsWith(customDomainUrl)) {
            return urlOrKey.substring(customDomainUrl.length()).replaceFirst("^/", "");
        }
        // If using fallback r2.dev domain, extract key after ".dev/"
        String fallbackDelimiter = ".r2.dev/";
        int index = urlOrKey.indexOf(fallbackDelimiter);
        if (index != -1) {
            return urlOrKey.substring(index + fallbackDelimiter.length());
        }
        return urlOrKey;
    }
}

------------------------------
## Why Cloudflare R2 is massive for scale

* Zero Egress Fees: Cloudflare R2 does not charge you data transfer fees when users view or download images. This makes it significantly cheaper than AWS S3 for high-traffic apps. [11, 12, 13]
* pathStyleAccessEnabled(true): This setting is the secret to making the S3 SDK talk to R2 smoothly. It tells the SDK to format requests as endpoint/bucket/key rather than trying to look for a non-existent Amazon domain name structure.

Now that our file storage architecture is fully adaptable across Cloudinary, AWS S3, and Cloudflare R2, we are ready to lock down our platform. [14, 15]
Should we proceed with setting up Spring Security endpoint rules and JWT role validation, or would you prefer to explore a different area? [16]

[1] [https://commercemarketplace.adobe.com](https://commercemarketplace.adobe.com/webkul-module-cloudflarer2storage.html)
[2] [https://themedev.net](https://themedev.net/blog/cloudflare-r2-vs-backblaze-b2/)
[3] [https://dev.to](https://dev.to/gimkelum/exploring-cloudflare-r2-storage-a-cost-effective-alternative-to-s3-1m75)
[4] [https://inventivehq.com](https://inventivehq.com/blog/cloudflare-r2-vs-aws-s3-vs-azure-blob-vs-google-cloud-storage-comparison)
[5] [https://medium.com](https://medium.com/@dynamogeeks/aws-s3-vs-cloudflare-r2-3d2097be6239)
[6] [https://medium.com](https://medium.com/@GarisSpace/terraform-state-management-integrating-cloudflare-r2-b2e82798896d)
[7] [https://simplebackups.com](https://simplebackups.com/docs/storage-providers/cloudflare-r2)
[8] [https://developer.tenten.co](https://developer.tenten.co/enable-the-selfhost-directus-support-cloudflare-r2-for-storage)
[9] [https://urlbox.com](https://urlbox.com/docs/storage/configure-cloudflare-r2)
[10] [https://www.reddit.com](https://www.reddit.com/r/CloudFlare/comments/1lvftzp/migration_of_data_from_servers_storage_to_r2/)
[11] [https://jilles.me](https://jilles.me/thinking-in-networks-cloudflare-storage/)
[12] [https://www.reddit.com](https://www.reddit.com/r/SaaS/comments/1ovwqds/moved_from_supabase_storage_to_cloudflare_r2/)
[13] [https://themedev.net](https://themedev.net/blog/cloudflare-r2-pricing/)
[14] [https://www.cloudslinker.com](https://www.cloudslinker.com/guides/pikpak-transfer-to-cloudflare-r2/)
[15] [https://avohq.io](https://avohq.io/blog/cloudflare-r2-active-storage)
[16] [https://yconsulting.substack.com](https://yconsulting.substack.com/p/cloudflare-r2-vs-the-big-3-a-deep)
