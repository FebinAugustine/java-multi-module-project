package com.febin.ecomm.auth.requestAndResponseDto;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Setter
@Getter
public class AdminLoginResponse {
    private Long id;
    private String name;
    private String email;
    private List<String> roles;

    public AdminLoginResponse() {
    }

    public AdminLoginResponse(Long id, String name, String email, List<String> roles) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.roles = roles;
    }

}
