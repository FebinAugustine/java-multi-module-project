package com.febin.ecomm.auth.repository;

import com.febin.ecomm.auth.model.UserModel;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserAuthRepository extends JpaRepository<UserModel, Long> {
    UserModel findByEmail(String email);


    boolean existsByEmail(String normalizedEmail);
}
