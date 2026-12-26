package com.airbnb.hotel.dto;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class HotelResponse {

  private Long id;

  private String name;

  private String city;

  private String[] photos;

  private String[] amenities;

  private HotelContactResponse contactInfo;

  private Boolean active;

  private Long ownerId;

  private LocalDateTime createdAt;

  private LocalDateTime updatedAt;

  @Getter
  @Setter
  public static class HotelContactResponse {

    private String address;

    private String location;

    private String email;

    private String phoneNumber;
  }
}
