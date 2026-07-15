package com.febin.ecomm.auth.service;


import com.febin.ecomm.auth.requestAndResponseDto.*;

/*
    ***********************************************************************
      SELLER RELATED SERVICES
    ***********************************************************************
*/
public interface SellerAuthService {

    // Create Seller Method
    SellerSignupResponse sellerSignup(SellerSignupRequest sellerSignupRequest);

    // Login Seller Method
    SellerLoginResponse sellerLogin(SellerLoginRequest sellerLogin);

    LogoutResponseDto sellerLogout(Long userId);

    ChangePasswordResponse changeSellerPassword(Long userId, ChangePasswordRequest changePasswordRequest);
}
