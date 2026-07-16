package com.febin.ecomm.auth.controller;

import com.febin.ecomm.auth.requestAndResponseDto.ChangePasswordRequest;
import com.febin.ecomm.auth.requestAndResponseDto.ChangePasswordResponse;
import com.febin.ecomm.auth.requestAndResponseDto.LogoutResponseDto;
import com.febin.ecomm.auth.service.AdminAuthService;
import com.febin.ecomm.auth.service.SellerAuthService;
import com.febin.ecomm.auth.service.UserAuthService;
import com.febin.ecomm.security.CustomUserDetails;
import com.febin.ecomm.security.jjwt.JwtUtils;
import com.febin.ecomm.shared.ReqAndResDto.ApiResponseDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.stream.Collectors;

/*
    **********************************************************************************
     Protected Auth Controllers for all users, sellers and admin.
     All Logic Moved To Auth Service Implementation Class.
    **********************************************************************************
*/
@RestController
@RequestMapping("/api/auth")
@Validated
@Slf4j
public class ProtectedAuthController {

    @Autowired
    private UserAuthService userAuthService;

    @Autowired
    private SellerAuthService sellerAuthService;

    @Autowired
    private AdminAuthService adminAuthService;

    private final JwtUtils jwtUtils;

    public ProtectedAuthController(JwtUtils jwtUtils) {
        this.jwtUtils = jwtUtils;
    }

    /*
     * DRY, role-agnostic logout.
     *
     * A single endpoint clears the JWT cookie and routes to the correct
     * service based on the authenticated principal's role. The user id is
     * taken strictly from the verified security context — never from a
     * client-supplied path variable (which would allow one user to force
     * logout of another). This matches the no-path-variable design used by
     * the rest of the user/seller/admin surface.
     *
     * The canonical path is {@code /logout}; the legacy {@code /user-logout},
     * {@code /seller-logout} and {@code /admin-logout} paths are retained as
     * aliases (without any path-variable id) so existing frontends keep working
     * while the design stays path-variable-free.
     */
    @PostMapping({"/logout", "/user-logout", "/seller-logout", "/admin-logout"})
    public ResponseEntity<ApiResponseDto<LogoutResponseDto>> logout(
            @AuthenticationPrincipal CustomUserDetails currentUser) {

        // 1. Resolve the authenticated principal id and role from the JWT context.
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assert authentication != null;
        Long userId = currentUser.getId();
        String currentRole = String.valueOf(authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toList()));

        // 2. Route only the role-specific backend logic via a switch expression.
        LogoutResponseDto logoutResult = switch (currentRole) {
            case "[ROLE_USER]" -> userAuthService.userLogout(userId);
            case "[ROLE_SELLER]" -> sellerAuthService.sellerLogout(userId);
            case "[ROLE_ADMIN]" -> adminAuthService.adminLogout(userId);
            default -> throw new AuthorizationDeniedException("Access Denied: Your assigned account type is unauthorized.");
        };

        // 3. Centralised cookie eviction — written exactly once.
        ResponseCookie cleanJwtCookie = jwtUtils.getCleanJwtCookie();

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cleanJwtCookie.toString())
                .body(ApiResponseDto.success(logoutResult));
    }

/*
    ***************************** DRY CHANGE PASSWORD IMPLEMENTATION. ***************************
        IMPLEMENTED DRY PRINCIPLE
        * LOG OUT FUNCTIONALITY FOR AUTHENTICATED USER, SELLER & ADMIN
        * SINGLE FUNCTION USING SWITCH
    ***************************** DRY LOGOUT IMPLEMENTATION. ***************************
*/
    @PutMapping("/change-password")
    public ResponseEntity<ApiResponseDto<ChangePasswordResponse>> changePassword(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @RequestBody ChangePasswordRequest changePasswordRequest) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        assert authentication != null;
        // String currentRole = authentication.getAuthorities().toString();
        String currentRole = String.valueOf(authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toList()));
        Long userId = currentUser.getId();

        log.info("Change Password Request for user {}: {}", userId, changePasswordRequest);
        log.info("Auth Role detected: {}", currentRole);

        // Evaluate the role string and execute the exact method for that user type
        ChangePasswordResponse responseData = switch (currentRole) {

            case "[ROLE_USER]" -> {
                log.info("Processing password change via User Service.");
                yield userAuthService.changeUserPassword(userId, changePasswordRequest);
            }

            case "[ROLE_SELLER]" -> {
                log.info("Processing password change via Seller Service.");
                yield sellerAuthService.changeSellerPassword(userId, changePasswordRequest);
            }

            case "[ROLE_ADMIN]" -> {
                log.info("Processing password change via Admin Service.");
                yield adminAuthService.changeAdminPassword(userId, changePasswordRequest);
            }

            default -> throw new AuthorizationDeniedException("Access Denied: Your assigned account type is unauthorized.");
        };

        return ResponseEntity.ok(ApiResponseDto.success(responseData, "Password updated successfully."));

    }
}
