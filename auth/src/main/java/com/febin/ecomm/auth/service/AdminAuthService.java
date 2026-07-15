package com.febin.ecomm.auth.service;

import com.febin.ecomm.auth.requestAndResponseDto.*;

/*
    ************************************************************************
        ADMIN RELATED SERVICES
    ************************************************************************
*/

public interface AdminAuthService {
    AdminLoginResponse adminLogin(AdminLoginRequest adminLogin);

    LogoutResponseDto adminLogout(Long userId);

    ChangePasswordResponse changeAdminPassword(Long userId, ChangePasswordRequest changePasswordRequest);
}
