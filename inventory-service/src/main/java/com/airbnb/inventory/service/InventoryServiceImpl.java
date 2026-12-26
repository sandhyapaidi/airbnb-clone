package com.airbnb.inventory.service;

import com.airbnb.inventory.dto.InventoryInitializeRequest;
import com.airbnb.inventory.dto.InventoryResponse;
import com.airbnb.inventory.dto.InventorySearchRequest;
import com.airbnb.inventory.dto.InventorySearchResponse;
import com.airbnb.inventory.entity.Inventory;
import com.airbnb.inventory.exception.InvalidInventoryRequestException;
import com.airbnb.inventory.exception.ResourceNotFoundException;
import com.airbnb.inventory.repository.InventoryRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class InventoryServiceImpl implements InventoryService {

  private final InventoryRepository inventoryRepository;
  private final org.springframework.jdbc.core.JdbcTemplate db;

  /*
   * Number of days for which inventory is initially created.
   *
   * We use 1 year.
   */
  private static final long INVENTORY_YEARS = 1;

  @Override
  public void initializeRoom(InventoryInitializeRequest request) {

    db.update(
        "INSERT INTO room_gate VALUES(?,?) ON CONFLICT DO NOTHING",
        request.getRoomId(),
        request.getHotelId());
    Long mapped =
        db.queryForObject(
            "SELECT hotel_id FROM room_gate WHERE room_id=? FOR UPDATE",
            Long.class,
            request.getRoomId());
    if (!mapped.equals(request.getHotelId()))
      throw new InvalidInventoryRequestException("Room belongs to another hotel");
    LocalDate startDate = LocalDate.now(java.time.ZoneOffset.UTC);

    LocalDate endDate = startDate.plusYears(INVENTORY_YEARS);

    LocalDate currentDate = startDate;

    while (currentDate.isBefore(endDate)) {

      /*
       * Avoid duplicate inventory.
       */
      boolean exists =
          inventoryRepository
              .findByHotelIdAndRoomIdAndDate(request.getHotelId(), request.getRoomId(), currentDate)
              .isPresent();

      if (!exists) {

        Inventory inventory =
            Inventory.builder()
                .hotelId(request.getHotelId())
                .roomId(request.getRoomId())
                .date(currentDate)
                .bookedCount(0)
                .reservedCount(0)
                .totalCount(request.getTotalCount())
                .surgeFactor(BigDecimal.ONE)
                .price(request.getBasePrice())
                .city(request.getCity())
                .closed(false)
                .build();

        inventoryRepository.save(inventory);
      }

      currentDate = currentDate.plusDays(1);
    }

    log.info(
        "Inventory initialized for hotelId={}, roomId={}",
        request.getHotelId(),
        request.getRoomId());
  }

  @Override
  public void deleteRoomInventory(Long roomId) {

    throw new InvalidInventoryRequestException(
        "Physical inventory deletion is disabled; close inventory instead");
  }

  @Override
  @Transactional(readOnly = true)
  public List<InventoryResponse> getRoomInventory(
      Long roomId, LocalDate startDate, LocalDate endDate) {

    validateDates(startDate, endDate);

    return inventoryRepository
        .findByRoomIdAndDateBetween(roomId, startDate, endDate.minusDays(1))
        .stream()
        .map(this::mapToResponse)
        .toList();
  }

  @Override
  @Transactional(readOnly = true)
  public Page<InventorySearchResponse> searchAvailableHotels(InventorySearchRequest request) {

    validateDates(request.getStartDate(), request.getEndDate());

    long nightCount = ChronoUnit.DAYS.between(request.getStartDate(), request.getEndDate());

    Pageable pageable = PageRequest.of(request.getPage(), request.getSize());

    Page<Long> hotelIds =
        inventoryRepository.findAvailableHotelIds(
            request.getCity(),
            request.getStartDate(),
            request.getEndDate(),
            request.getRoomsCount(),
            nightCount,
            pageable);

    List<InventorySearchResponse> response =
        hotelIds.getContent().stream()
            .map(
                hotelId ->
                    new InventorySearchResponse(hotelId, calculateAveragePrice(hotelId, request)))
            .toList();

    return new PageImpl<>(response, pageable, hotelIds.getTotalElements());
  }

  @Override
  @Transactional(readOnly = true)
  public InventoryResponse getInventory(Long inventoryId) {

    Inventory inventory =
        inventoryRepository
            .findById(inventoryId)
            .orElseThrow(
                () -> new ResourceNotFoundException("Inventory not found: " + inventoryId));

    return mapToResponse(inventory);
  }

  @Override
  public void closeInventory(Long inventoryId) {

    Inventory inventory = getInventoryEntity(inventoryId);

    inventory.setClosed(true);

    inventoryRepository.save(inventory);
  }

  @Override
  public void openInventory(Long inventoryId) {

    Inventory inventory = getInventoryEntity(inventoryId);

    inventory.setClosed(false);

    inventoryRepository.save(inventory);
  }

  private BigDecimal calculateAveragePrice(Long hotelId, InventorySearchRequest request) {

    List<Inventory> inventories =
        inventoryRepository.findByHotelIdAndDateBetween(
            hotelId, request.getStartDate(), request.getEndDate().minusDays(1));

    long nights = ChronoUnit.DAYS.between(request.getStartDate(), request.getEndDate());
    return inventories.stream()
        .collect(java.util.stream.Collectors.groupingBy(Inventory::getRoomId))
        .values()
        .stream()
        .filter(
            rows ->
                rows.size() == nights
                    && rows.stream()
                        .allMatch(
                            i ->
                                !i.getClosed()
                                    && i.getTotalCount() - i.getBookedCount() - i.getReservedCount()
                                        >= request.getRoomsCount()))
        .map(
            rows ->
                rows.stream()
                    .map(Inventory::getPrice)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(nights), 2, java.math.RoundingMode.HALF_UP))
        .min(BigDecimal::compareTo)
        .orElse(BigDecimal.ZERO);
  }

  private Inventory getInventoryEntity(Long inventoryId) {

    return inventoryRepository
        .findById(inventoryId)
        .orElseThrow(() -> new ResourceNotFoundException("Inventory not found: " + inventoryId));
  }

  private InventoryResponse mapToResponse(Inventory inventory) {

    InventoryResponse response = new InventoryResponse();

    response.setId(inventory.getId());
    response.setHotelId(inventory.getHotelId());
    response.setRoomId(inventory.getRoomId());
    response.setDate(inventory.getDate());
    response.setBookedCount(inventory.getBookedCount());
    response.setReservedCount(inventory.getReservedCount());
    response.setTotalCount(inventory.getTotalCount());

    int available =
        inventory.getTotalCount() - inventory.getBookedCount() - inventory.getReservedCount();

    response.setAvailableCount(Math.max(available, 0));

    response.setSurgeFactor(inventory.getSurgeFactor());

    response.setPrice(inventory.getPrice());

    response.setCity(inventory.getCity());

    response.setClosed(inventory.getClosed());

    response.setCreatedAt(inventory.getCreatedAt());

    response.setUpdatedAt(inventory.getUpdatedAt());

    return response;
  }

  private void validateDates(LocalDate startDate, LocalDate endDate) {

    if (startDate == null || endDate == null) {

      throw new InvalidInventoryRequestException("Start date and end date are required");
    }

    if (!startDate.isBefore(endDate)) {

      throw new InvalidInventoryRequestException("Start date must be before end date");
    }
  }
}
