package com.airbnb.inventory.controller;

import com.airbnb.inventory.dto.InventoryResponse;
import com.airbnb.inventory.dto.InventorySearchRequest;
import com.airbnb.inventory.dto.InventorySearchResponse;
import com.airbnb.inventory.service.InventoryService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/inventory")
@RequiredArgsConstructor
public class InventoryController {

  private final InventoryService inventoryService;

  @GetMapping("/rooms/{roomId}")
  public ResponseEntity<List<InventoryResponse>> getRoomInventory(
      @PathVariable Long roomId,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

    return ResponseEntity.ok(inventoryService.getRoomInventory(roomId, startDate, endDate));
  }

  @GetMapping("/{inventoryId}")
  public ResponseEntity<InventoryResponse> getInventory(@PathVariable Long inventoryId) {

    return ResponseEntity.ok(inventoryService.getInventory(inventoryId));
  }

  @PostMapping("/search")
  public ResponseEntity<Page<InventorySearchResponse>> searchAvailableHotels(
      @Valid @RequestBody InventorySearchRequest request) {

    return ResponseEntity.ok(inventoryService.searchAvailableHotels(request));
  }
}
