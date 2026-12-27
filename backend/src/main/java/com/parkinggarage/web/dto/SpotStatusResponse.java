package com.parkinggarage.web.dto;

import com.parkinggarage.service.ParkingService;

public record SpotStatusResponse(int spotNumber, boolean free) {

    public static SpotStatusResponse from(ParkingService.SpotStatus status) {
        return new SpotStatusResponse(status.spotNumber(), status.free());
    }
}
