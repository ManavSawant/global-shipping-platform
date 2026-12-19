package com.MNS.global_shipping_platform.vessel.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record VesselRequest(
        @NotBlank String imoNumber,
        @NotBlank String vesselName,
        @NotNull @Positive Integer capacityTeu,
        @NotNull @Min(1900) Integer builtYear
) {
}
