package com.airbnb.inventory.repository;

import com.airbnb.inventory.entity.Inventory;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {

  Optional<Inventory> findByHotelIdAndRoomIdAndDate(Long hotelId, Long roomId, LocalDate date);

  List<Inventory> findByRoomIdAndDateBetween(Long roomId, LocalDate startDate, LocalDate endDate);

  List<Inventory> findByHotelIdAndDateBetween(Long hotelId, LocalDate startDate, LocalDate endDate);

  void deleteByRoomId(Long roomId);

  /*
   * Pessimistic locking.
   *
   * Very important for booking concurrency.
   */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query(
      """
      SELECT i
      FROM Inventory i
      WHERE i.roomId = :roomId
        AND i.date >= :startDate
        AND i.date < :endDate
        AND i.closed = false
        AND (
              i.totalCount
              - i.bookedCount
              - i.reservedCount
            ) >= :roomsCount
      ORDER BY i.date
      """)
  List<Inventory> findAndLockAvailableInventory(
      @Param("roomId") Long roomId,
      @Param("startDate") LocalDate startDate,
      @Param("endDate") LocalDate endDate,
      @Param("roomsCount") Integer roomsCount);

  /*
   * Search hotels having inventory available
   * for every requested night.
   */
  @Query(
      value =
          """
          SELECT DISTINCT i.hotel_id FROM inventory i
          WHERE lower(i.city)=lower(:city) AND i.date>=:startDate AND i.date<:endDate
          AND i.closed=false AND i.total_count-i.booked_count-i.reserved_count>=:roomsCount
          GROUP BY i.hotel_id,i.room_id HAVING count(*)=:nightCount ORDER BY i.hotel_id
          """,
      countQuery =
          """
          SELECT count(*) FROM (
           SELECT DISTINCT i.hotel_id FROM inventory i
           WHERE lower(i.city)=lower(:city) AND i.date>=:startDate AND i.date<:endDate
           AND i.closed=false AND i.total_count-i.booked_count-i.reserved_count>=:roomsCount
           GROUP BY i.hotel_id,i.room_id HAVING count(*)=:nightCount
          ) available_hotels
          """,
      nativeQuery = true)
  Page<Long> findAvailableHotelIds(
      @Param("city") String city,
      @Param("startDate") LocalDate startDate,
      @Param("endDate") LocalDate endDate,
      @Param("roomsCount") Integer roomsCount,
      @Param("nightCount") Long nightCount,
      Pageable pageable);
}
