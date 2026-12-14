package com.medibook.service;

import com.medibook.dto.DoctorRequest;
import com.medibook.dto.DoctorResponse;
import com.medibook.entity.Doctor;
import com.medibook.exception.BusinessRuleException;
import com.medibook.exception.ResourceNotFoundException;
import com.medibook.repository.DoctorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DoctorService {

    private final DoctorRepository doctorRepository;

    public DoctorService(DoctorRepository doctorRepository) {
        this.doctorRepository = doctorRepository;
    }

    @Transactional
    public DoctorResponse create(DoctorRequest req) {
        if (!req.workStart().isBefore(req.workEnd())) {
            throw new BusinessRuleException("Work start time must be before work end time");
        }
        if (doctorRepository.existsByEmail(req.email())) {
            throw new BusinessRuleException("A doctor with email " + req.email() + " already exists");
        }
        Doctor doctor = new Doctor(req.name(), req.specialization(), req.email(), req.workStart(), req.workEnd());
        doctor.setPhotoUrl(req.photoUrl());
        Doctor saved = doctorRepository.save(doctor);
        return DoctorResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<DoctorResponse> findAll(String specialization) {
        List<Doctor> doctors = (specialization == null || specialization.isBlank())
                ? doctorRepository.findAll()
                : doctorRepository.findBySpecializationIgnoreCase(specialization);
        return doctors.stream().map(DoctorResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public DoctorResponse findById(Long id) {
        return DoctorResponse.from(getEntity(id));
    }

    /** Used by other services that need the entity, not the DTO. */
    Doctor getEntity(Long id) {
        return doctorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor", id));
    }
}
