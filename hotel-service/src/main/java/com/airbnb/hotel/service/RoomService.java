package com.airbnb.hotel.service;

import com.airbnb.hotel.dto.RoomRequest;
import com.airbnb.hotel.dto.RoomResponse;
import java.util.List;

public interface RoomService {

  RoomResponse createRoom(Long hotelId, RoomRequest request);

  List<RoomResponse> getAllRooms(Long hotelId);

  RoomResponse getRoomById(Long hotelId, Long roomId);

  RoomResponse updateRoom(Long hotelId, Long roomId, RoomRequest request);

  void deleteRoom(Long hotelId, Long roomId);
}
