package com.febin.ecomm.shop.model;

import jakarta.persistence.Embeddable;
import lombok.Data;

@Embeddable
@Data
public class ShopAddress {
    private String businessAddressLine;
    private String city;
    private String state;
    private String zipCode;
    private String country;
}
