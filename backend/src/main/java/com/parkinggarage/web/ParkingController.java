package com.parkinggarage.web;

import com.parkinggarage.domain.ParkingSession;
import com.parkinggarage.service.ParkingService;
import com.parkinggarage.web.dto.EntryRequest;
import com.parkinggarage.web.dto.EntryResponse;
import com.parkinggarage.web.dto.ExitRequest;
import com.parkinggarage.web.dto.ExitResponse;
import com.parkinggarage.web.dto.GarageStatusResponse;
import com.parkinggarage.web.dto.SpotStatusResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/parking")
public class ParkingController {

    private final ParkingService parkingService;

    public ParkingController(ParkingService parkingService) {
        this.parkingService = parkingService;
    }

    @GetMapping("/status")
    public GarageStatusResponse getStatus() {
        return GarageStatusResponse.from(parkingService.getStatus());
    }

    @GetMapping("/spots")
    public List<SpotStatusResponse> getSpots() {
        return parkingService.getSpotStatuses().stream()
                .map(SpotStatusResponse::from)
                .toList();
    }

    @PostMapping("/entry")
    public ResponseEntity<EntryResponse> enter(@Valid @RequestBody EntryRequest request) {
        ParkingSession session = parkingService.enterGarage(request.licensePlate(), request.spotNumber());
        return ResponseEntity.status(HttpStatus.CREATED).body(EntryResponse.from(session));
    }

    @PostMapping("/exit")
    public ExitResponse exit(@Valid @RequestBody ExitRequest request) {
        ParkingSession session = parkingService.exitGarage(request.licensePlate());
        return ExitResponse.from(session);
    }
}
