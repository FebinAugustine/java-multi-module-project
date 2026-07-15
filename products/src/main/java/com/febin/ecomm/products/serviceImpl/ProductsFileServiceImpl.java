package com.febin.ecomm.products.serviceImpl;



import com.febin.ecomm.products.service.ProductsFileService;
import com.febin.ecomm.security.exception.ResourceNotFoundException;
import org.apache.coyote.BadRequestException;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.IIOImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Iterator;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

@Service
public class ProductsFileServiceImpl implements ProductsFileService {
    @Override
    // IMAGE UPLOAD FUNCTIONALITY
    public String uploadImage(String uploadDir, MultipartFile file) throws IOException {

        // 1. Check maximum file size limit (2 MB = 2 * 1024 * 1024 bytes)
        long maxSizeBytes = 2 * 1024 * 1024;
        if (file.getSize() > maxSizeBytes) {
            throw new BadRequestException("image size too large");
        }

        String extension = getExtension(file);
        String fileName = UUID.randomUUID().toString().concat(extension);

        // Modern Path resolution and directory creation
        Path directoryPath = Paths.get(uploadDir);
        Files.createDirectories(directoryPath); // Replaces folder.exists() and folder.mkdirs()

        // Safely combine directory and filename
        Path targetLocation = directoryPath.resolve(fileName);

        // 2. Extract format name for ImageIO (e.g., "jpg", "png")
        String formatName = extension.substring(1).toLowerCase();

        // 3. Compress if size exceeds 200 KB and format is compressible (like jpg/jpeg/png)
        long targetSizeBytes = 200 * 1024;
        if (file.getSize() > targetSizeBytes && ("jpg".equals(formatName) || "jpeg".equals(formatName))) {
            byte[] compressedBytes = compressImage(file.getBytes(), formatName, targetSizeBytes);
            Files.write(targetLocation, compressedBytes);
        } else {
            // Safe to copy directly if it's already below 200KB or not a standard JPEG
            Files.copy(file.getInputStream(), targetLocation, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }

        return fileName;
    }

    // GET EXTENSION FROM FILE
    private static @NonNull String getExtension(MultipartFile file) {
        String originalFileName = file.getOriginalFilename();

        if (originalFileName == null || originalFileName.isEmpty()) {
            throw new ResourceNotFoundException("The file contains null or empty names");
        }

        // Extract extension safely
        int dotIndex = originalFileName.lastIndexOf('.');
        if (dotIndex == -1) {
            throw new IllegalArgumentException("File must have an extension");
        }
        return originalFileName.substring(dotIndex);
    }

    // IMAGE COMPRESSION FUNCTION
    private byte[] compressImage(byte[] imageBytes, String formatName, long targetSize) throws IOException {
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(imageBytes));
        if (image == null) {
            throw new IllegalArgumentException("Invalid image file data");
        }

        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName(formatName);
        if (!writers.hasNext()) {
            return imageBytes; // Fallback if no writer is found for this format
        }
        ImageWriter writer = writers.next();

        // Configure compression parameters
        ImageWriteParam param = writer.getDefaultWriteParam();
        if (param.canWriteCompressed()) {
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        }

        byte[] resultBytes = imageBytes;
        float quality = 0.9f; // Start at 90% quality

        // Loop to dynamically step down quality until target size (~200KB) is met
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

                // Break if the file size drops below 200 KB
                if (resultBytes.length <= targetSize) {
                    break;
                }
            }
            quality -= 0.1f; // Drop quality by 10% on each iteration
        }

        writer.dispose();
        return resultBytes;
    }

    // IMAGE DELETION FUNCTION
    @Override
    public void deleteImage(String uploadDir, String fileName) throws IOException {
        if (fileName == null || fileName.isEmpty()) {
            return; // Nothing to delete
        }

        Path filePath = Paths.get(uploadDir).resolve(fileName);

        // deleteIfExists avoids throwing an exception if the file was already deleted manually
        Files.deleteIfExists(filePath);
    }
}


/*
***********************************************************************************
        UPLOAD MULTIPLE FILES AT A TIME FUNCTIONALITY
***********************************************************************************

        import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

@Override
public List<String> uploadImages(String uploadDir, List<MultipartFile> files) throws IOException {
    if (files == null || files.isEmpty()) {
        return List.of();
    }

    // 1. Upfront validation guardrail: Validate all sizes before processing
    long maxSizeBytes = 2 * 1024 * 1024;
    for (MultipartFile file : files) {
        if (file.getSize() > maxSizeBytes) {
            throw new IllegalArgumentException("image size too large");
        }
    }

    List<String> uploadedFileNames = new ArrayList<>();
    Path directoryPath = Paths.get(uploadDir);
    Files.createDirectories(directoryPath);

    // 2. Process and compress files
    for (MultipartFile file : files) {
        String extension = getExtension(file);
        String fileName = UUID.randomUUID().toString().concat(extension);
        Path targetLocation = directoryPath.resolve(fileName);

        String formatName = extension.substring(1).toLowerCase();
        long targetSizeBytes = 200 * 1024;

        if (file.getSize() > targetSizeBytes && ("jpg".equals(formatName) || "jpeg".equals(formatName))) {
            byte[] compressedBytes = compressImage(file.getBytes(), formatName, targetSizeBytes);
            Files.write(targetLocation, compressedBytes);
        } else {
            Files.copy(file.getInputStream(), targetLocation, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }

        uploadedFileNames.add(fileName);
    }

    return uploadedFileNames;
}


*/
