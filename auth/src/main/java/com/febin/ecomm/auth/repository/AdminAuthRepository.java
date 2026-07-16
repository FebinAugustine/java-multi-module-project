package com.febin.ecomm.auth.repository;

import com.febin.ecomm.auth.model.AdminModel;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminAuthRepository extends JpaRepository<AdminModel, Long> {
    AdminModel findByEmail(String email);

    boolean existsByEmail(String email);
}
