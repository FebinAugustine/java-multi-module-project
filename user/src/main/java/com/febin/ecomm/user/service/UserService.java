package com.febin.ecomm.user.service;

import com.febin.ecomm.user.userReqAndResDto.UserGetUserByIdResponse;
import com.febin.ecomm.user.userReqAndResDto.UserProfileImageUploadResponse;
import com.febin.ecomm.user.userReqAndResDto.UserProfileUpdateResponse;
import com.febin.ecomm.user.userReqAndResDto.UserProfileUpdateRequest;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface UserService  {

    // GET USER BY ID METHOD
    UserGetUserByIdResponse getUserById();

    // Update User Method
    UserProfileUpdateResponse updateUser(UserProfileUpdateRequest userProfileUpdateRequest);

    // PROFILE IMAGE UPLOAD
    UserProfileImageUploadResponse updateUserProfileImage(MultipartFile image) throws IOException;

    // Delete User Method
    String deleteUser();
}
