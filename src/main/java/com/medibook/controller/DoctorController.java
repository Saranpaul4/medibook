package com.medibook.controller;

import com.medibook.dto.DoctorRequest;
import com.medibook.dto.DoctorResponse;
import com.medibook.service.AppointmentService;
import com.medibook.service.DoctorService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/doctors")
public class DoctorController {

    private final DoctorService doctorService;
    private final AppointmentService appointmentService;

    public DoctorController(DoctorService doctorService, AppointmentService appointmentService) {
        this.doctorService = doctorService;
        this.appointmentService = appointmentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DoctorResponse create(@Valid @RequestBody DoctorRequest request) {
        return doctorService.create(request);
    }

    /** GET /api/doctors or /api/doctors?specialization=Cardiology */
    @GetMapping
    public List<DoctorResponse> list(@RequestParam(required = false) String specialization) {
        return doctorService.findAll(specialization);
    }

    @GetMapping("/{id}")
    public DoctorResponse get(@PathVariable Long id) {
        return doctorService.findById(id);
    }

    /** GET /api/doctors/1/available-slots?date=2026-12-20 */
    @GetMapping("/{id}/available-slots")
    public List<LocalDateTime> availableSlots(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return appointmentService.availableSlots(id, date);
    }
}
