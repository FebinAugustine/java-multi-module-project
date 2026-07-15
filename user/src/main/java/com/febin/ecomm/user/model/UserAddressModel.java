package com.febin.ecomm.user.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Entity
@Table(name = "user_addresses")
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserAddressModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Primitive ID Reference decouples this cleanly from the auth module schema
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @NotBlank(message = "Street address is required")
    private String streetAddress;

    @NotBlank(message = "City is required")
    private String city;

    @NotBlank(message = "State is required")
    private String state;

    @NotBlank(message = "Zip code is required")
    private String zipCode;

    @NotBlank(message = "Country is required")
    private String country;

    private boolean isDefaultAddress = false;
}
