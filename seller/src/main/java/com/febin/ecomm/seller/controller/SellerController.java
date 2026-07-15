package com.febin.ecomm.seller.controller;

import com.febin.ecomm.seller.sellerReqAndResDto.SellerGetSellerByIdResponse;
import com.febin.ecomm.seller.sellerReqAndResDto.SellerProfileImageUploadResponse;
import com.febin.ecomm.seller.sellerReqAndResDto.SellerProfileUpdateRequest;
import com.febin.ecomm.seller.sellerReqAndResDto.SellerProfileUpdateResponse;
import com.febin.ecomm.seller.service.SellerService;
import com.febin.ecomm.shared.ReqAndResDto.ApiResponseDto;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/seller")
@Validated
public class SellerController {

    @Autowired
    private SellerService sellerService;

    // GET SELLER BY ID (authenticated principal, mirrors UserController.getUserById)
    @GetMapping("/get-seller")
    public ResponseEntity<ApiResponseDto<SellerGetSellerByIdResponse>> getSellerById() {
        return ResponseEntity.ok(ApiResponseDto.success(sellerService.getSellerById()));
    }

    // UPDATE SELLER PROFILE (authenticated principal, mirrors UserController.updateUser)
    // @PreAuthorize("hasRole('SELLER')")
    @PutMapping("/update-seller-profile")
    public ResponseEntity<ApiResponseDto<SellerProfileUpdateResponse>> updateSeller(
            @Valid @RequestBody SellerProfileUpdateRequest sellerProfileUpdateRequest) {
        return ResponseEntity.ok(ApiResponseDto
                .success(sellerService.updateSeller(sellerProfileUpdateRequest)));
    }

    // DELETE SELLER ACCOUNT (authenticated principal, mirrors UserController.deleteUser)
    @DeleteMapping("/delete-seller-account")
    public ResponseEntity<ApiResponseDto<String>> deleteSeller() {
        return ResponseEntity.ok(ApiResponseDto.success(sellerService.deleteSeller()));
    }

    // PROFILE IMAGE UPLOAD (authenticated principal, mirrors UserController.updateUserProfileImage)
    @PutMapping("/update-profile-image")
    public ResponseEntity<ApiResponseDto<SellerProfileImageUploadResponse>> updateSellerProfileImage(
            @RequestParam("image") MultipartFile image) throws IOException {

        return ResponseEntity.ok(ApiResponseDto.success(sellerService.updateSellerProfileImage(image)));
    }
}
