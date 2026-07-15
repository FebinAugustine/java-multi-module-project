package com.febin.ecomm.user.controller;

import com.febin.ecomm.user.service.UserService;
import com.febin.ecomm.user.userReqAndResDto.UserGetUserByIdResponse;
import com.febin.ecomm.user.userReqAndResDto.UserProfileImageUploadResponse;

import com.febin.ecomm.user.userReqAndResDto.UserProfileUpdateRequest;
import com.febin.ecomm.shared.ReqAndResDto.ApiResponseDto;
import com.febin.ecomm.user.userReqAndResDto.UserProfileUpdateResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/user")
@Validated
public class UserController {

    @Autowired
    private UserService userService;

    // GET USER BY ID
    @GetMapping("/get-user")
    public ResponseEntity<ApiResponseDto<UserGetUserByIdResponse>> getUserById() {
        return ResponseEntity.ok(ApiResponseDto.success(userService.getUserById()));
    }

    // UPDATE USER BY ID
    // @PreAuthorize("hasRole('USER')")
    @PutMapping("/update-profile")
    public ResponseEntity<ApiResponseDto<UserProfileUpdateResponse>> updateUser(@Valid @RequestBody UserProfileUpdateRequest userProfileUpdateRequest) {
        return ResponseEntity.ok(ApiResponseDto.success(userService.updateUser(userProfileUpdateRequest)));
    }

    // PROFILE IMAGE UPLOAD
    @PutMapping("/update-profile-image")
    public ResponseEntity<ApiResponseDto<UserProfileImageUploadResponse>> updateUserProfileImage(
            @RequestParam("image") MultipartFile image) throws IOException {

        return ResponseEntity.ok(ApiResponseDto.success(userService.updateUserProfileImage(image)));
    }

    // DELETE USER ACCOUNT
    @DeleteMapping("/delete-account")
    public ResponseEntity<ApiResponseDto<String>> deleteUser() {
        return ResponseEntity.ok(ApiResponseDto.success(userService.deleteUser()));
    }
}

/*
*****************************************************************
        FOR MULTIPLE FILES UPLOADING
*****************************************************************

        PutMapping("/upload-images/{userId}")
        public ResponseEntity<ApiResponseDto<UserProfileImageUploadResponse>> updateUserProfileImages(
                @PathVariable Long userId,
                @RequestParam("images") List<MultipartFile> images) throws IOException {

            UserProfileImageUploadResponse response = userService.updateUserProfileImages(userId, images);
            return ResponseEntity.ok(ApiResponseDto.success(response));
        }
**********************************************************************
 */
