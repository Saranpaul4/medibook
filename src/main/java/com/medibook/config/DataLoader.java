package com.medibook.config;

import com.medibook.entity.Appointment;
import com.medibook.entity.Doctor;
import com.medibook.entity.Patient;
import com.medibook.repository.AppointmentRepository;
import com.medibook.repository.DoctorRepository;
import com.medibook.repository.PatientRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Seeds some sample doctors and patients so the API can be tried immediately. */
@Component
@Profile("!test")
public class DataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataLoader.class);

    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;

    public DataLoader(DoctorRepository doctorRepository, PatientRepository patientRepository,
                      AppointmentRepository appointmentRepository) {
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
    }

    @Override
    public void run(String... args) {
        if (doctorRepository.count() > 0) {
            return; // already seeded (e.g. when using MySQL)
        }
        List<Doctor> doctors = doctorRepository.saveAll(List.of(
                new Doctor("Anita Raman", "Cardiology", "anita.raman@medibook.in", LocalTime.of(9, 0), LocalTime.of(13, 0)),
                new Doctor("Vikram Iyer", "Orthopedics", "vikram.iyer@medibook.in", LocalTime.of(10, 0), LocalTime.of(17, 0)),
                new Doctor("Priya Nair", "Dermatology", "priya.nair@medibook.in", LocalTime.of(14, 0), LocalTime.of(19, 0)),
                new Doctor("Rahul Menon", "General Medicine", "rahul.menon@medibook.in", LocalTime.of(8, 0), LocalTime.of(16, 0)),
                new Doctor("Kavya Suresh", "Pediatrics", "kavya.suresh@medibook.in", LocalTime.of(9, 30), LocalTime.of(15, 30)),
                new Doctor("Imran Sheikh", "Neurology", "imran.sheikh@medibook.in", LocalTime.of(11, 0), LocalTime.of(18, 0))
        ));
        // Free photos from Unsplash (https://unsplash.com/license)
        String[] photos = {
                "1659353888906-adb3e0041693", // Anita
                "1712215544003-af10130f8eb3", // Vikram
                "1757125736482-328a3cdd9743", // Priya
                "1637059824899-a441006a6875", // Rahul
                "1623854767648-e7bb8009f0db", // Kavya
                "1612349317150-e413f6a5b16d"  // Imran
        };
        for (int i = 0; i < doctors.size(); i++) {
            doctors.get(i).setPhotoUrl("https://images.unsplash.com/photo-" + photos[i]
                    + "?w=480&h=600&fit=crop&crop=faces");
        }
        doctorRepository.saveAll(doctors);

        List<Patient> patients = patientRepository.saveAll(List.of(
                new Patient("Arun Kumar", "arun.kumar@example.com", "9876543210", LocalDate.of(1995, 4, 12)),
                new Patient("Meena Lakshmi", "meena.l@example.com", "9123456780", LocalDate.of(1988, 11, 3)),
                new Patient("Joseph Daniel", "joseph.d@example.com", "9988776655", LocalDate.of(2001, 7, 21))
        ));

        // A few upcoming appointments so the dashboard isn't empty
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        appointmentRepository.saveAll(List.of(
                new Appointment(doctors.get(0), patients.get(0), tomorrow.atTime(10, 0), "Chest pain follow-up"),
                new Appointment(doctors.get(1), patients.get(1), tomorrow.atTime(11, 30), "Knee pain"),
                new Appointment(doctors.get(3), patients.get(2), tomorrow.atTime(9, 0), "Fever and cold")
        ));
        log.info("Sample data loaded: {} doctors, {} patients, 3 appointments", doctors.size(), patients.size());
    }
}
