# Exact inventory modifications

Your existing Inventory entity already uses hotelId/roomId rather than cross-service JPA
relationships. That separation is retained. Your bookedCount, reservedCount, totalCount,
price, city, closed, surgeFactor and timestamps remain.

Added classes:
- InventoryWorkflow: Kafka reserve/confirm/release consumer; transactional JDBC updates
  use the **same datasource and JPA transaction** as existing inventory code.
- ExpiryJob: schedules expired hold release; each reservation gets its own transaction.
- RoomEventsListener: consumes Hotel events and calls your InventoryService.initializeRoom.

Added tables:
- room_gate: one serialization lock per room type and its hotel mapping.
- reservation: booking_id PK, hotel/room IDs, dates, count, HELD/CONFIRMED/RELEASED/REJECTED/EXPIRED,
  amount snapshot and expires_at. It makes release/confirmation idempotent by booking.
- outbox/inbox/publisher_lock from shared messaging migration.

Modified:
- Inventory entity gains a DB CHECK for nonnegative counts and capacity limits.
- initializeRoom locks room_gate and validates the hotel mapping before creating missing days.
- InventoryRepository search returns distinct hotels with an explicit pagination count query.
- Search price is the lowest nightly average among room types available for every night,
  rather than averaging unavailable/closed room types as well.
- Public initialize/open/close/delete mutations were removed; hotel lifecycle events control them.
- Physical deletion is refused to preserve reservations. Closing stops new sales without deleting history.

Reserve locks room_gate, fetches every requested night and verifies the complete date range,
closed flags and totalCount-bookedCount-reservedCount. It applies no updates when any night
fails. Checkout is exclusive. Pricing comes from Inventory, never from a client-supplied amount.
The saved reservation amount remains unchanged if a future pricing update changes the calendar.

Confirm/release/expiry lock the reservation first and room_gate second. Expiry is checked
at confirmation even if the five-second sweep is delayed. Inbox and business state transitions
prevent a retry from decrementing counts twice. The outbox retains a result until Kafka acknowledges it.

Future stage: safe inventory capacity/price updates with explicit acknowledgements, rolling calendar
extension, provider-specific capture/refund policies, operational reconciliation and lifecycle policies.
