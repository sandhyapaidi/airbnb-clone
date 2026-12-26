# Payment and payment-strategy implementation

## Two service boundaries

Payment-service is the application payment owner. Booking is its only command producer;
clients cannot submit a charge amount directly. Payment consumes versioned Kafka PaymentEvent
commands, calls the private strategy connector, and persists payment + result outbox + inbox
within the same transaction. Its public GET checks the user's JWT subject against user_id.

Payment-strategy-service implements provider selection through PaymentStrategy,
PaymentStrategyRegistry, MockSuccessStrategy and MockDeclineStrategy. ProviderLedger persists
operation outcomes by (booking_id, operation) and operation_key. Repeated operations with
a changed amount/provider/currency/key return a conflict rather than running another charge.
Refund validates the original successful charge and full amount.

For a small real application these strategy classes can live inside payment-service.
They are deployed separately here because you requested a payment-strategy service and
want to explore service communication. The separate process adds one HTTP boundary.

| Operation | Communication |
|---|---|
| Client requests payment | POST :9084/bookings/{id}/pay with JWT and provider only |
| Booking requests payment/refund | Kafka airbnb.payment.commands.v1, key=bookingId |
| Payment selects strategy | Bounded REST POST :9086/internal/operations + X-Service-Token |
| Payment reports outcome | Kafka airbnb.payment.results.v1, key=bookingId |
| Booking confirms/releases inventory | Existing inventory commands/results topics |

The app.service-token literal must be different from the JWT signing key. It is not returned to clients,
sent to Kafka or printed by the demo. Production internal authentication should use TLS and
service identities, rather than exposing this local-development shared token.

## Provider pattern

PaymentStrategy has provider(), charge(request), refund(request). Registry maps provider
codes to Spring beans, so PaymentWorkflow does not contain a branch per provider implementation.
MOCK_SUCCESS returns simulated charge/refund success; MOCK_DECLINE returns a decline.
Both are deterministic local simulations. No financial data or credentials are requested.

To add a real provider later:
1. Add a provider adapter and supported-provider configuration in booking/payment.
2. Implement provider checkout/payment-intent creation, verified signed callbacks and lookup.
3. Preserve a stable provider-side idempotency key for charge/refund across all retries.
4. Model pending/unknown outcomes and reconciliation; never convert a timeout into a decline.
5. Return SUCCEEDED only from a verified provider result with matching amount/currency/reference.
6. Test provider-specific capture/refund semantics and cancellation races before enabling it.

The current synchronous mock result must not be reused as a shortcut for asynchronous
3-D Secure, UPI or webhook-based payment providers. Those require additional states and code.

## Reliability

Charge key: booking-{id}-charge. Refund key: booking-{id}-refund. Payment and strategy both
serialize operations per booking with PostgreSQL advisory locks. Kafka commands for one booking
have the same key and preserve order. A transient HTTP error throws, rolls back payment/inbox,
and retries the same operation key. If strategy committed a charge before its response was lost,
it returns the saved result on retry. Outbox/inbox prevent losing results or double-applying
business events after restarts. This is at-least-once messaging with idempotent business effects.

If REFUND arrives before any charge, payment persists a VOIDED tombstone; a later PAY does
not charge. If a charge failed, refund reports VOIDED without invoking the provider.
A successful charge can be fully refunded only once. Duplicate REFUND returns the stored
result without calling the strategy again. Payment failure releases the hold; a late success
against an EXPIRED/CANCELLED/CANCEL_PENDING booking requests refund instead of confirmation.
Inventory may refuse confirmation after expiry even when payment succeeded: that also starts refund.

Booking status and payment status are deliberately separate. Booking can be CANCELLED or EXPIRED
while paymentStatus is REFUND_PENDING. Alert and reconcile if it remains pending. This demo has
no provider outage dashboard, dead-letter recovery automation or refund-policy service.

## Example

POST http://localhost:9084/bookings/1/pay
Authorization: Bearer <accessToken>
Content-Type: application/json

{"provider":"MOCK_SUCCESS"}

Poll GET /bookings/1 for CONFIRMED/paymentStatus=SUCCEEDED.
PATCH /bookings/1/cancel, then poll for CANCELLED/paymentStatus=REFUNDED.
To simulate a decline, use MOCK_DECLINE on a different RESERVED booking. Expect PAYMENT_FAILED
and paymentStatus=FAILED after inventory release.

## Existing database update (standalone)

Create missing airbnb_payment and airbnb_strategy databases in local PostgreSQL as shown in README.
V3__booking_payment adds payment columns to an existing bookings table and removes the old
Hibernate enum CHECK. Fresh business schemas are created by Hibernate with the expanded enum.
Back up any valuable data and test migrations separately before using them outside this demo.
The existing manually confirmed demo bookings have NOT_STARTED payment status; they represent
no real charge and cancellation must not fabricate a refund for them.

References consulted:
- https://docs.spring.io/spring-framework/reference/integration/rest-clients.html
- https://docs.spring.io/spring-kafka/reference/kafka/transactions.html
