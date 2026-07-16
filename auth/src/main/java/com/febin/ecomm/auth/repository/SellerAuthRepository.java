package com.febin.ecomm.auth.repository;

import com.febin.ecomm.auth.model.SellerModel;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SellerAuthRepository extends JpaRepository<SellerModel, Long> {
    SellerModel findByEmail(String email);

    boolean existsByEmail(String email);
}
