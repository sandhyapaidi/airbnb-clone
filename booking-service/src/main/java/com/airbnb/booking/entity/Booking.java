package com.airbnb.booking.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(
    name = "bookings",
    uniqueConstraints =
        @jakarta.persistence.UniqueConstraint(columnNames = {"user_id", "request_key"}))
@Getter
@Setter
@NoArgsConstructor
public class Booking {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private Long hotelId;

  @Column(nullable = false)
  private Long roomId;

  @Column(nullable = false)
  private Long userId;

  @Column(nullable = false)
  private LocalDate checkInDate;

  @Column(nullable = false)
  private LocalDate checkoutDate;

  @Column(nullable = false)
  private Integer roomsCount;

  @Column(precision = 14, scale = 2)
  private BigDecimal amount;

  @Column(name = "request_key", length = 100)
  private String requestKey;

  private String failureReason;

  @Column(nullable = false)
  private String paymentStatus = "NOT_STARTED";

  private String paymentProvider;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private BookingStatus bookingStatus;

  @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<Guest> guests = new ArrayList<>();

  @Version private Long version;

  @CreationTimestamp
  @Column(updatable = false)
  private LocalDateTime createdAt;

  @UpdateTimestamp private LocalDateTime updatedAt;
}
