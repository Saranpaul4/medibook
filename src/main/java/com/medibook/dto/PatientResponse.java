package com.medibook.dto;

import com.medibook.entity.Patient;

import java.time.LocalDate;

public record PatientResponse(
        Long id,
        String name,
        String email,
        String phone,
        LocalDate dateOfBirth
) {
    public static PatientResponse from(Patient p) {
        return new PatientResponse(p.getId(), p.getName(), p.getEmail(), p.getPhone(), p.getDateOfBirth());
    }
}
