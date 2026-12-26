package com.airbnb.hotel.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RoomResponse {

  private Long id;

  private Long hotelId;

  private String type;

  private BigDecimal basePrice;

  private String[] photos;

  private String[] amenities;

  private Integer totalCount;

  private Integer capacity;

  private LocalDateTime createdAt;

  private LocalDateTime updatedAt;
}
