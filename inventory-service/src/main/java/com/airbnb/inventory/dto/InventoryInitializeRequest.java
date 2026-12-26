package com.airbnb.inventory.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InventoryInitializeRequest {

  @NotNull(message = "Hotel ID is required")
  private Long hotelId;

  @NotNull(message = "Room ID is required")
  private Long roomId;

  @NotBlank(message = "City is required")
  private String city;

  @NotNull(message = "Base price is required")
  @DecimalMin(value = "0.0", inclusive = false, message = "Base price must be greater than zero")
  private BigDecimal basePrice;

  @NotNull(message = "Total count is required")
  @Min(value = 1, message = "Total count must be at least 1")
  private Integer totalCount;
}
