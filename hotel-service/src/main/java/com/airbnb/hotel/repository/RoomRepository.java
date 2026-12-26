package com.airbnb.hotel.repository;

import com.airbnb.hotel.entity.Room;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoomRepository extends JpaRepository<Room, Long> {

  List<Room> findByHotelId(Long hotelId);

  long countByHotelId(Long hotelId);

  void deleteAllByHotelId(Long hotelId);
}
