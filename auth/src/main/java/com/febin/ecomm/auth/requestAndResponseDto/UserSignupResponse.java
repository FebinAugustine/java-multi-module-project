package com.febin.ecomm.auth.requestAndResponseDto;

import lombok.Getter;
import lombok.Setter;

/**
 * Response DTO returned after a user is created/updated/listed.
 * Intentionally excludes password and any other sensitive fields.
 */
@Setter
@Getter
public class UserSignupResponse {
    private Long id;
    private String name;
    private String email;

    public UserSignupResponse() {
    }

    public UserSignupResponse(Long id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
    }

}
