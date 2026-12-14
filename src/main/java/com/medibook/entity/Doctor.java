package com.medibook.entity;

import jakarta.persistence.*;

import java.time.LocalTime;

@Entity
@Table(name = "doctors")
public class Doctor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String specialization;

    @Column(nullable = false, unique = true)
    private String email;

    /** Daily working hours, e.g. 09:00 to 17:00 */
    @Column(nullable = false)
    private LocalTime workStart;

    @Column(nullable = false)
    private LocalTime workEnd;

    /** Optional profile photo shown on the website. */
    @Column(length = 500)
    private String photoUrl;

    protected Doctor() {
        // required by JPA
    }

    public Doctor(String name, String specialization, String email, LocalTime workStart, LocalTime workEnd) {
        this.name = name;
        this.specialization = specialization;
        this.email = email;
        this.workStart = workStart;
        this.workEnd = workEnd;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public String getSpecialization() { return specialization; }
    public String getEmail() { return email; }
    public LocalTime getWorkStart() { return workStart; }
    public LocalTime getWorkEnd() { return workEnd; }
    public String getPhotoUrl() { return photoUrl; }
    public void setPhotoUrl(String photoUrl) { this.photoUrl = photoUrl; }
}
