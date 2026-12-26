package com.botmg3002.canteen.schema.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 6, max = 100, message = "Password must be between 6 and 100 characters")
        String password,

        // Kept optional for backward compatibility; public signup always assigns CUSTOMER.
        String role,

        @NotNull(message = "Phone is required")
        @Positive(message = "Phone must be positive")
        Long phone,

        @NotBlank(message = "Name is required")
        String name
) {
}
