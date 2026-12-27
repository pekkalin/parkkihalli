package com.parkinggarage.web.dto;

import com.parkinggarage.service.ParkingService;

public record GarageStatusResponse(long capacity, long occupied, boolean isFull) {

    public static GarageStatusResponse from(ParkingService.GarageStatus status) {
        return new GarageStatusResponse(status.capacity(), status.occupied(), status.isFull());
    }
}
