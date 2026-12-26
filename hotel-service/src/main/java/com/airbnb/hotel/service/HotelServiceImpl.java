package com.airbnb.hotel.service;

import com.airbnb.hotel.dto.HotelInfoResponse;
import com.airbnb.hotel.dto.HotelRequest;
import com.airbnb.hotel.dto.HotelResponse;
import com.airbnb.hotel.dto.RoomResponse;
import com.airbnb.hotel.entity.Hotel;
import com.airbnb.hotel.entity.HotelContactInfo;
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
public class HotelServiceImpl implements HotelService {

  private final HotelRepository hotelRepository;
  private final RoomEvents events;
  private final org.springframework.jdbc.core.JdbcTemplate db;

  private void lockHotel(Long id) {
    db.queryForList("SELECT pg_advisory_xact_lock(hashtextextended(?,0))", "hotel:" + id);
  }

  private final RoomRepository roomRepository;

  @Override
  public HotelResponse createHotel(HotelRequest request) {

    Hotel hotel = new Hotel();

    hotel.setName(request.getName());
    hotel.setCity(request.getCity());
    hotel.setPhotos(request.getPhotos());
    hotel.setAmenities(request.getAmenities());
    hotel.setActive(false);
    hotel.setOwnerId(com.airbnb.shared.CurrentUser.id());

    if (request.getContactInfo() != null) {

      HotelContactInfo contactInfo = new HotelContactInfo();

      contactInfo.setAddress(request.getContactInfo().getAddress());

      contactInfo.setLocation(request.getContactInfo().getLocation());

      contactInfo.setEmail(request.getContactInfo().getEmail());

      contactInfo.setPhoneNumber(request.getContactInfo().getPhoneNumber());

      hotel.setContactInfo(contactInfo);
    }

    Hotel savedHotel = hotelRepository.save(hotel);

    return mapToResponse(savedHotel);
  }

  @Override
  @Transactional(readOnly = true)
  public HotelResponse getHotelById(Long hotelId) {

    Hotel hotel = getHotel(hotelId);
    validateOwner(hotel, com.airbnb.shared.CurrentUser.id());
    return mapToResponse(hotel);
  }

  @Override
  public HotelResponse updateHotel(Long hotelId, HotelRequest request) {
    lockHotel(hotelId);

    Hotel hotel = getHotel(hotelId);

    validateOwner(hotel, com.airbnb.shared.CurrentUser.id());
    if (!hotel.getCity().equals(request.getCity()))
      throw new IllegalStateException("City changes need an inventory projection update");

    hotel.setName(request.getName());
    hotel.setCity(request.getCity());
    hotel.setPhotos(request.getPhotos());
    hotel.setAmenities(request.getAmenities());

    if (request.getContactInfo() != null) {

      HotelContactInfo contactInfo = hotel.getContactInfo();

      if (contactInfo == null) {
        contactInfo = new HotelContactInfo();
      }

      contactInfo.setAddress(request.getContactInfo().getAddress());

      contactInfo.setLocation(request.getContactInfo().getLocation());

      contactInfo.setEmail(request.getContactInfo().getEmail());

      contactInfo.setPhoneNumber(request.getContactInfo().getPhoneNumber());

      hotel.setContactInfo(contactInfo);
    }

    return mapToResponse(hotelRepository.save(hotel));
  }

  @Override
  public void deleteHotel(Long hotelId) {
    lockHotel(hotelId);

    Hotel hotel = getHotel(hotelId);

    validateOwner(hotel, com.airbnb.shared.CurrentUser.id());
    roomRepository.findByHotelId(hotelId).forEach(r -> events.publish("ROOM_CLOSED", r));
    roomRepository.deleteAllByHotelId(hotelId);

    hotelRepository.delete(hotel);
  }

  @Override
  public void activateHotel(Long hotelId) {
    lockHotel(hotelId);

    Hotel hotel = getHotel(hotelId);

    validateOwner(hotel, com.airbnb.shared.CurrentUser.id());
    hotel.setActive(true);
    roomRepository.findByHotelId(hotelId).forEach(r -> events.publish("ROOM_OPENED", r));

    hotelRepository.save(hotel);
  }

  @Override
  @Transactional(readOnly = true)
  public HotelInfoResponse getHotelInfo(Long hotelId) {

    Hotel hotel = getHotel(hotelId);

    List<RoomResponse> rooms =
        roomRepository.findByHotelId(hotelId).stream().map(this::mapRoomToResponse).toList();

    return new HotelInfoResponse(mapToResponse(hotel), rooms);
  }

  private Hotel getHotel(Long hotelId) {

    return hotelRepository
        .findById(hotelId)
        .orElseThrow(() -> new ResourceNotFoundException("Hotel not found with id: " + hotelId));
  }

  private void validateOwner(Hotel hotel, Long ownerId) {

    if (!hotel.getOwnerId().equals(ownerId)) {

      throw new UnauthorizedException("You do not own this hotel");
    }
  }

  private HotelResponse mapToResponse(Hotel hotel) {

    HotelResponse response = new HotelResponse();

    response.setId(hotel.getId());
    response.setName(hotel.getName());
    response.setCity(hotel.getCity());
    response.setPhotos(hotel.getPhotos());
    response.setAmenities(hotel.getAmenities());
    response.setActive(hotel.getActive());
    response.setOwnerId(hotel.getOwnerId());
    response.setCreatedAt(hotel.getCreatedAt());
    response.setUpdatedAt(hotel.getUpdatedAt());

    if (hotel.getContactInfo() != null) {

      HotelResponse.HotelContactResponse contact = new HotelResponse.HotelContactResponse();

      contact.setAddress(hotel.getContactInfo().getAddress());

      contact.setLocation(hotel.getContactInfo().getLocation());

      contact.setEmail(hotel.getContactInfo().getEmail());

      contact.setPhoneNumber(hotel.getContactInfo().getPhoneNumber());

      response.setContactInfo(contact);
    }

    return response;
  }

  private RoomResponse mapRoomToResponse(Room room) {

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
