package com.airbnb.inventory.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@org.hibernate.annotations.Check(
    constraints =
        "reserved_count >= 0 and booked_count >= 0 and total_count >= reserved_count +"
            + " booked_count")
@Entity
@Table(
    name = "inventory",
    uniqueConstraints = {
      @UniqueConstraint(
          name = "uk_inventory_hotel_room_date",
          columnNames = {"hotel_id", "room_id", "date"})
    })
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Inventory {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /**
   * Logical reference to Hotel Service.
   *
   * <p>No JPA relationship.
   */
  @Column(name = "hotel_id", nullable = false)
  private Long hotelId;

  /**
   * Logical reference to Room in Hotel Service.
   *
   * <p>No JPA relationship.
   */
  @Column(name = "room_id", nullable = false)
  private Long roomId;

  @Column(nullable = false)
  private LocalDate date;

  @Column(nullable = false)
  @Builder.Default
  private Integer bookedCount = 0;

  @Column(nullable = false)
  @Builder.Default
  private Integer reservedCount = 0;

  @Column(nullable = false)
  private Integer totalCount;

  @Column(nullable = false, precision = 5, scale = 2)
  @Builder.Default
  private BigDecimal surgeFactor = BigDecimal.ONE;

  @Column(nullable = false, precision = 10, scale = 2)
  private BigDecimal price;

  @Column(nullable = false)
  private String city;

  @Column(nullable = false)
  @Builder.Default
  private Boolean closed = false;

  @CreationTimestamp
  @Column(nullable = false, updatable = false)
  private LocalDateTime createdAt;

  @UpdateTimestamp
  @Column(nullable = false)
  private LocalDateTime updatedAt;
}
