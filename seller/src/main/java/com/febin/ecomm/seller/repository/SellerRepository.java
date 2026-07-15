package com.febin.ecomm.seller.repository;

import com.febin.ecomm.seller.model.SellerProfileModel;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SellerRepository extends JpaRepository<SellerProfileModel, Long> {
}
