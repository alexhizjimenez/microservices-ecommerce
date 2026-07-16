package com.ecommerce.inventory_service.dto;


import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record InventoryRequest(
        @NotBlank(message = "No debe estar en blanco el sku")
        String sku,
        @Min(message = "La cantidad debe ser mayor a 0", value = 0)
        Integer quantity
) {
}
