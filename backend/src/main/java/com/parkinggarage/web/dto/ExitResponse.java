package com.parkinggarage.web.dto;

import com.parkinggarage.domain.ParkingSession;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

public record ExitResponse(
        String licensePlate,
        int spotNumber,
        Instant entryTime,
        Instant exitTime,
        long durationMinutes,
        BigDecimal priceEuros) {

    public static ExitResponse from(ParkingSession session) {
        long durationMinutes = Duration.between(session.getEntryTime(), session.getExitTime()).toMinutes();
        BigDecimal priceEuros = Euros.fromCents(session.getPriceCents());
        return new ExitResponse(
                session.getLicensePlate(),
                session.getSpotNumber(),
                session.getEntryTime(),
                session.getExitTime(),
                durationMinutes,
                priceEuros);
    }
}
