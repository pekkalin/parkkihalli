package com.parkinggarage.web.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record EntryRequest(
        @NotBlank String licensePlate,
        @Min(1) int spotNumber) {
}
