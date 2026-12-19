package com.MNS.global_shipping_platform.customer.dto;

import com.MNS.global_shipping_platform.customer.CustomerType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CustomerRequest(
                              String companyName,
                              String contactPersonFirstName,
                              String contactPersonLastName,
                              @NotBlank String phoneNumber,
                              @NotBlank @Email String customerEmail,
                              @NotNull CustomerType customerType) {
}
