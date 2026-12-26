# Communication flow

```mermaid
flowchart TD
    C[Client] --> B[Booking]
    B --> K[Kafka]
    K --> I[Inventory]
    I --> K
    K --> P[Payment]
    P --> S[Payment Strategy]
    P --> K
    K --> B
```

Hotel also publishes room-created/opened/closed events to Inventory. Auth supplies JWTs
that downstream services validate locally. Kafka topics are versioned JSON contracts:

| Topic | Producer → Consumer | Event types |
|---|---|---|
| airbnb.rooms.v1 | Hotel → Inventory | ROOM_CREATED, ROOM_OPENED, ROOM_CLOSED |
| airbnb.inventory.commands.v1 | Booking → Inventory | RESERVE, CONFIRM, RELEASE |
| airbnb.inventory.results.v1 | Inventory → Booking | RESERVED, REJECTED, CONFIRMED, RELEASED, EXPIRED |
| airbnb.payment.commands.v1 | Booking → Payment | PAY, REFUND |
| airbnb.payment.results.v1 | Payment → Booking | SUCCEEDED, FAILED, REFUNDED, VOIDED |

Booking has numeric IDs; eventId is UUID. Room events are keyed by roomId; inventory/payment
commands and results are keyed by bookingId. Do not change partition counts while workflows
are in flight without a migration plan. No guest details, passwords, JWTs or internal tokens
are put on Kafka. Payment amounts are the trusted saved Inventory quote in INR.

Booking create: PENDING → inventory reserve → RESERVED or REJECTED.
Payment: RESERVED/GUESTS_ADDED → PAYMENT_PENDING → payment success → CONFIRM_PENDING →
inventory confirmation → CONFIRMED. Decline: PAYMENT_PENDING → RELEASE_PENDING → inventory
release → PAYMENT_FAILED. Hold expiry can interrupt payment/confirmation and triggers compensation.
Cancellation: CANCEL_PENDING → inventory RELEASED → CANCELLED; payment refund proceeds
independently and is visible in paymentStatus. This allows a truthful REFUND_PENDING display.

## Database/Kafka reliability

Business changes and outgoing events commit together in a local outbox. Each relay serializes
publication per database through publisher_lock and sends in sequence, waiting for acknowledgement
before marking sent. A crash after broker acceptance but before DB commit can cause redelivery;
consumers record eventId in inbox in the same transaction as business changes. State guards and
per-booking reservation/payment records additionally deduplicate business operations.
This does not claim a global distributed exactly-once transaction.

Inventory locks room_gate before complete-stay validation; confirm/release/expiry lock reservation
then room_gate. Negative/capacity-overflow counts are blocked by the Inventory table CHECK.
Booking row locks serialize pay/cancel/result races. Payment and strategy advisory locks serialize
operations for one booking. Short mock provider REST calls have a three-second connect timeout and
five-second read timeout; a timeout means retry/unknown outcome, never a fabricated failure result.

## Operating failures

If Kafka, payment or strategy is down, pending states remain visible. Restart the dependency;
unsent outbox rows and unacknowledged commands resume. A poison event retries indefinitely
and blocks its Kafka partition. Investigate logs, consumer lag, outbox sent=false, reservation,
payment and provider_operation records. Do not skip events or mark payments failed just because
of an HTTP/client timeout. An external provider may already have accepted the charge.
The demo does not implement alerting, dead-letter replay, periodic reconciliation or retention cleanup.

Room projection and booking commands use different topics, so wait for the inventory calendar
before creating a booking. Availability/search is advisory; only the locked reservation guarantees
a hold. Reads returning 202/PENDING are not final business success.

API gateway remains a next stage. Route /auth/**, /admin/hotels/**, /hotels/**, /inventory/**,
/bookings/** and the read-only /payments/**; do not expose /internal/operations as a client API.
gRPC can later replace the payment→strategy synchronous REST boundary for comparison.
Kafka and the durable outbox remain useful for asynchronous workflow events.
