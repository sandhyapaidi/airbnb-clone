package com.airbnb.hotel.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class HotelRequest {

  @NotBlank(message = "Hotel name is required")
  @Size(max = 150, message = "Hotel name cannot exceed 150 characters")
  private String name;

  @NotBlank(message = "City is required")
  private String city;

  private String[] photos;

  private String[] amenities;

  @Valid private HotelContactRequest contactInfo;

  // Kept for input compatibility; ownership is always taken from the validated JWT.
  private Long ownerId;

  @Getter
  @Setter
  public static class HotelContactRequest {

    private String address;

    private String location;

    @Email(message = "Invalid email")
    private String email;

    private String phoneNumber;
  }
}
