package com.parkinggarage.web.dto;

import jakarta.validation.constraints.NotBlank;

public record ExitRequest(@NotBlank String licensePlate) {
}
