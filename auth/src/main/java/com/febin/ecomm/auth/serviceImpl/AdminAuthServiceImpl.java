package com.febin.ecomm.auth.serviceImpl;

import com.febin.ecomm.auth.model.AdminModel;
import com.febin.ecomm.auth.repository.AdminAuthRepository;
import com.febin.ecomm.auth.requestAndResponseDto.*;
import com.febin.ecomm.auth.service.AdminAuthService;
import com.febin.ecomm.security.exception.AuthorizationRoleNotMatch;
import com.febin.ecomm.security.exception.InvalidCredentialsException;
import com.febin.ecomm.security.exception.ResourceNotFoundException;
import com.febin.ecomm.security.CustomUserDetails;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

import static com.febin.ecomm.security.utils.GetALong.getALong;

/*
    ***************************************************
       ADMIN RELATED SERVICE IMPLEMENTATIONS
    ***************************************************
*/
@Service
public class AdminAuthServiceImpl implements AdminAuthService {
    @Autowired
    private AdminAuthRepository adminAuthRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthenticationManager authenticationManager;

    private static final Logger log = LoggerFactory.getLogger(AdminAuthServiceImpl.class);


    @Override
    public AdminLoginResponse adminLogin(AdminLoginRequest adminLogin) {
        // Hardcoded admin credentials to seed into the DB (password BCrypt-encoded).
        String adminEmail = "admin@gmail.com";
        String adminPassword = "admin";

        /*
            STEP 1: Create/save the admin in the DB (only if not already present),
            so subsequent logins are validated against the persisted (hashed) record.
         */
        AdminModel existingAdmin = adminAuthRepository.findByEmail(adminEmail);
        if (existingAdmin == null) {
            adminAuthRepository.save(new AdminModel(null, "Admin", adminEmail,
                    passwordEncoder.encode(adminPassword), "ROLE_ADMIN"));
        }

        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            adminLogin.getEmail(),
                            adminLogin.getPassword()
                    )
            );
        } catch (Exception e) {
            log.error("Authentication failed: {}", e.getMessage());
            throw new InvalidCredentialsException("Bad Credentials");
        }

        // FIX: Save the successful authentication token directly into the thread context
        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        // Credentials are already verified by the AuthenticationManager.
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

        assert userDetails != null;
        List<String> roles = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        // Return admin data; never the password.
        // JWT cookie will be set by the controller on the HttpServletResponse.
        return new AdminLoginResponse(
                userDetails.getId(),
                userDetails.getName(),
                userDetails.getEmail(),
                roles
        );
    }

    @Override
    public LogoutResponseDto adminLogout(Long userId) {

        // 1. CHECK WHETHER THE USER WITH THIS ID EXIST
        AdminModel adminGotFromId = adminAuthRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        // 2. Extract the Current Logged-In User's ID from Spring Security Context
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Long currentLoggedInAdminId = getALong(authentication);

        // 3. Execute Validations
        // Check A: Is the current logged-in user trying to logout someone else?
        if (!currentLoggedInAdminId.equals(userId)) {
            throw new AuthorizationDeniedException("You are not authorized to logout another user.");
        }

        // Check C: Is the logged-in user strictly a "ROLE_ADMIN"?
        // Checking via Spring Security authorities collection is cleaner than querying database strings
        boolean hasUserRole = authentication.getAuthorities().stream()
                .anyMatch(grantedAuthority -> Objects.equals(grantedAuthority.getAuthority(), "ROLE_ADMIN"));

        if (!hasUserRole) {
            throw new AuthorizationRoleNotMatch("Modification rejected: Operation unauthorized or insufficient privileges. Authorization Role Does Not Match");
        }

        String adminName = adminGotFromId.getName();
        return new LogoutResponseDto(
                "Alert: " + adminName + ", you have successfully logged out."
        );
    }

    @Override
    public ChangePasswordResponse changeAdminPassword(Long userId, ChangePasswordRequest changePasswordRequest) {
            return null;
    }
}
