package com.febin.ecomm.auth;

import com.febin.ecomm.auth.requestAndResponseDto.UserSignupRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class UserSignupRequestTest {

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        // Initialize the standard Jakarta validator engine explicitly
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            validator = factory.getValidator();
        }
    }

    @Test
    @DisplayName("Should pass validation when given a perfectly valid signup payload")
    void validSignupRequest_Passes() {
        UserSignupRequest request = new UserSignupRequest(
                "John Doe",
                "john.doe@example.com",
                "SecureP@ss123" // Satisfies length, uppercase, lowercase, number, and special character
        );

        Set<ConstraintViolation<UserSignupRequest>> violations = validator.validate(request);
        assertTrue(violations.isEmpty(), "Violations list should be completely empty for valid data");
    }

    @Test
    @DisplayName("Should fail validation and map messages when fields are blank or corrupt")
    void blankFields_FailValidation() {
        UserSignupRequest request = new UserSignupRequest("", "not-an-email", "weak");

        Set<ConstraintViolation<UserSignupRequest>> violations = validator.validate(request);
        assertFalse(violations.isEmpty(), "Violations must occur for invalid data configurations");

        // Verify that the exact messages mapped in your annotations are generated
        boolean hasNameError = violations.stream().anyMatch(v -> v.getMessage().contains("Name is required"));
        boolean hasEmailError = violations.stream().anyMatch(v -> v.getMessage().contains("Email should be valid"));
        boolean hasPasswordError = violations.stream().anyMatch(v -> v.getMessage().contains("Password must be 7-50 characters"));

        assertTrue(hasNameError, "Should catch blank name violation");
        assertTrue(hasEmailError, "Should catch corrupt email syntax format");
        assertTrue(hasPasswordError, "Should reject passwords failing complexity criteria requirements");
    }

    @Test
    @DisplayName("Should verify that data cleaning lifecycle normalization trims and lowercase items")
    void lifecycleHooks_NormalizeInputData() {
        UserSignupRequest request = new UserSignupRequest(
                "  Jane Smith  ",
                " JANE.SMITH@Domain.COM  ",
                "ValidP@ss99"
        );

        // Assert that your custom setter logic executed cleanup instantly on instantiation
        assertEquals("Jane Smith", request.getName(), "Name should be cleanly stripped of padding margins");
        assertEquals("jane.smith@domain.com", request.getEmail(), "Email should be forced completely to lowercase");

        Set<ConstraintViolation<UserSignupRequest>> violations = validator.validate(request);
        assertTrue(violations.isEmpty(), "Normalized request fields should pass all validations smoothly");
    }
}
