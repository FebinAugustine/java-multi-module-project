package com.febin.ecomm.products.service;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface ProductsFileService {
    String uploadImage(String path, MultipartFile file) throws IOException;

    void deleteImage(String uploadDir, String fileName) throws IOException;

}
