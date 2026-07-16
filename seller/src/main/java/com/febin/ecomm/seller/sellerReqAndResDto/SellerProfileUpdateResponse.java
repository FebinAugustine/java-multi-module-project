package com.febin.ecomm.seller.sellerReqAndResDto;

import com.febin.ecomm.seller.model.SellerBusinessAddress;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SellerProfileUpdateResponse {
    private Long id;
    private String name;
    private String email;
    private String companyName;
    private String supportPhoneNumber;
    private String taxIdentificationNumber;
    private String image;
    private SellerBusinessAddress businessAddress;

}
