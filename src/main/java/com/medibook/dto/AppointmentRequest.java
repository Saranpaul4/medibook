package com.medibook.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record AppointmentRequest(
        @NotNull(message = "Doctor id is required") Long doctorId,
        @NotNull(message = "Patient id is required") Long patientId,
        @NotNull @Future(message = "Appointment must be in the future") LocalDateTime startTime,
        @Size(max = 255, message = "Reason can be at most 255 characters") String reason
) {}
