package com.airbnb.inventory.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InventoryResponse {

  private Long id;

  private Long hotelId;

  private Long roomId;

  private LocalDate date;

  private Integer bookedCount;

  private Integer reservedCount;

  private Integer totalCount;

  private Integer availableCount;

  private BigDecimal surgeFactor;

  private BigDecimal price;

  private String city;

  private Boolean closed;

  private LocalDateTime createdAt;

  private LocalDateTime updatedAt;
}
