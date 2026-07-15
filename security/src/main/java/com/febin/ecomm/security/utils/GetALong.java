package com.febin.ecomm.security.utils;

import com.febin.ecomm.security.CustomUserDetails;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.core.Authentication;

public class GetALong {

    // HELPER METHOD
    public static Long getALong(Authentication authentication) {

        if (authentication == null || !(authentication
                .getPrincipal() instanceof CustomUserDetails userPrincipal)
        ) {
            throw new AccessDeniedException("Access Denied: Invalid or missing authentication session.");
        }

        // 2. Extract the verified ID (completely untamperable by the frontend client)
        Long activeUserId = userPrincipal.getId();
        return activeUserId;
    }
}
