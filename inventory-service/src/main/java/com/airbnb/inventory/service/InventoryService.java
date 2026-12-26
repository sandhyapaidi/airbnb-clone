package com.airbnb.inventory.service;

import com.airbnb.inventory.dto.InventoryInitializeRequest;
import com.airbnb.inventory.dto.InventoryResponse;
import com.airbnb.inventory.dto.InventorySearchRequest;
import com.airbnb.inventory.dto.InventorySearchResponse;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;

public interface InventoryService {

  void initializeRoom(InventoryInitializeRequest request);

  void deleteRoomInventory(Long roomId);

  List<InventoryResponse> getRoomInventory(Long roomId, LocalDate startDate, LocalDate endDate);

  Page<InventorySearchResponse> searchAvailableHotels(InventorySearchRequest request);

  InventoryResponse getInventory(Long inventoryId);

  void closeInventory(Long inventoryId);

  void openInventory(Long inventoryId);
}
