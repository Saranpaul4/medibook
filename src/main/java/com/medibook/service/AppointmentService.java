package com.medibook.service;

import com.medibook.dto.AppointmentRequest;
import com.medibook.dto.AppointmentResponse;
import com.medibook.entity.Appointment;
import com.medibook.entity.AppointmentStatus;
import com.medibook.entity.Doctor;
import com.medibook.entity.Patient;
import com.medibook.exception.BusinessRuleException;
import com.medibook.exception.ResourceNotFoundException;
import com.medibook.repository.AppointmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Core booking logic. All rules about when an appointment can be booked,
 * cancelled or completed live here, not in the controller.
 */
@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final DoctorService doctorService;
    private final PatientService patientService;
    private final Clock clock;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              DoctorService doctorService,
                              PatientService patientService,
                              Clock clock) {
        this.appointmentRepository = appointmentRepository;
        this.doctorService = doctorService;
        this.patientService = patientService;
        this.clock = clock;
    }

    @Transactional
    public AppointmentResponse book(AppointmentRequest req) {
        Doctor doctor = doctorService.getEntity(req.doctorId());
        Patient patient = patientService.getEntity(req.patientId());
        LocalDateTime start = req.startTime().withSecond(0).withNano(0);

        // Rule 1: no booking in the past
        if (!start.isAfter(LocalDateTime.now(clock))) {
            throw new BusinessRuleException("Cannot book an appointment in the past");
        }

        // Rule 2: slots start on the hour or half hour (10:00, 10:30, ...)
        if (start.getMinute() % Appointment.SLOT_MINUTES != 0) {
            throw new BusinessRuleException("Appointments must start on a 30-minute boundary, e.g. 10:00 or 10:30");
        }

        // Rule 3: the whole slot must fit inside the doctor's working hours
        LocalTime slotStart = start.toLocalTime();
        LocalTime slotEnd = slotStart.plusMinutes(Appointment.SLOT_MINUTES);
        if (slotStart.isBefore(doctor.getWorkStart()) || slotEnd.isAfter(doctor.getWorkEnd())) {
            throw new BusinessRuleException("Dr. " + doctor.getName() + " only works between "
                    + doctor.getWorkStart() + " and " + doctor.getWorkEnd());
        }

        // Rule 4: the doctor must be free
        if (appointmentRepository.existsByDoctorIdAndStartTimeAndStatus(doctor.getId(), start, AppointmentStatus.BOOKED)) {
            throw new BusinessRuleException("This slot is already booked for Dr. " + doctor.getName());
        }

        // Rule 5: the patient can't be in two places at once
        if (appointmentRepository.existsByPatientIdAndStartTimeAndStatus(patient.getId(), start, AppointmentStatus.BOOKED)) {
            throw new BusinessRuleException("Patient already has another appointment at this time");
        }

        Appointment saved = appointmentRepository.save(new Appointment(doctor, patient, start, req.reason()));
        return AppointmentResponse.from(saved);
    }

    @Transactional
    public AppointmentResponse cancel(Long appointmentId) {
        Appointment appt = getEntity(appointmentId);
        if (appt.getStatus() != AppointmentStatus.BOOKED) {
            throw new BusinessRuleException("Only BOOKED appointments can be cancelled (current status: "
                    + appt.getStatus() + ")");
        }
        appt.setStatus(AppointmentStatus.CANCELLED);
        return AppointmentResponse.from(appt);
    }

    @Transactional
    public AppointmentResponse complete(Long appointmentId) {
        Appointment appt = getEntity(appointmentId);
        if (appt.getStatus() != AppointmentStatus.BOOKED) {
            throw new BusinessRuleException("Only BOOKED appointments can be marked completed (current status: "
                    + appt.getStatus() + ")");
        }
        appt.setStatus(AppointmentStatus.COMPLETED);
        return AppointmentResponse.from(appt);
    }

    /** Lists every free 30-minute slot for a doctor on a given date. */
    @Transactional(readOnly = true)
    public List<LocalDateTime> availableSlots(Long doctorId, LocalDate date) {
        Doctor doctor = doctorService.getEntity(doctorId);

        Set<LocalDateTime> taken = appointmentRepository
                .findByDoctorIdAndStatusAndStartTimeBetween(doctorId, AppointmentStatus.BOOKED,
                        date.atStartOfDay(), date.atTime(LocalTime.MAX))
                .stream()
                .map(Appointment::getStartTime)
                .collect(Collectors.toSet());

        LocalDateTime now = LocalDateTime.now(clock);
        List<LocalDateTime> free = new ArrayList<>();
        LocalDateTime slot = date.atTime(doctor.getWorkStart());
        LocalDateTime lastStart = date.atTime(doctor.getWorkEnd()).minusMinutes(Appointment.SLOT_MINUTES);

        while (!slot.isAfter(lastStart)) {
            if (slot.isAfter(now) && !taken.contains(slot)) {
                free.add(slot);
            }
            slot = slot.plusMinutes(Appointment.SLOT_MINUTES);
        }
        return free;
    }

    @Transactional(readOnly = true)
    public AppointmentResponse findById(Long id) {
        return AppointmentResponse.from(getEntity(id));
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> findAll() {
        return appointmentRepository.findAllByOrderByStartTimeAsc()
                .stream().map(AppointmentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> findByPatient(Long patientId) {
        patientService.getEntity(patientId); // 404 if patient doesn't exist
        return appointmentRepository.findByPatientIdOrderByStartTimeDesc(patientId)
                .stream().map(AppointmentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> findByDoctor(Long doctorId) {
        doctorService.getEntity(doctorId);
        return appointmentRepository.findByDoctorIdOrderByStartTimeAsc(doctorId)
                .stream().map(AppointmentResponse::from).toList();
    }

    private Appointment getEntity(Long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", id));
    }
}
