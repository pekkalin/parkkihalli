package com.parkinggarage.web.dto;

import jakarta.validation.constraints.NotBlank;

public record ChangeLicensePlateRequest(@NotBlank String licensePlate) {
}
