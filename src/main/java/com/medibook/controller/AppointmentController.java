package com.medibook.controller;

import com.medibook.dto.AppointmentRequest;
import com.medibook.dto.AppointmentResponse;
import com.medibook.service.AppointmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AppointmentResponse book(@Valid @RequestBody AppointmentRequest request) {
        return appointmentService.book(request);
    }

    @GetMapping("/{id}")
    public AppointmentResponse get(@PathVariable Long id) {
        return appointmentService.findById(id);
    }

    /** GET /api/appointments (all), ?patientId=1 or ?doctorId=2 */
    @GetMapping
    public List<AppointmentResponse> list(@RequestParam(required = false) Long patientId,
                                          @RequestParam(required = false) Long doctorId) {
        if (patientId != null) {
            return appointmentService.findByPatient(patientId);
        }
        if (doctorId != null) {
            return appointmentService.findByDoctor(doctorId);
        }
        return appointmentService.findAll();
    }

    @PatchMapping("/{id}/cancel")
    public AppointmentResponse cancel(@PathVariable Long id) {
        return appointmentService.cancel(id);
    }

    @PatchMapping("/{id}/complete")
    public AppointmentResponse complete(@PathVariable Long id) {
        return appointmentService.complete(id);
    }
}
