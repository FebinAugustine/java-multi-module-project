package com.febin.ecomm.seller.sellerReqAndResDto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SellerProfileUpdateResponse {
    private Long id;
    private String companyName;
    private String supportPhoneNumber;
    private String taxIdentificationNumber;
}
