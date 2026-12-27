package com.parkinggarage.web.dto;

import com.parkinggarage.service.ParkingService;

import java.math.BigDecimal;
import java.time.Instant;

public record ActiveParkingResponse(
        long id,
        int spotNumber,
        String licensePlate,
        Instant entryTime,
        long parkedMinutes,
        BigDecimal runningPriceEuros) {

    public static ActiveParkingResponse from(ParkingService.ActiveParking parking) {
        return new ActiveParkingResponse(
                parking.id(),
                parking.spotNumber(),
                parking.licensePlate(),
                parking.entryTime(),
                parking.parkedFor().toMinutes(),
                Euros.fromCents(parking.runningPriceCents()));
    }
}
