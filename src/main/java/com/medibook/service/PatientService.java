package com.medibook.service;

import com.medibook.dto.PatientRequest;
import com.medibook.dto.PatientResponse;
import com.medibook.entity.Patient;
import com.medibook.exception.BusinessRuleException;
import com.medibook.exception.ResourceNotFoundException;
import com.medibook.repository.PatientRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PatientService {

    private final PatientRepository patientRepository;

    public PatientService(PatientRepository patientRepository) {
        this.patientRepository = patientRepository;
    }

    @Transactional
    public PatientResponse register(PatientRequest req) {
        if (patientRepository.existsByEmail(req.email())) {
            throw new BusinessRuleException("A patient with email " + req.email() + " already exists");
        }
        Patient saved = patientRepository.save(
                new Patient(req.name(), req.email(), req.phone(), req.dateOfBirth()));
        return PatientResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<PatientResponse> findAll() {
        return patientRepository.findAll().stream().map(PatientResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public PatientResponse findById(Long id) {
        return PatientResponse.from(getEntity(id));
    }

    Patient getEntity(Long id) {
        return patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Patient", id));
    }
}
