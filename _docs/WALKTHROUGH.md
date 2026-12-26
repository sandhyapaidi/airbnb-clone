# Standalone Postman learning order

Start with docs/AUTH-POSTMAN.md and confirm Auth before proceeding.
All applications run from the IDE with direct values in application.properties.

1. Auth: signup if needed, login, refresh; save user ID and access token.
2. Hotel: we need a HOTEL_MANAGER role to use /admin/hotels endpoints. To promote a local test
   user deliberately, open airbnb_auth in pgAdmin Query Tool and run the SQL below with your ID:

```sql
INSERT INTO user_roles(user_id,roles) VALUES (YOUR_NUMERIC_ID,'HOTEL_MANAGER');
```

   Run it only if that role is not already assigned. Login again afterward for updated roles.
3. Start local Kafka when testing Hotel events. Run Hotel and Inventory separately.
   Create a hotel and room, activate the hotel, then verify open inventory dates.
4. Run Booking: POST /bookings with JWT and Idempotency-Key; poll until RESERVED.
   Add guests if needed. Explain each DTO/entity/listener before moving to payment.
5. Run Payment Strategy on 9086 and Payment on 9085. POST /bookings/{id}/pay with
   {"provider":"MOCK_SUCCESS"}. Poll booking until CONFIRMED/paymentStatus=SUCCEEDED.
6. GET :9085/payments/bookings/{id} to inspect the authenticated user's payment record.
7. Cancel via PATCH /bookings/{id}/cancel and inspect both inventory release and payment refund.
8. On a new reserved booking use MOCK_DECLINE and verify PAYMENT_FAILED/FAILED with restored stock.
9. Test unconfirmed hold expiry after ten minutes. Late payment success requests compensation.

Use requests.http for the exact request shapes, adapting IDs and future dates.
No automatic data promotion, container deployment or gateway is part of these steps.
CANCELLED and REFUND_PENDING can coexist; a cancelled booking does not imply a completed refund.
No real money moves. We can review/test each service individually before continuing.
