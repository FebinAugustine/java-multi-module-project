package com.febin.ecomm.auth.serviceImpl;

import com.febin.ecomm.auth.event.SellerRegisteredEvent;
import com.febin.ecomm.auth.model.SellerModel;
import com.febin.ecomm.auth.repository.SellerAuthRepository;
import com.febin.ecomm.auth.requestAndResponseDto.*;
import com.febin.ecomm.auth.service.SellerAuthService;
import com.febin.ecomm.security.exception.AlreadyExistException;
import com.febin.ecomm.security.exception.AuthorizationRoleNotMatch;
import com.febin.ecomm.security.exception.InvalidCredentialsException;
import com.febin.ecomm.security.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import com.febin.ecomm.security.CustomUserDetails;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

import static com.febin.ecomm.security.utils.GetALong.getALong;

/*
    ***************************************************
      SELLER RELATED SERVICE IMPLEMENTATIONS
    ***************************************************
*/
@Service
@RequiredArgsConstructor
public class SellerAuthServiceImpl implements SellerAuthService {


    private final SellerAuthRepository sellerAuthRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;

    private final ApplicationEventPublisher eventPublisher;

    private static final Logger log = LoggerFactory.getLogger(SellerAuthServiceImpl.class);

    // Seller Signup Implementation
    @Override
    public SellerSignupResponse sellerSignup(SellerSignupRequest request) {

        SellerModel sellerAlreadyExist = sellerAuthRepository.findByEmail(request.getEmail());
        if (sellerAlreadyExist != null) {
            throw new AlreadyExistException("Seller with this Email " + request.getEmail() + " Already Exist");
        }

        // Hash the password with BCrypt before persisting.
        String encodedPassword  = passwordEncoder.encode(request.getPassword());

        SellerModel seller = new SellerModel(null, request.getName(), request.getEmail(),
                encodedPassword, "ROLE_SELLER");

        // Save the new Seller to the DB
        SellerModel savedSeller = sellerAuthRepository.save(seller);

        // BROADCAST EVENT: Fires a message containing the new ID out into the system
        eventPublisher.publishEvent(new SellerRegisteredEvent(savedSeller.getId()));

        // Return the seller in the Seller response dto
        return new SellerSignupResponse(
                savedSeller.getId(),
                savedSeller.getName(),
                savedSeller.getEmail());
    }

    // Seller Login Implementation
    @Override
    public SellerLoginResponse sellerLogin(SellerLoginRequest sellerLogin) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            sellerLogin.getEmail(),
                            sellerLogin.getPassword()
                    )
            );
        } catch (Exception e) {
            log.error("Seller Authentication failed: {}", e.getMessage());
            throw new InvalidCredentialsException("Bad Credentials");
        }

        // Credentials are already verified by the AuthenticationManager.
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

        assert userDetails != null;
        List<String> roles = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        // Return seller data; never the password.
        // JWT cookie will be set by the controller on the HttpServletResponse.
        return new SellerLoginResponse(
                userDetails.getId(),
                userDetails.getName(),
                userDetails.getEmail(),
                roles
        );
    }


    /*
    *********************************************
        PROTECTED ROTES IMPLEMENTATION
        USER LOGOUT PROTECTED
    *********************************************
    */
    @Override
    public LogoutResponseDto sellerLogout(Long userId) {

        // 1. CHECK WHETHER THE USER WITH THIS ID EXIST
        SellerModel sellerGotFromId = sellerAuthRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        // 2. Extract the Current Logged-In User's ID from Spring Security Context
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Long currentLoggedInSellerId = getALong(authentication);

        // 3. Execute Validations
        // Check A: Is the current logged-in user trying to logout someone else?
        if (!currentLoggedInSellerId.equals(userId)) {
            throw new AuthorizationDeniedException("You are not authorized to logout another user.");
        }

        // Check C: Is the logged-in user strictly a "ROLE_SELLER"?
        // Checking via Spring Security authorities collection is cleaner than querying database strings
        boolean hasUserRole = authentication.getAuthorities().stream()
                .anyMatch(grantedAuthority -> Objects.equals(grantedAuthority.getAuthority(), "ROLE_SELLER"));

        if (!hasUserRole) {
            throw new AuthorizationRoleNotMatch("Modification rejected: Operation unauthorized or insufficient privileges. Authorization Role Does Not Match");
        }

        String sellerName = sellerGotFromId.getName();
        return new LogoutResponseDto(
                "Alert: " + sellerName + ", you have successfully logged out."
        );
    }

    @Override
    public ChangePasswordResponse changeSellerPassword(Long userId, ChangePasswordRequest changePasswordRequest) {
        return null;
    }


}
