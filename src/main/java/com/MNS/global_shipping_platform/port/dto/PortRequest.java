package com.MNS.global_shipping_platform.port.dto;

import com.MNS.global_shipping_platform.port.PortStatus;
import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

public record PortRequest(
        @NotBlank String locode,
        @NotBlank String portName,
        @NotBlank String city,
        @NotBlank String country,
        BigDecimal latitude,
        BigDecimal longitude) {
}
