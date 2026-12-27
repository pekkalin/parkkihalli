package com.parkinggarage.web;

import com.parkinggarage.service.ParkingService;
import com.parkinggarage.web.dto.ActiveParkingResponse;
import com.parkinggarage.web.dto.ChangeLicensePlateRequest;
import com.parkinggarage.web.dto.ExitResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Operations an attendant performs on parkings in progress, kept apart from the gate API
 * because they are privileged: this is the seam authentication will be applied at.
 */
@RestController
@RequestMapping("/api/admin/parkings")
public class ParkingAdminController {

    private final ParkingService parkingService;

    public ParkingAdminController(ParkingService parkingService) {
        this.parkingService = parkingService;
    }

    @GetMapping
    public List<ActiveParkingResponse> getActiveParkings() {
        return parkingService.getActiveParkings().stream()
                .map(ActiveParkingResponse::from)
                .toList();
    }

    @PostMapping("/{id}/exit")
    public ExitResponse forceExit(@PathVariable long id) {
        return ExitResponse.from(parkingService.forceExit(id));
    }

    @PatchMapping("/{id}")
    public ActiveParkingResponse changeLicensePlate(
            @PathVariable long id, @Valid @RequestBody ChangeLicensePlateRequest request) {
        return ActiveParkingResponse.from(parkingService.changeLicensePlate(id, request.licensePlate()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancel(@PathVariable long id) {
        parkingService.cancelSession(id);
        return ResponseEntity.noContent().build();
    }
}
