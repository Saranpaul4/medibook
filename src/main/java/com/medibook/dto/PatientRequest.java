package com.medibook.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;

public record PatientRequest(
        @NotBlank(message = "Name is required") String name,
        @NotBlank @Email(message = "Email must be valid") String email,
        @NotBlank @Pattern(regexp = "\\d{10}", message = "Phone must be 10 digits") String phone,
        @Past(message = "Date of birth must be in the past") LocalDate dateOfBirth
) {}
