package com.airbnb.hotel.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class HotelInfoResponse {

  private HotelResponse hotel;

  private List<RoomResponse> rooms;
}
