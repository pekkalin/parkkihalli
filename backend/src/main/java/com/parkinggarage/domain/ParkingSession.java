package com.parkinggarage.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(uniqueConstraints = {
        @UniqueConstraint(
                name = ParkingSession.UK_ACTIVE_LICENSE_PLATE,
                columnNames = "active_license_plate"),
        @UniqueConstraint(
                name = ParkingSession.UK_ACTIVE_SPOT_NUMBER,
                columnNames = "active_spot_number")
})
public class ParkingSession {

    public static final String UK_ACTIVE_LICENSE_PLATE = "uk_active_license_plate";
    public static final String UK_ACTIVE_SPOT_NUMBER = "uk_active_spot_number";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String licensePlate;

    @Column(nullable = false)
    private int spotNumber;

    @Column(nullable = false)
    private Instant entryTime;

    private Instant exitTime;

    private Long priceCents;

    private String activeLicensePlate;

    private Integer activeSpotNumber;

    protected ParkingSession() {
        // JPA
    }

    public ParkingSession(String licensePlate, int spotNumber, Instant entryTime) {
        this.licensePlate = licensePlate;
        this.spotNumber = spotNumber;
        this.entryTime = entryTime;
        this.activeLicensePlate = licensePlate;
        this.activeSpotNumber = spotNumber;
    }

    public Long getId() {
        return id;
    }

    public String getLicensePlate() {
        return licensePlate;
    }

    public int getSpotNumber() {
        return spotNumber;
    }

    public Instant getEntryTime() {
        return entryTime;
    }

    public Instant getExitTime() {
        return exitTime;
    }

    public Long getPriceCents() {
        return priceCents;
    }

    /**
     * Corrects a licence plate typed wrong at the gate. The active column is only touched
     * while the parking is in progress, so this cannot resurrect a completed session.
     */
    public void changeLicensePlateTo(String licensePlate) {
        this.licensePlate = licensePlate;
        if (this.activeLicensePlate != null) {
            this.activeLicensePlate = licensePlate;
        }
    }

    public void completeWith(Instant exitTime, long priceCents) {
        this.exitTime = exitTime;
        this.priceCents = priceCents;
        this.activeLicensePlate = null;
        this.activeSpotNumber = null;
    }
}
