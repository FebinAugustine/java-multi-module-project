package com.febin.ecomm.auth.service;

import com.febin.ecomm.auth.requestAndResponseDto.*;


public interface UserAuthService {

    /*
        **********************************************************************************
        USER RELATED SERVICES
        **********************************************************************************
     */


    // Create User
    UserSignupResponse userSignup(UserSignupRequest userSignupRequest);

    // Login User Method
    UserLoginResponse userLogin(UserLoginRequest userLogin);


    LogoutResponseDto userLogout(Long userId);


    ChangePasswordResponse changeUserPassword(Long userId, ChangePasswordRequest changePasswordRequest);
}
