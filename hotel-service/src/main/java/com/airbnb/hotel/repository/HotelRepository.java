package com.airbnb.hotel.repository;

import com.airbnb.hotel.entity.Hotel;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HotelRepository extends JpaRepository<Hotel, Long> {

  List<Hotel> findByCityIgnoreCaseAndActiveTrue(String city);

  List<Hotel> findByOwnerId(Long ownerId);
}
