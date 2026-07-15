package com.febin.ecomm.auth.controller;

import com.febin.ecomm.auth.requestAndResponseDto.*;
import com.febin.ecomm.auth.service.AdminAuthService;
import com.febin.ecomm.security.CustomUserDetails;
import com.febin.ecomm.security.jjwt.JwtUtils;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import com.febin.ecomm.shared.ReqAndResDto.ApiResponseDto;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/*
**********************************************************************************
  Admin Related Public Auth Controllers
  All Logic Moved To Auth Service Implementation Class.
**********************************************************************************
*/

@RestController
@RequestMapping("/api/public")
@Validated
public class AdminAuthController {
    private static final Logger log = LoggerFactory.getLogger(AdminAuthController.class);
    private final AdminAuthService adminAuthService;
    private final JwtUtils jwtUtils;

    public AdminAuthController(AdminAuthService adminAuthService, JwtUtils jwtUtils) {
        this.adminAuthService = adminAuthService;
        this.jwtUtils = jwtUtils;
    }

    // TEST HOME PUBLIC ROUTE
    @GetMapping("/home")
    public String home() {
        return "Welcome To Project Ecomm";
    }

    @PostMapping("/admin-login")
    public ResponseEntity<ApiResponseDto<AdminLoginResponse>> adminLogin(@Valid @RequestBody AdminLoginRequest adminLoginRequest) {

        // 1. Execute verification workflows via your auth manager setup inside your service
        AdminLoginResponse adminResponse = adminAuthService.adminLogin(adminLoginRequest);

        // 2. Getting Response from Service
        ApiResponseDto<AdminLoginResponse> responseDto =
                ApiResponseDto.success(adminResponse, "Admin Authenticated Successfully");

        // 3. Fetch the authentication context token token safely from the current execution thread
        var authentication = SecurityContextHolder.getContext().getAuthentication();


        // 4. Single unified validation step: validates context, checks types, and declares 'adminPrincipal' cleanly
        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails adminPrincipal)) {
            throw new AuthorizationDeniedException("Invalid admin Credentials");
        }

        // 5. Generate your strict cookie payload securely using the verified 'adminPrincipal'
        ResponseCookie jwtCookie = jwtUtils.generateJwtCookie(adminPrincipal);
        if (jwtCookie == null) {
            throw new AuthorizationDeniedException("Invalid JWT token");
        }

        // 6. Return JWT in cookie and Response in body
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, jwtCookie.toString())
                .body(responseDto);
    }

}
