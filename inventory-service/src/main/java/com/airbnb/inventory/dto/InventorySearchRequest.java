package com.airbnb.inventory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InventorySearchRequest {

  @NotBlank(message = "City is required")
  private String city;

  @NotNull(message = "Start date is required")
  private LocalDate startDate;

  @NotNull(message = "End date is required")
  private LocalDate endDate;

  @NotNull(message = "Rooms count is required")
  @Min(value = 1, message = "Rooms count must be at least 1")
  private Integer roomsCount;

  @NotNull
  @Min(0)
  private Integer page = 0;

  @NotNull
  @Min(1)
  @jakarta.validation.constraints.Max(100)
  private Integer size = 10;
}
