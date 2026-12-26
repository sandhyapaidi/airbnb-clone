package com.airbnb.booking.dto;

import com.airbnb.booking.entity.BookingStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BookingResponse {

  private String failureReason;
  private String paymentStatus;
  private String paymentProvider;
  private Long id;
  private Long hotelId;
  private Long roomId;
  private Long userId;
  private LocalDate checkInDate;
  private LocalDate checkoutDate;
  private Integer roomsCount;
  private BigDecimal amount;
  private BookingStatus bookingStatus;
  private List<GuestResponse> guests;
  private LocalDateTime createdAt;
  private LocalDateTime updatedAt;

  @Getter
  @Setter
  public static class GuestResponse {
    private Long id;
    private String name;
    private Integer age;
    private String gender;
  }
}
