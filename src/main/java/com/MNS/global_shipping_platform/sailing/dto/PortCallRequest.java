package com.MNS.global_shipping_platform.sailing.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDateTime;
import java.util.UUID;

public record PortCallRequest(
        @NotNull UUID sailingId,
        @NotNull UUID portId,
        @NotNull @Positive Integer sequenceNumber,
        LocalDateTime departureTime,
        LocalDateTime arrivalTime) {
}
