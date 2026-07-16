package com.febin.ecomm.auth.serviceImpl;

import com.febin.ecomm.auth.event.UserRegisteredEvent;
import com.febin.ecomm.auth.model.UserModel;
import com.febin.ecomm.auth.repository.UserAuthRepository;
import com.febin.ecomm.auth.requestAndResponseDto.*;
import com.febin.ecomm.auth.service.UserAuthService;
import com.febin.ecomm.security.exception.AlreadyExistException;
import com.febin.ecomm.security.exception.AuthorizationRoleNotMatch;
import com.febin.ecomm.security.exception.InvalidCredentialsException;
import com.febin.ecomm.security.exception.ResourceNotFoundException;
import com.febin.ecomm.security.CustomUserDetails;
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
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

import static com.febin.ecomm.security.utils.GetALong.getALong;

 /*
    ***************************************************
     USER RELATED SERVICE IMPLEMENTATIONS
    ***************************************************
*/

@Service
@RequiredArgsConstructor
public class UserAuthServiceImpl implements UserAuthService {


    private final UserAuthRepository userAuthRepository;

    private final AuthenticationManager authenticationManager;

    private final PasswordEncoder passwordEncoder;

    private final ApplicationEventPublisher eventPublisher;
    private static final Logger log = LoggerFactory.getLogger(UserAuthServiceImpl.class);


    // User Signup Implementation
    @Override
    @Transactional
    public UserSignupResponse userSignup(UserSignupRequest request) {

        UserModel userAlreadyExist = userAuthRepository.findByEmail(request.getEmail());
        if (userAlreadyExist != null) {
            throw new AlreadyExistException("This Email " + request.getEmail() + " Already Exist");
        }

        // Hash the password with BCrypt before persisting (never store plaintext).
        String encodedPassword = passwordEncoder.encode(request.getPassword());

        UserModel user = new UserModel(null, request.getName(), request.getEmail(), encodedPassword, "ROLE_USER" );
        UserModel savedUser = userAuthRepository.save(user);

        // BROADCAST EVENT: Fires a message containing the new ID out into the system
        eventPublisher.publishEvent(new UserRegisteredEvent(savedUser.getId()));

        return new UserSignupResponse(
                savedUser.getId(),
                savedUser.getName(),
                savedUser.getEmail());
    }

    // User Login Implementation
    @Override
    public UserLoginResponse userLogin(UserLoginRequest loginRequest) {

        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            loginRequest.getEmail(),
                            loginRequest.getPassword()
                    )
            );

        } catch (Exception e) {
            log.error("User Authentication failed: {}", e.getMessage());
            throw new InvalidCredentialsException("Bad Credentials");
        }

        // FIX: Save the successful authentication token directly into the thread context
        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        // Credentials are already verified by the AuthenticationManager
        // (CustomUserDetailsService + BCrypt PasswordEncoder). No need to re-check.
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

        assert userDetails != null;
        List<String> roles = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        // Return user data; never the password.
        // JWT cookie will be set by the controller on the HttpServletResponse.
        return new UserLoginResponse(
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
    public LogoutResponseDto userLogout(Long userId) {

        // 1. CHECK WHETHER THE USER WITH THIS ID EXIST
        UserModel userGotFromId = userAuthRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        // 2. Extract the Current Logged-In User's ID from Spring Security Context
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Long currentLoggedInUserId = getALong(authentication);

        // 3. Execute Validations
        // Check A: Is the current logged-in user trying to logout someone else?
        if (!currentLoggedInUserId.equals(userId)) {
            throw new AuthorizationDeniedException("You are not authorized to logout another user.");
        }

        // Check C: Is the logged-in user strictly a "ROLE_USER"?
        // Checking via Spring Security authorities collection is cleaner than querying database strings
        boolean hasUserRole = authentication.getAuthorities().stream()
                .anyMatch(grantedAuthority -> Objects.equals(grantedAuthority.getAuthority(), "ROLE_USER"));

        if (!hasUserRole) {
            throw new AuthorizationRoleNotMatch("Modification rejected: Operation unauthorized or insufficient privileges. Authorization Role Does Not Match");
        }

        String userName = userGotFromId.getName();
        return new LogoutResponseDto(
                "Alert: " + userName + ", you have successfully logged out."
        );
    }

    @Override

    public ChangePasswordResponse changeUserPassword(Long userId, ChangePasswordRequest changePasswordRequest) {

        log.info("User id{}", userId);
        log.info("Change Password Request IMPL: {}", changePasswordRequest);
        return new ChangePasswordResponse(
                "test",
                "message"
        );
    }


}
