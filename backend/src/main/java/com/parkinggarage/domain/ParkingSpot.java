package com.parkinggarage.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;


@Entity
public class ParkingSpot {

    @Id
    private Integer spotNumber;

    protected ParkingSpot() {
        // JPA
    }

    public ParkingSpot(Integer spotNumber) {
        this.spotNumber = spotNumber;
    }

    public Integer getSpotNumber() {
        return spotNumber;
    }
}
