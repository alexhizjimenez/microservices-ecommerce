package com.ecommerce.product_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record ProductRequestDTO(
        @NotNull(message = "El nombre es requerido")
        @NotBlank(message = "El nombre no debe estar vacio")
        String name,
        String description,
        @Positive(message = "El precio debe ser mayor a 0")
        @NotNull(message = "El precio es requerido")
        BigDecimal price) {
}
