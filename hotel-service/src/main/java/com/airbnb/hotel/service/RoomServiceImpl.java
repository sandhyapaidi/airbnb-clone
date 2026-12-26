package com.airbnb.hotel.service;

import com.airbnb.hotel.dto.RoomRequest;
import com.airbnb.hotel.dto.RoomResponse;
import com.airbnb.hotel.entity.Hotel;
import com.airbnb.hotel.entity.Room;
import com.airbnb.hotel.exception.ResourceNotFoundException;
import com.airbnb.hotel.exception.UnauthorizedException;
import com.airbnb.hotel.repository.HotelRepository;
import com.airbnb.hotel.repository.RoomRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class RoomServiceImpl implements RoomService {

  private final RoomRepository roomRepository;
  private final RoomEvents events;
  private final org.springframework.jdbc.core.JdbcTemplate db;

  private void lockHotel(Long id) {
    db.queryForList("SELECT pg_advisory_xact_lock(hashtextextended(?,0))", "hotel:" + id);
  }

  private final HotelRepository hotelRepository;

  @Override
  public RoomResponse createRoom(Long hotelId, RoomRequest request) {
    lockHotel(hotelId);

    Hotel hotel = getHotel(hotelId);

    Room room = new Room();

    room.setHotel(hotel);
    room.setType(request.getType());
    room.setBasePrice(request.getBasePrice());
    room.setPhotos(request.getPhotos());
    room.setAmenities(request.getAmenities());
    room.setTotalCount(request.getTotalCount());
    room.setCapacity(request.getCapacity());

    Room savedRoom = roomRepository.saveAndFlush(room);
    events.publish("ROOM_CREATED", savedRoom);

    return mapToResponse(savedRoom);
  }

  @Override
  @Transactional(readOnly = true)
  public List<RoomResponse> getAllRooms(Long hotelId) {

    getHotel(hotelId);

    return roomRepository.findByHotelId(hotelId).stream().map(this::mapToResponse).toList();
  }

  @Override
  @Transactional(readOnly = true)
  public RoomResponse getRoomById(Long hotelId, Long roomId) {

    Room room = getRoom(roomId);

    validateRoomBelongsToHotel(room, hotelId);

    return mapToResponse(room);
  }

  @Override
  public RoomResponse updateRoom(Long hotelId, Long roomId, RoomRequest request) {
    lockHotel(hotelId);

    Room room = getRoom(roomId);
    validateRoomBelongsToHotel(room, hotelId);
    if (!room.getTotalCount().equals(request.getTotalCount())
        || room.getBasePrice().compareTo(request.getBasePrice()) != 0)
      throw new IllegalStateException(
          "Capacity/price changes need the next inventory update workflow");
    room.setType(request.getType());
    room.setBasePrice(request.getBasePrice());
    room.setPhotos(request.getPhotos());
    room.setAmenities(request.getAmenities());
    room.setTotalCount(request.getTotalCount());
    room.setCapacity(request.getCapacity());

    return mapToResponse(roomRepository.save(room));
  }

  @Override
  public void deleteRoom(Long hotelId, Long roomId) {
    lockHotel(hotelId);

    Room room = getRoom(roomId);

    validateRoomBelongsToHotel(room, hotelId);

    events.publish("ROOM_CLOSED", room);
    roomRepository.delete(room);
  }

  private Hotel getHotel(Long hotelId) {
    Hotel ownedHotel =
        hotelRepository
            .findById(hotelId)
            .orElseThrow(() -> new ResourceNotFoundException("Hotel not found"));
    if (!ownedHotel.getOwnerId().equals(com.airbnb.shared.CurrentUser.id()))
      throw new UnauthorizedException("You do not own this hotel");

    return hotelRepository
        .findById(hotelId)
        .orElseThrow(() -> new ResourceNotFoundException("Hotel not found with id: " + hotelId));
  }

  private Room getRoom(Long roomId) {

    Room room =
        roomRepository
            .findById(roomId)
            .orElseThrow(() -> new ResourceNotFoundException("Room not found"));
    getHotel(room.getHotel().getId());
    return room;
  }

  private void validateRoomBelongsToHotel(Room room, Long hotelId) {

    if (!room.getHotel().getId().equals(hotelId)) {

      throw new UnauthorizedException("Room does not belong to this hotel");
    }
  }

  private RoomResponse mapToResponse(Room room) {

    RoomResponse response = new RoomResponse();

    response.setId(room.getId());
    response.setHotelId(room.getHotel().getId());
    response.setType(room.getType());
    response.setBasePrice(room.getBasePrice());
    response.setPhotos(room.getPhotos());
    response.setAmenities(room.getAmenities());
    response.setTotalCount(room.getTotalCount());
    response.setCapacity(room.getCapacity());
    response.setCreatedAt(room.getCreatedAt());
    response.setUpdatedAt(room.getUpdatedAt());

    return response;
  }
}
