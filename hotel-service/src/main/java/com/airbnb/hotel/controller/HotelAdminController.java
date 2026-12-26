package com.airbnb.hotel.controller;

import com.airbnb.hotel.dto.HotelRequest;
import com.airbnb.hotel.dto.HotelResponse;
import com.airbnb.hotel.service.HotelService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/hotels")
@RequiredArgsConstructor
public class HotelAdminController {

  private final HotelService hotelService;

  @PostMapping
  public ResponseEntity<HotelResponse> createHotel(@Valid @RequestBody HotelRequest request) {

    HotelResponse response = hotelService.createHotel(request);

    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @GetMapping("/{hotelId}")
  public ResponseEntity<HotelResponse> getHotel(@PathVariable Long hotelId) {

    return ResponseEntity.ok(hotelService.getHotelById(hotelId));
  }

  @PutMapping("/{hotelId}")
  public ResponseEntity<HotelResponse> updateHotel(
      @PathVariable Long hotelId, @Valid @RequestBody HotelRequest request) {

    return ResponseEntity.ok(hotelService.updateHotel(hotelId, request));
  }

  @DeleteMapping("/{hotelId}")
  public ResponseEntity<Void> deleteHotel(@PathVariable Long hotelId) {

    hotelService.deleteHotel(hotelId);

    return ResponseEntity.noContent().build();
  }

  @PatchMapping("/{hotelId}/activate")
  public ResponseEntity<Void> activateHotel(@PathVariable Long hotelId) {

    hotelService.activateHotel(hotelId);

    return ResponseEntity.noContent().build();
  }
}
