package com.MNS.global_shipping_platform.container.Dto;

import com.MNS.global_shipping_platform.container.ContainerType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ContainerUpdateRequest(
        @NotNull ContainerType containerType,
        @NotNull Integer size,
        @NotNull @Positive Integer weight) {
}
