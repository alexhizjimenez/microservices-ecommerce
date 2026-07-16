package com.ecommerce.inventory_service.mapper;

import com.ecommerce.inventory_service.dto.InventoryRequest;
import com.ecommerce.inventory_service.dto.InventoryResponse;
import com.ecommerce.inventory_service.model.Inventory;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface InventoryMapper {

    Inventory toInventory(InventoryRequest inventoryRequest);

    @Mapping(target = "isStock", expression = "java(inventory.getQuantity() > 0)")
    InventoryResponse toInventoryResponse(Inventory inventory);
}
