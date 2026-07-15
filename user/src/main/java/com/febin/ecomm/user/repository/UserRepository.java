package com.febin.ecomm.user.repository;

import com.febin.ecomm.user.model.UserProfileModel;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<UserProfileModel, Long> {
}
