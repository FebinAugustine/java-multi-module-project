package com.febin.ecomm.auth.controller;

import com.febin.ecomm.auth.requestAndResponseDto.*;
import com.febin.ecomm.auth.service.SellerAuthService;
import com.febin.ecomm.security.jjwt.JwtUtils;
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
     Seller Related Public Auth Controllers
     All Logic Moved To Auth Service Implementation Class.
    **********************************************************************************
*/

@RestController
@RequestMapping("/api/public")
@Validated
public class SellerAuthController {

    private final SellerAuthService sellerAuthService;
    private final JwtUtils jwtUtils;

    private static final Logger log = LoggerFactory.getLogger(SellerAuthController.class);

    public SellerAuthController(SellerAuthService sellerAuthService, JwtUtils jwtUtils) {
        this.sellerAuthService = sellerAuthService;
        this.jwtUtils = jwtUtils;
    }

    // SIGNUP / REGISTER / CREATE SELLER
    @PostMapping("/seller-signup")
    public ResponseEntity<ApiResponseDto<SellerSignupResponse>> sellerSignup(@Valid @RequestBody SellerSignupRequest seller) {
        return ResponseEntity.ok(ApiResponseDto.success(sellerAuthService.sellerSignup(seller)));
    }

    // LOGIN SELLER WITH CREDENTIALS - SIMPLE METHOD
    @PostMapping("/seller-login")
    public ResponseEntity<ApiResponseDto<SellerLoginResponse>> sellerLogin(@Valid @RequestBody SellerLoginRequest sellerLoginRequest) {
        ApiResponseDto<SellerLoginResponse> response =
                ApiResponseDto.success(sellerAuthService
                        .sellerLogin(sellerLoginRequest), "Seller Logged In Successfully");

        ResponseCookie jwtCookie = jwtUtils.generateJwtCookie(response.getBody().getEmail());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, jwtCookie.toString())
                .body(response);
    }


}
