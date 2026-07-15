package com.febin.ecomm.seller.model;

import jakarta.persistence.Embeddable;
import lombok.Data;

@Embeddable
@Data
public class SellerBusinessAddress {
    private String registeredAddressLine;
    private String city;
    private String state;
    private String zipCode;
    private String country;
}
