# Homes — Render deployment

This repository is configured for a Render Docker web service and a managed PostgreSQL database. The application serves both the vanilla frontend and `/api/v1` from one Spring Boot origin.

## Before deploying

1. Create/choose a Geoapify key. The browser key is public by design; restrict it to the exact production hostname and localhost only if needed. Put it in `src/main/resources/static/js/config/map-config.js` as `YOUR_GEOAPIFY_API_KEY` replacement, then rebuild. Do not use an unrestricted key.
2. Prepare Cloudinary credentials and a dedicated production Cloudinary environment/folder.
3. Generate a strong Base64 JWT secret containing at least 32 random bytes. Example on PowerShell:
   ```powershell
   $bytes = New-Object byte[] 32
   [Security.Cryptography.RandomNumberGenerator]::Fill($bytes)
   [Convert]::ToBase64String($bytes)
   ```
4. Review `render.yaml`, especially the selected region and database plan. The blueprint provisions a paid web service and paid database; choose a plan that fits expected traffic and budget.
5. Push this project to a private Git repository. Do not commit `.env`, real secrets, local database dumps, or credentials.

## Deploy

1. In Render, create a new Blueprint and connect the repository containing `render.yaml`.
2. Review the proposed web service and PostgreSQL database resources and costs before applying.
3. Supply the prompted secret values: `HOMES_JWT_SECRET`, `HOMES_ADMIN_EMAIL`, `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET`, and `GEOAPIFY_API_KEY` (the Geoapify browser key must also be embedded in the static config as described above).
4. Deploy. The Docker build uses Java 21 and Maven, and Render checks `/health`.
5. Confirm the service is healthy, open the public URL, register/login, create a draft listing, upload media, publish a listing, and verify the listing from a separate browser session.
6. Configure the custom domain in Render and update Geoapify allowed referrers to that exact hostname.

## Database

Flyway runs automatically at application startup. Existing databases should retain their existing migration history. A new Render database receives all migrations from `src/main/resources/db/migration`.

Do not manually rerun migrations or reset a production database. Take a backup before any future schema migration.

## Required production checks

- Confirm all nine current migrations apply to an empty database and to a copy of the current development schema.
- Verify admin bootstrap with the intended `HOMES_ADMIN_EMAIL`; do not use a shared/default admin identity.
- Verify role restrictions for HOUSE_HUNTER, LANDLORD, AGENT and ADMIN.
- Verify Cloudinary upload and deletion using production credentials.
- Verify JWT expiry, password change, account deactivation, and ownership restrictions.
- Verify backups and restore procedure for the paid database plan.
- Review privacy policy, terms, cookie disclosures, contact/support details, and Kenyan data-protection obligations before public launch.

## Environment variables

`render.yaml` connects the service to the managed database and prompts for secrets. Never place production secrets in source control.

| Variable | Purpose |
|---|---|
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` | Render PostgreSQL connection |
| `HOMES_JWT_SECRET` | Base64-encoded signing secret (32+ random bytes) |
| `HOMES_ADMIN_EMAIL` | Optional bootstrap admin email |
| `CLOUDINARY_CLOUD_NAME` | Cloudinary account |
| `CLOUDINARY_API_KEY` | Cloudinary API key |
| `CLOUDINARY_API_SECRET` | Cloudinary API secret |
| `GEOAPIFY_API_KEY` | Deployment reference; browser key is configured in static JS |

## Health check

`GET /health` returns HTTP 200 only when the application can execute `SELECT 1` against PostgreSQL. It returns HTTP 503 when the database is unavailable.

## Important limitations

A successful deployment cannot be guaranteed from source files alone. Live credentials, a Render account, a production domain, Geoapify referrer restrictions, Cloudinary configuration, production database migration, and end-to-end testing are required. The source archive provided for this preparation does not include a complete test suite or production secrets.
