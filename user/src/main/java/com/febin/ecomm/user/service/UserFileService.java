package com.febin.ecomm.user.service;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface UserFileService {
    String uploadImage(String path, MultipartFile file) throws IOException;

    void deleteImage(String uploadDir, String fileName) throws IOException;

}
