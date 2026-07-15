package com.febin.ecomm.seller.sellerReqAndResDto;

import com.febin.ecomm.seller.model.SellerBusinessAddress;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SellerGetSellerByIdResponse {
    private Long id;
    private String name;
    private String email;
    private String role;

    // Seller profile fields
    private String companyName;
    private String supportPhoneNumber;
    private String taxIdentificationNumber;

    // Embedded business address (single object, NOT a join) — kept exactly as required
    private SellerBusinessAddress businessAddress;
}
