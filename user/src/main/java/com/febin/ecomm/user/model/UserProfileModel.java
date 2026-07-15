package com.febin.ecomm.user.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "user_profiles")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileModel {

    @Id
    @Column(name = "user_id")
    private Long id; // Matches the primary key ID of your master UserModel exactly

    private String phoneNumber;

    private LocalDate dateOfBirth;

    private String gender;

    // Notice we do NOT include 'image' or 'name' fields here because
    // your master UserModel already owns those fields!
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id") // Maps directly to the userId column in user_addresses
    private List<UserAddressModel> addresses = new ArrayList<>();

    private String image;
}
