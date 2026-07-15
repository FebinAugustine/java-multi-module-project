package com.febin.ecomm.auth.controller;

import com.febin.ecomm.auth.requestAndResponseDto.*;
import com.febin.ecomm.auth.service.UserAuthService;
import com.febin.ecomm.security.CustomUserDetails;
import com.febin.ecomm.security.jjwt.JwtUtils;
import com.febin.ecomm.shared.ReqAndResDto.ApiResponseDto;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/*
      **********************************************************************************
      User Related Public Auth Controllers
      All Logic Moved To Auth Service Implementation Class.
      **********************************************************************************
*/

@RestController
@RequestMapping("/api/public")
@Validated
@Slf4j
public class UserAuthController {
//    private static final Logger log = LoggerFactory.getLogger(UserAuthController.class);
    private final UserAuthService userAuthService;
    private final JwtUtils jwtUtils;

    public UserAuthController(UserAuthService userAuthService, JwtUtils jwtUtils) {
        this.userAuthService = userAuthService;
        this.jwtUtils = jwtUtils;
    }


    // SIGNUP / REGISTER / CREATE USER
    @PostMapping("/user-signup")
    public ResponseEntity<ApiResponseDto<UserSignupResponse>> userSignup(@Valid @RequestBody UserSignupRequest user) {

        // Example of Logging using @Slf4j
        log.debug("userSignup Request: {}", user);

        return ResponseEntity.ok(ApiResponseDto.success(userAuthService.userSignup(user)));
    }

    // LOGIN USER WITH CREDENTIALS
    @PostMapping("/user-login")
    public ResponseEntity<ApiResponseDto<UserLoginResponse>> userLogin(@Valid @RequestBody UserLoginRequest loginRequest) {

        // 1. Execute your core login business logic workflow safely
        UserLoginResponse loginResponse = userAuthService.userLogin(loginRequest);

        // 2. Getting Response from Service
        ApiResponseDto<UserLoginResponse> responseDto =
                ApiResponseDto.success(loginResponse, "User Logged In Successfully");

        // 3. Fetch the authentication context token token safely from the current execution thread
        var authentication = SecurityContextHolder.getContext().getAuthentication();

        // 4. Single unified validation step: validates context, checks types, and declares 'userPrincipal' cleanly
        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails userPrincipal)) {
            throw new AuthorizationDeniedException("Invalid user Credentials");
        }

        // 5. Generate your strict cookie payload securely using the verified 'userPrincipal'
        ResponseCookie jwtCookie = jwtUtils.generateJwtCookie(userPrincipal);
        if (jwtCookie == null) {
            throw new AuthorizationDeniedException("Invalid JWT token");
        }

        // 6. Return JWT in cookie and Response in body
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, jwtCookie.toString())
                .body(responseDto);
    }





}
