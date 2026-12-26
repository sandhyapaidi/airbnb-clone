package com.airbnb.hotel.entity;

import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
public class HotelContactInfo {

  private String address;

  private String location;

  private String email;

  private String phoneNumber;
}
