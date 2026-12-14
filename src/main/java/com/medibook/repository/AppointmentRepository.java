package com.medibook.repository;

import com.medibook.entity.Appointment;
import com.medibook.entity.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    /** Is this doctor already booked at this exact slot? */
    boolean existsByDoctorIdAndStartTimeAndStatus(Long doctorId, LocalDateTime startTime, AppointmentStatus status);

    /** Does this patient already have an appointment at this exact slot (with any doctor)? */
    boolean existsByPatientIdAndStartTimeAndStatus(Long patientId, LocalDateTime startTime, AppointmentStatus status);

    /** All of a doctor's appointments in a time window (used to compute free slots). */
    List<Appointment> findByDoctorIdAndStatusAndStartTimeBetween(
            Long doctorId, AppointmentStatus status, LocalDateTime from, LocalDateTime to);

    List<Appointment> findByPatientIdOrderByStartTimeDesc(Long patientId);

    List<Appointment> findByDoctorIdOrderByStartTimeAsc(Long doctorId);

    List<Appointment> findAllByOrderByStartTimeAsc();
}
