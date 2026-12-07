 package org.example.dto;

import jakarta.validation.constraints.*;

public record RegisterRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8, max = 64) String password,
        @NotBlank String firstName,
        @NotBlank String lastName,
        String companyName,
        String phone
) {}
