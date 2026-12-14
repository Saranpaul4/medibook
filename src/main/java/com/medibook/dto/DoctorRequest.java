package com.medibook.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalTime;

public record DoctorRequest(
        @NotBlank(message = "Name is required") String name,
        @NotBlank(message = "Specialization is required") String specialization,
        @NotBlank @Email(message = "Email must be valid") String email,
        @NotNull(message = "Work start time is required") LocalTime workStart,
        @NotNull(message = "Work end time is required") LocalTime workEnd,
        @Size(max = 500) String photoUrl
) {}
