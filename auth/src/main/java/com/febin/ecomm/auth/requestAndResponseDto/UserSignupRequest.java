package com.febin.ecomm.auth.requestAndResponseDto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserSignupRequest {

    @NotBlank(message = "Name is required")
    @Size(min = 3, max = 30, message = "Name should be at least 3 characters")
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Email should be valid")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 7, max = 50, message = "Password should be between 7 and 50 characters")
    @Pattern(
            regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{7,50}$",
            message = "Password must be 7-50 characters long and contain at least one uppercase letter, one lowercase letter, one digit, and one special character"
    )
    private String password;

    public UserSignupRequest() {}

    public UserSignupRequest(String name, String email, String password) {
        setName(name);
        setEmail(email);
        this.password = password; // Passwords should never be modified or altered
    }

    // Defensive Cleaning: Strips out accidental copy-paste whitespace margins automatically
    public void setName(String name) {
        this.name = (name != null) ? name.trim() : null;
    }

    // Critical Normalization: Enforces lowercase and removes whitespace to eliminate duplicate account edge-cases
    public void setEmail(String email) {
        this.email = (email != null) ? email.trim().toLowerCase() : null;
    }

}
