package com.febin.ecomm.seller.sellerReqAndResDto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SellerProfileImageUploadResponse {
    private String fileName;
    private String message;
    private String oldImageDeletedMessage;
}
