package com.MNS.global_shipping_platform.booking.dto;

import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record BookingUpdateRequest(
        UUID originPortId,
        UUID destinationPortId,
        String cargoType,
        @Positive Integer cargoWeight,
        @Positive Integer numberOfContainers
) {}
