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
import org.springframework.security.core.AuthenticatedPrincipal;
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

    private AuthenticatedPrincipal authenticatedPrincipal;

    private final JwtUtils jwtUtils;

    public ProtectedAuthController(JwtUtils jwtUtils) {
        this.jwtUtils = jwtUtils;
    }

    @PostMapping("/user-logout/{userId}")
    public ResponseEntity<ApiResponseDto<LogoutResponseDto>> userLogout(@PathVariable Long userId) {
        // 1. Generate a blank, immediately expired cookie to clear the client's browser
        ResponseCookie cleanJwtCookie = jwtUtils.getCleanJwtCookie(); // Or build manually below

        // 2. Wrap your success response string cleanly in your generic DTO wrapper
        ApiResponseDto<LogoutResponseDto> response =
                ApiResponseDto.success(userAuthService.userLogout(userId));

        // 3. Return the response clearing the token header
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cleanJwtCookie.toString())
                .body(response);
    }

    // SELLER LOGOUT ROUTE
    @PostMapping("/seller-logout/{userId}")
    public ResponseEntity<ApiResponseDto<LogoutResponseDto>> sellerLogout(@PathVariable Long userId) {
        // 1. Generate a blank, immediately expired cookie to clear the client's browser
        ResponseCookie cleanJwtCookie = jwtUtils.getCleanJwtCookie(); // Or build manually below

        // 2. Wrap your success response string cleanly in your generic DTO wrapper
        ApiResponseDto<LogoutResponseDto> response =
                ApiResponseDto.success(sellerAuthService.sellerLogout(userId));

        // 3. Return the response clearing the token header
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cleanJwtCookie.toString())
                .body(response);
    }

    // ADMIN LOGOUT ROUTE
    @PostMapping("/admin-logout/{userId}")
    public ResponseEntity<ApiResponseDto<LogoutResponseDto>> adminLogout(@PathVariable Long userId) {
        // 1. Generate a blank, immediately expired cookie to clear the client's browser
        ResponseCookie cleanJwtCookie = jwtUtils.getCleanJwtCookie(); // Or build manually below

        // 2. Wrap your success response string cleanly in your generic DTO wrapper
        ApiResponseDto<LogoutResponseDto> response =
                ApiResponseDto.success(adminAuthService.adminLogout(userId));

        // 3. Return the response clearing the token header
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cleanJwtCookie.toString())
                .body(response);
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


/*
        ***************************** DRY LOGOUT IMPLEMENTATION. ***************************
    *
        @PostMapping("/logout") // Clean, universal endpoint without a vulnerable userId path parameter
        public ResponseEntity<ApiResponseDto<LogoutResponseDto>> logout(
                @AuthenticationPrincipal CustomUserDetails currentUser) { // Securely get user from JWT context

            // 1. Extract the current role for auditing or specialized cache clearing
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            String currentRole = String.valueOf(authentication.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .collect(Collectors.toList()));

            Long userId = currentUser.getId();

            // 2. DRY Strategy: Route only the specific backend logic via a switch expression
            LogoutResponseDto logoutResult = switch (currentRole) {
                case "[ROLE_USER]" -> userAuthService.userLogout(userId);
                case "[ROLE_SELLER]" -> sellerAuthService.sellerLogout(userId);
                case "[ROLE_ADMIN]" -> adminAuthService.adminLogout(userId);
                default -> throw new AccessDeniedException("Unknown user role type.");
            };

            // 3. Centralised Cookie Eviction (Written exactly ONCE)
            ResponseCookie cleanJwtCookie = jwtUtils.getCleanJwtCookie();

            return ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE, cleanJwtCookie.toString())
                    .body(ApiResponseDto.success(logoutResult));
        }
        *
        * ANALYSIS
        * 1. The Critique: Why the Logout Code is Not Production-GradeWhile
        * it is great that you are testing different patterns, copying and pasting
        * the exact same cookie-clearing logic across three endpoints creates major
        * maintainability and security issues:
        *
        * Massive Code Duplication:
        * Step 1, Step 2, and Step 3 are identical in all three methods.
        * If you ever change your cookie name, path, or response envelope layout,
        * you have to modify three separate places.
        *
        * Security Flaw (Path Variable Tampering): Because your endpoint accepts
        * a @PathVariable Long userId, any logged-in user can maliciously hit
        * POST /api/auth/user-logout/99 and try to force log out another user.
        * Logouts should never rely on user-supplied URL parameters.
        *
        * Logout is Role-Agnostic: Clearing a browser cookie or invalidating a JWT is
        * exactly the same cryptographic action whether the user is an Admin,
        * a Seller, or a standard Customer. The web server does not care about
        * their business role just to clear a token header.
*/
