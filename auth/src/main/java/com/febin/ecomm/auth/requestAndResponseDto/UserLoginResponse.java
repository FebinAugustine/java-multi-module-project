package com.febin.ecomm.auth.requestAndResponseDto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Setter
@Getter
public class UserLoginResponse {
    private Long id;
    private String name;
    private String email;
    private List<String> roles;

    public UserLoginResponse() {
    }

    public UserLoginResponse(Long id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
    }

    public UserLoginResponse(Long id, String name, String email, List<String> roles) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.roles = roles;
    }
}
