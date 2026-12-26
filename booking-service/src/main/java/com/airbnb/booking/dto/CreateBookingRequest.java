package com.airbnb.booking.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateBookingRequest {

  @NotNull @jakarta.validation.constraints.Positive private Long hotelId;

  @NotNull @jakarta.validation.constraints.Positive private Long roomId;

  @NotNull @FutureOrPresent private LocalDate checkInDate;

  @NotNull private LocalDate checkoutDate;

  @NotNull
  @Min(1)
  @jakarta.validation.constraints.Max(100)
  private Integer roomsCount;
}
