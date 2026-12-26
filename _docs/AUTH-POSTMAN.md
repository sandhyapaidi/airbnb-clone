# Auth: run and test one request at a time

1. Open auth-service/src/main/resources/application.properties. Set your existing PostgreSQL
   URL, username and password. No environment-variable setup is needed.
2. Run com.airbnb.auth.AuthServiceApplication and verify startup on 9081.
3. In Postman, choose No Auth. Avoid inherited/expired Bearer tokens on Auth requests.

## Signup — skip if your test user already exists

POST http://localhost:9081/auth/signup
Body → raw → JSON:

```json
{"name":"Sandhya","email":"sandhya.test@example.com","password":"LearningPass123!"}
```

Expected 201 with numeric id/name/email. AuthController validates input; AuthServiceImpl checks
email uniqueness, maps the DTO, BCrypt-encodes password, assigns GUEST and saves using UserRepository.
A duplicate email in the retained implementation raises a generic error; do not repeatedly signup
an existing user to fix an endpoint issue. Use login instead.

## Login

POST http://localhost:9081/auth/login
Body → raw → JSON:

```json
{"email":"sandhya.test@example.com","password":"LearningPass123!"}
```

Expected 200: {"accessToken":"..."}. Check Postman's cookie jar/Set-Cookie for refreshToken.
AuthenticationManager loads the user via CustomUserDetailsService and checks BCrypt credentials.
JwtService generates an access token (10 minutes) and refresh token (180 days). Issuer is
'airbnb-auth'; token_type is 'access' or 'refresh'. The access token contains numeric user ID
as its subject, email and roles. Refresh is in an HttpOnly cookie with Path=/auth and SameSite=Strict.
Password validation currently applies to login too: existing passwords below 10 characters fail
400 before authentication. This standalone packaging did not change that rule.

## Refresh

POST http://localhost:9081/auth/refresh
No Auth; no body. Use the same hostname and let Postman send its saved refreshToken cookie.
Expected 200 with a new accessToken. Controller reads the cookie; JwtService verifies signature,
issuer, expiry and refresh purpose; service loads user and generates a new access token.
This implementation retains reusable refresh tokens; it does not rotate or revoke them.

## If a request fails

404: verify URL spelling /auth/signup, port 9081 and context path in startup logs.
400: inspect the response validation message (email and 10–72 character password).
401: check credentials/cookie and ensure no inherited stale Bearer token is sent.
Startup DB error: check actual PostgreSQL credentials/database/port. CHANGE_ME must be replaced.
Port already in use: stop the older Auth application instance before starting this copy.

A successful Auth check does not require Hotel, Booking, Payment or Kafka.
