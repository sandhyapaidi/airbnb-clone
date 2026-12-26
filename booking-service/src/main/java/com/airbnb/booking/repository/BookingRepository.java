package com.airbnb.booking.repository;

import com.airbnb.booking.entity.Booking;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface BookingRepository extends JpaRepository<Booking, Long> {
  List<Booking> findByUserIdOrderByCreatedAtDesc(Long id);

  Optional<Booking> findByUserIdAndRequestKey(Long userId, String requestKey);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select b from Booking b where b.id=:id")
  Optional<Booking> lockById(@org.springframework.data.repository.query.Param("id") Long id);
}
