package com.medibook.service;

import com.medibook.dto.AppointmentRequest;
import com.medibook.dto.AppointmentResponse;
import com.medibook.entity.Appointment;
import com.medibook.entity.AppointmentStatus;
import com.medibook.entity.Doctor;
import com.medibook.entity.Patient;
import com.medibook.exception.BusinessRuleException;
import com.medibook.repository.AppointmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.*;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Pure unit tests: the repository and other services are mocked with Mockito. */
@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    // Frozen "now" = 14 Dec 2026, 08:00
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 14, 8, 0);
    private static final LocalDate TOMORROW = NOW.toLocalDate().plusDays(1);

    @Mock AppointmentRepository appointmentRepository;
    @Mock DoctorService doctorService;
    @Mock PatientService patientService;

    AppointmentService service;
    Doctor doctor;
    Patient patient;

    @BeforeEach
    void setUp() {
        Clock fixed = Clock.fixed(NOW.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new AppointmentService(appointmentRepository, doctorService, patientService, fixed);

        doctor = new Doctor("Anita Raman", "Cardiology", "a@x.com", LocalTime.of(9, 0), LocalTime.of(12, 0));
        doctor.setId(1L);
        patient = new Patient("Arun", "arun@x.com", "9876543210", LocalDate.of(1995, 1, 1));
        patient.setId(10L);
    }

    private void stubLookups() {
        when(doctorService.getEntity(1L)).thenReturn(doctor);
        when(patientService.getEntity(10L)).thenReturn(patient);
    }

    @Test
    void book_validSlot_savesAppointment() {
        stubLookups();
        LocalDateTime slot = TOMORROW.atTime(10, 0);
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(inv -> inv.getArgument(0));

        AppointmentResponse res = service.book(new AppointmentRequest(1L, 10L, slot, "Chest pain"));

        assertThat(res.startTime()).isEqualTo(slot);
        assertThat(res.endTime()).isEqualTo(slot.plusMinutes(30));
        assertThat(res.status()).isEqualTo(AppointmentStatus.BOOKED);
        verify(appointmentRepository).save(any(Appointment.class));
    }

    @Test
    void book_slotAlreadyTaken_throwsConflict() {
        stubLookups();
        LocalDateTime slot = TOMORROW.atTime(10, 0);
        when(appointmentRepository.existsByDoctorIdAndStartTimeAndStatus(1L, slot, AppointmentStatus.BOOKED))
                .thenReturn(true);

        assertThatThrownBy(() -> service.book(new AppointmentRequest(1L, 10L, slot, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already booked");
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void book_patientBusyWithAnotherDoctor_throwsConflict() {
        stubLookups();
        LocalDateTime slot = TOMORROW.atTime(10, 0);
        when(appointmentRepository.existsByPatientIdAndStartTimeAndStatus(10L, slot, AppointmentStatus.BOOKED))
                .thenReturn(true);

        assertThatThrownBy(() -> service.book(new AppointmentRequest(1L, 10L, slot, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Patient already has");
    }

    @Test
    void book_outsideWorkingHours_throws() {
        stubLookups();
        // Doctor works 09:00-12:00, so a 12:00-12:30 slot doesn't fit
        assertThatThrownBy(() -> service.book(new AppointmentRequest(1L, 10L, TOMORROW.atTime(12, 0), null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("only works between");
    }

    @Test
    void book_notOnHalfHour_throws() {
        stubLookups();
        assertThatThrownBy(() -> service.book(new AppointmentRequest(1L, 10L, TOMORROW.atTime(10, 15), null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("30-minute boundary");
    }

    @Test
    void book_inThePast_throws() {
        stubLookups();
        assertThatThrownBy(() -> service.book(new AppointmentRequest(1L, 10L, NOW.minusHours(1), null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("past");
    }

    @Test
    void cancel_completedAppointment_throws() {
        Appointment appt = new Appointment(doctor, patient, TOMORROW.atTime(10, 0), null);
        appt.setStatus(AppointmentStatus.COMPLETED);
        when(appointmentRepository.findById(5L)).thenReturn(Optional.of(appt));

        assertThatThrownBy(() -> service.cancel(5L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Only BOOKED");
    }

    @Test
    void cancel_bookedAppointment_setsCancelled() {
        Appointment appt = new Appointment(doctor, patient, TOMORROW.atTime(10, 0), null);
        when(appointmentRepository.findById(5L)).thenReturn(Optional.of(appt));

        assertThat(service.cancel(5L).status()).isEqualTo(AppointmentStatus.CANCELLED);
    }

    @Test
    void availableSlots_excludesBookedSlots() {
        when(doctorService.getEntity(1L)).thenReturn(doctor);
        Appointment booked = new Appointment(doctor, patient, TOMORROW.atTime(10, 0), null);
        when(appointmentRepository.findByDoctorIdAndStatusAndStartTimeBetween(
                eq(1L), eq(AppointmentStatus.BOOKED), any(), any()))
                .thenReturn(List.of(booked));

        List<LocalDateTime> slots = service.availableSlots(1L, TOMORROW);

        // 09:00-12:00 = 6 slots, minus the 10:00 one
        assertThat(slots).hasSize(5).doesNotContain(TOMORROW.atTime(10, 0));
        assertThat(slots.get(0)).isEqualTo(TOMORROW.atTime(9, 0));
        assertThat(slots.get(slots.size() - 1)).isEqualTo(TOMORROW.atTime(11, 30));
    }
}
