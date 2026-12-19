package com.MNS.global_shipping_platform.sailing.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record UpdateSailingRequest(
        @NotBlank String sailingNumber,
        @NotNull LocalDateTime departureTime,
        @NotNull LocalDateTime arrivalTime
) {
}
