package com.febin.ecomm.auth.requestAndResponseDto;

/**
 * Response DTO returned after a seller is created/listed.
 * Intentionally excludes password and any other sensitive fields.
 */
public class SellerSignupResponse {
    private Long id;
    private String name;
    private String email;

    public SellerSignupResponse() {
    }

    public SellerSignupResponse(Long id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
