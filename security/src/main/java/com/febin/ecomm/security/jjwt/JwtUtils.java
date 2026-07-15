package com.febin.ecomm.security.jjwt;

import com.febin.ecomm.security.CustomUserDetails;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;

import javax.crypto.SecretKey;
import java.security.Key;
import java.util.Date;
import java.util.Objects;

@Component
public class JwtUtils {
    // Logger
    private static final Logger logger = LoggerFactory.getLogger(JwtUtils.class);

    @Value("${spring.app.jwtExpirationInMS}")
    private int jwtExpirationInMS;

    @Value("${spring.app.jwtSecret}")
    private String jwtSecret;

    @Value("${spring.app.jwtCookie}")
    private String jwtCookie;

    // Get JWT from cookie
    public String getJwtFromCookies(HttpServletRequest request) {
        Cookie cookie = WebUtils.getCookie(request, jwtCookie);
        return (cookie != null) ? cookie.getValue() : null;
    }

    /*
     * Production-Grade: Generate Cookie directly from CustomUserDetails
     * Packs the user's DB primary key ID directly into the encrypted JWT claim payload
     */
    /**
     * Version 1: For standard users (Packs the user's DB ID into the JWT claims)
     */
    /**
     * Enterprise Baseline: Standardized for all e-comm roles (User, Seller, Admin)
     * Packs the unique DB ID and role string directly into the encrypted JWT claims
     */
    public ResponseCookie generateJwtCookie(CustomUserDetails userPrincipal) {
        // Extract the primary role from the authorities collection
        // FIXED: Added non-null filtering to satisfy compiler constraints safely
        String roleName = userPrincipal.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(Objects::nonNull) // Discards any structural null values
                .findFirst()
                .orElseThrow(() -> new AuthenticationServiceException(
                        "Security Violation: Authenticated principal possesses no valid authorities. Email: "
                                + userPrincipal.getUsername()
                ));// Default fallback guardrail if collection is empty

        String jwt = Jwts.builder()
                .subject(userPrincipal.getUsername())
                .claim("id", userPrincipal.getId())       // Embed DB ID for @PreAuthorize validations
                .claim("role", roleName)                 // Embed role (e.g. ROLE_ADMIN, ROLE_SELLER)
                .issuedAt(new Date())
                .expiration(new Date((new Date().getTime() + jwtExpirationInMS)))
                .signWith(key())
                .compact();

        return ResponseCookie.from(jwtCookie, jwt)
                .path("/")
                .maxAge(jwtExpirationInMS / 1000)
                .httpOnly(true)   // Fortifies code against XSS script access
                .secure(false)    // Switch to true in production over HTTPS
                .sameSite("Lax")  // Protects cookie transmission vectors
                .build();
    }

    /**
     * Version 2: Overloaded version for Admin logins or simple string lookups
     */
    public ResponseCookie generateJwtCookie(String username) {
        String jwt = Jwts.builder()
                .subject(username)
                // Admins generally bypass regional multi-tenant ID filtering,
                // but we can pass a static marker or look up their ID if your DB tracks admins there.
                .issuedAt(new Date())
                .expiration(new Date((new Date().getTime() + jwtExpirationInMS)))
                .signWith(key())
                .compact();

        return buildResponseCookie(jwt);
    }

    /**
     * Helper to ensure both cookies use identical security parameters
     */
    private ResponseCookie buildResponseCookie(String jwt) {
        return ResponseCookie.from(jwtCookie, jwt)
                .path("/")
                .maxAge(jwtExpirationInMS / 1000)
                .httpOnly(true)   // Protected against XSS
                .secure(false)    // Set to true in production deployment (HTTPS)
                .sameSite("Lax")  // CSRF Mitigation protection flag
                .build();
    }

    /**
     * Fixed: Dynamically utilizes the injected variable 'jwtCookie' instead of a hardcoded string
     */
    public ResponseCookie getCleanJwtCookie() {
        return ResponseCookie.from(jwtCookie, "")
                .path("/")
                .maxAge(0) // Forces the client browser to immediately drop the cookie file
                .httpOnly(true)
                .secure(false) // Set to true in production
                .sameSite("Lax")
                .build();
    }

    // Extract Username from JWT
    public String getUsernameFromJwtToken(String token) {
        return Jwts.parser()
                .verifyWith((SecretKey) key())
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }

    //Generate Signing Key
    public Key key() {
            return Keys.hmacShaKeyFor(
                    Decoders.BASE64.decode(jwtSecret)
            );
    }

    // Validate JWT Token
    public boolean validateJwtToken(String authToken) {
        try{
            logger.debug("Validating JWT token");
            Jwts.parser()
                    .verifyWith((SecretKey) key())
                    .build()
                    .parseSignedClaims(authToken);
            return true;
        } catch (MalformedJwtException e) {
            logger.error("Invalid JWT Token: {}", e.getMessage());
        } catch (ExpiredJwtException e) {
            logger.error("Expired JWT Token: {}", e.getMessage());
        } catch (UnsupportedJwtException e) {
            logger.error("Unsupported JWT Token: {}", e.getMessage());
        } catch (IllegalArgumentException e) {
            logger.error("JWT claims string is empty: {}", e.getMessage());
        }
        return false;
    }

}


/*
************************************************************************
*       GETTING JWT FROM HEADER
*************************************************************************
    Getting JWT From Headers
    public String getJwtFromHeader(HttpServletRequest request) {
        // Get bearer token from header
        String bearerToken = request.getHeader("Authorization");

        logger.debug("Authorization Bearer Token: {}", bearerToken);

        // Remove Starting Bearer text and get the token from the header called Authorization.
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }

        Generating Token from user email
    public String generateTokenFromUserEmail(UserDetails userDetails) {
        String username = userDetails.getUsername();

        return Jwts.builder().subject(username)
                .issuedAt(new Date())
                .expiration(new Date((new Date().getTime() + jwtExpirationInMS)))
                .signWith(key())
                .compact();
    }
    public String generateTokenFromUserEmail(String username) {

        return Jwts.builder().subject(username)
                .issuedAt(new Date())
                .expiration(new Date((new Date().getTime() + jwtExpirationInMS)))
                .signWith(key())
                .compact();
    }

*/
