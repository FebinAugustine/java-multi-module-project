package com.febin.ecomm.seller.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "seller_profiles")
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
public class SellerProfileModel {

    @Id
    @Column(name = "seller_id")
    private Long id; // Matches your master SellerModel primary key ID

    private String companyName;
    private String supportPhoneNumber;
    private String taxIdentificationNumber; // GSTIN / EIN / VAT

    // Profile image file name (stored on disk under ${project.image})
    private String image;

    // FIXED: Integrates the physical corporate address fields straight into this table
    @Embedded
    private SellerBusinessAddress businessAddress;
}


//@OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
//@JoinColumn(name = "user_id") // Maps directly to the userId column in user_addresses
//private List<SellerBusinessAddress> addresses = new ArrayList<>();