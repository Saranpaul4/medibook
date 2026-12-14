package com.medibook.dto;

import com.medibook.entity.Doctor;

import java.time.LocalTime;

public record DoctorResponse(
        Long id,
        String name,
        String specialization,
        String email,
        LocalTime workStart,
        LocalTime workEnd,
        String photoUrl
) {
    public static DoctorResponse from(Doctor d) {
        return new DoctorResponse(d.getId(), d.getName(), d.getSpecialization(),
                d.getEmail(), d.getWorkStart(), d.getWorkEnd(), d.getPhotoUrl());
    }
}
