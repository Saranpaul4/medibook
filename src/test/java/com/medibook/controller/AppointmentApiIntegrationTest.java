package com.medibook.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * End-to-end test: starts the full Spring context with the H2 database and
 * calls the REST endpoints through MockMvc, just like a real client would.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class AppointmentApiIntegrationTest {

    @Autowired MockMvc mvc;

    private final String tomorrow = LocalDate.now().plusDays(1).toString();

    private void createDoctorAndPatient() throws Exception {
        mvc.perform(post("/api/doctors").contentType(MediaType.APPLICATION_JSON).content("""
                {"name":"Anita Raman","specialization":"Cardiology","email":"anita@x.com",
                 "workStart":"09:00","workEnd":"12:00"}
                """)).andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(1));

        mvc.perform(post("/api/patients").contentType(MediaType.APPLICATION_JSON).content("""
                {"name":"Arun Kumar","email":"arun@x.com","phone":"9876543210","dateOfBirth":"1995-04-12"}
                """)).andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(1));
    }

    private String bookingJson(String time) {
        return """
                {"doctorId":1,"patientId":1,"startTime":"%sT%s","reason":"Checkup"}
                """.formatted(tomorrow, time);
    }

    @Test
    void fullBookingFlow() throws Exception {
        createDoctorAndPatient();

        // Book 10:00
        mvc.perform(post("/api/appointments").contentType(MediaType.APPLICATION_JSON).content(bookingJson("10:00")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("BOOKED"))
                .andExpect(jsonPath("$.doctorName").value("Anita Raman"));

        // Same slot again -> 409 Conflict
        mvc.perform(post("/api/appointments").contentType(MediaType.APPLICATION_JSON).content(bookingJson("10:00")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("This slot is already booked for Dr. Anita Raman"));

        // 10:00 no longer in available slots (6 total - 1 booked = 5)
        mvc.perform(get("/api/doctors/1/available-slots").param("date", tomorrow))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5));

        // Cancel, then the slot frees up
        mvc.perform(patch("/api/appointments/1/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        mvc.perform(get("/api/doctors/1/available-slots").param("date", tomorrow))
                .andExpect(jsonPath("$.length()").value(6));

        // Cancelling twice -> 409
        mvc.perform(patch("/api/appointments/1/cancel")).andExpect(status().isConflict());
    }

    @Test
    void invalidPatient_returns400WithFieldErrors() throws Exception {
        mvc.perform(post("/api/patients").contentType(MediaType.APPLICATION_JSON).content("""
                {"name":"","email":"not-an-email","phone":"123"}
                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.details.length()").value(3));
    }

    @Test
    void unknownDoctor_returns404() throws Exception {
        mvc.perform(get("/api/doctors/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Doctor not found with id 99"));
    }
}
