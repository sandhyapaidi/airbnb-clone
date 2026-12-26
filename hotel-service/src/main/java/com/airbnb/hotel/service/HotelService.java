package com.airbnb.hotel.service;

import com.airbnb.hotel.dto.HotelInfoResponse;
import com.airbnb.hotel.dto.HotelRequest;
import com.airbnb.hotel.dto.HotelResponse;

public interface HotelService {

  HotelResponse createHotel(HotelRequest request);

  HotelResponse getHotelById(Long hotelId);

  HotelResponse updateHotel(Long hotelId, HotelRequest request);

  void deleteHotel(Long hotelId);

  void activateHotel(Long hotelId);

  HotelInfoResponse getHotelInfo(Long hotelId);
}
