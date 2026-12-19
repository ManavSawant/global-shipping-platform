package com.MNS.global_shipping_platform.booking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record BookingRequest(
        @NotNull UUID originPortId,
        @NotNull UUID destinationPortId,
        @NotBlank String cargoType,
        @NotNull @Positive Integer cargoWeight,
        @NotNull Integer containerSize,
        @NotNull @Positive Integer numberOfContainers
) {}