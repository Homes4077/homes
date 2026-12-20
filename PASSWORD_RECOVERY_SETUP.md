# Homes password recovery setup

Homes now supports secure email-based password recovery. Reset links are random, stored only as SHA-256 hashes, expire after 30 minutes and are single-use. The password policy is 8–64 characters with at least one letter, one number and one special character.

## Configure SMTP before enabling recovery

The recovery endpoints and pages are present, but email delivery is deliberately disabled until an SMTP sender is configured. For Gmail, create a Google App Password (with 2-Step Verification enabled); do not use your normal Google account password.

Set these environment variables in the same environment that launches Homes:

```text
HOMES_MAIL_ENABLED=true
SMTP_HOST=smtp.gmail.com
SMTP_PORT=587
SMTP_USERNAME=your-sender@gmail.com
SMTP_PASSWORD=your-google-app-password
SMTP_FROM=your-sender@gmail.com
HOMES_PUBLIC_BASE_URL=http://localhost:8080
```

For production, set `HOMES_PUBLIC_BASE_URL` to the HTTPS Homes domain. Keep SMTP credentials out of source control and do not commit them to `.env.example`.

When using the local `run-homes.bat`, add the variables as `set "NAME=value"` lines alongside the other local environment variables. Do not put SMTP credentials in `setup-admin.bat`.

## Endpoints

- `POST /api/v1/auth/forgot-password` with `{ "email": "person@example.com" }`
- `POST /api/v1/auth/reset-password` with `{ "token": "...", "password": "..." }`

The Flyway migration `V10__create_password_reset_tokens.sql` creates the token table automatically on the next application start.
