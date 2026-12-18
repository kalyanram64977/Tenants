# Household Expense Backend

Spring Boot 3.4 / Java 21 / PostgreSQL backend. This version adds Gmail-only signup, unique case-insensitive names and emails, email OTP verification, BCrypt passwords and JWT token generation on login.

## Configure before starting

Set environment variables in your terminal (PowerShell):

```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/household_expense"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="YOUR_POSTGRES_PASSWORD"
$env:MAIL_USERNAME="yourgmail@gmail.com"
$env:MAIL_APP_PASSWORD="YOUR_16_CHARACTER_GOOGLE_APP_PASSWORD"
$env:JWT_SECRET="GENERATE_A_RANDOM_SECRET_AT_LEAST_32_CHARACTERS_LONG"
mvn spring-boot:run
```

For Gmail SMTP, enable 2-Step Verification on the Google account and create an App Password. Use that App Password, not your normal Gmail password. Never commit credentials to Git.

Flyway applies V2 automatically. V2 adds `email_verified`, case-insensitive unique indexes and OTP storage. If your existing users table already contains duplicate names ignoring case, resolve those duplicates before applying V2.

## Authentication APIs

### 1. Register

`POST http://localhost:8080/api/auth/register`

```json
{"fullName":"Kalyan","email":"yourgmail@gmail.com","password":"StrongPass123"}
```

A six-digit OTP is emailed. OTP expires in five minutes.

### 2. Verify email

`POST http://localhost:8080/api/auth/verify`

```json
{"email":"yourgmail@gmail.com","otp":"123456"}
```

The code above is an example; use the code actually received. Maximum five attempts.

### 3. Login

`POST http://localhost:8080/api/auth/login`

```json
{"email":"yourgmail@gmail.com","password":"StrongPass123"}
```

Returns a signed JWT only after email verification.

## Validation and behavior

- Only addresses ending in `@gmail.com` are accepted (case-insensitive).
- Email and full name uniqueness are case-insensitive and enforced in PostgreSQL.
- Passwords and OTP values are stored as BCrypt hashes.
- Login is blocked until email verification.
- OTP is valid for five minutes and allows at most five incorrect attempts.
- Authentication routes and health endpoint are public. Other routes require authentication.

## Important scope note

This stage returns JWT tokens but does not yet install a JWT request filter to authenticate protected routes. That is the next security integration step before building household APIs. OTP resend endpoint and automated cleanup are also not included yet.
