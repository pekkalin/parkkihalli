package com.parkinggarage.web.dto;

import com.parkinggarage.domain.ParkingSession;

import java.time.Instant;

public record EntryResponse(String licensePlate, int spotNumber, Instant entryTime) {

    public static EntryResponse from(ParkingSession session) {
        return new EntryResponse(session.getLicensePlate(), session.getSpotNumber(), session.getEntryTime());
    }
}
