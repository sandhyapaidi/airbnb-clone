package com.airbnb.hotel.controller;

import com.airbnb.hotel.dto.RoomRequest;
import com.airbnb.hotel.dto.RoomResponse;
import com.airbnb.hotel.service.RoomService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/hotels/{hotelId}/rooms")
@RequiredArgsConstructor
public class RoomAdminController {

  private final RoomService roomService;

  @PostMapping
  public ResponseEntity<RoomResponse> createRoom(
      @PathVariable Long hotelId, @Valid @RequestBody RoomRequest request) {

    return ResponseEntity.status(HttpStatus.CREATED).body(roomService.createRoom(hotelId, request));
  }

  @GetMapping
  public ResponseEntity<List<RoomResponse>> getAllRooms(@PathVariable Long hotelId) {

    return ResponseEntity.ok(roomService.getAllRooms(hotelId));
  }

  @GetMapping("/{roomId}")
  public ResponseEntity<RoomResponse> getRoom(
      @PathVariable Long hotelId, @PathVariable Long roomId) {

    return ResponseEntity.ok(roomService.getRoomById(hotelId, roomId));
  }

  @PutMapping("/{roomId}")
  public ResponseEntity<RoomResponse> updateRoom(
      @PathVariable Long hotelId,
      @PathVariable Long roomId,
      @Valid @RequestBody RoomRequest request) {

    return ResponseEntity.ok(roomService.updateRoom(hotelId, roomId, request));
  }

  @DeleteMapping("/{roomId}")
  public ResponseEntity<Void> deleteRoom(@PathVariable Long hotelId, @PathVariable Long roomId) {

    roomService.deleteRoom(hotelId, roomId);

    return ResponseEntity.noContent().build();
  }
}
