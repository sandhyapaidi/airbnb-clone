package com.airbnb.hotel.controller;

import com.airbnb.hotel.dto.HotelInfoResponse;
import com.airbnb.hotel.service.HotelService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/hotels")
@RequiredArgsConstructor
public class HotelBrowseController {

  private final HotelService hotelService;

  @GetMapping("/{hotelId}/info")
  public ResponseEntity<HotelInfoResponse> getHotelInfo(@PathVariable Long hotelId) {

    return ResponseEntity.ok(hotelService.getHotelInfo(hotelId));
  }
}
