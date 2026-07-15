package com.febin.ecomm.shop.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Entity
@Table(name = "shops")
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
public class ShopModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Shop name is required")
    @Column(unique = true, nullable = false)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    private String logoUrl;
    private String bannerUrl;

    // Cross-Module Boundary Link (Seller Model lives in auth module)
    @Column(name = "seller_id", nullable = false)
    private Long sellerId;

    @Embedded
    private ShopAddress shopAddress;
}
