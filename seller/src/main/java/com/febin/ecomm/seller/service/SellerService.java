package com.febin.ecomm.seller.service;

import com.febin.ecomm.seller.sellerReqAndResDto.SellerGetSellerByIdResponse;
import com.febin.ecomm.seller.sellerReqAndResDto.SellerProfileImageUploadResponse;
import com.febin.ecomm.seller.sellerReqAndResDto.SellerProfileUpdateRequest;
import com.febin.ecomm.seller.sellerReqAndResDto.SellerProfileUpdateResponse;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

public interface SellerService {

    // GET SELLER BY ID METHOD (authenticated principal)
    SellerGetSellerByIdResponse getSellerById();

    // Update Seller Method
    SellerProfileUpdateResponse updateSeller(SellerProfileUpdateRequest sellerProfileUpdateRequest);

    // PROFILE IMAGE UPLOAD
    SellerProfileImageUploadResponse updateSellerProfileImage(MultipartFile image) throws IOException;

    // Delete Seller Method
    String deleteSeller();
}
