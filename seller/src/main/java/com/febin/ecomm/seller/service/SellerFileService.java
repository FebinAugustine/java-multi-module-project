package com.febin.ecomm.seller.service;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface SellerFileService {
    String uploadImage(String path, MultipartFile file) throws IOException;

    void deleteImage(String uploadDir, String fileName) throws IOException;
}
