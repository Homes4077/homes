# Homes fixes and local setup

## Changes in this package
- Added an **Edit listing** action to the My Listings dashboard for DRAFT,
  PUBLISHED and ARCHIVED listings. It opens the existing owner-edit form, which
  also mounts the media manager for an existing listing.
- Kept the original database-backed health endpoint at `/health`, permitted it
  through Spring Security, and changed Render's health check to `/health`.
- Added `GEOAPIFY_API_KEY` to `.env.example`; the frontend continues to obtain
  the key from `/api/v1/public-config`.
- Removed hardcoded Cloudinary credentials from `run-homes.bat`. The launcher
  now checks required environment variables instead of silently starting with
  missing configuration.

## Required Windows environment variables
Set these in the same PowerShell window before running `.un-homes.bat`:

```powershell
$env:DB_PASSWORD = "your_database_password"
$env:HOMES_JWT_SECRET = "your_long_random_jwt_secret"
$env:CLOUDINARY_CLOUD_NAME = "your_cloud_name"
$env:CLOUDINARY_API_KEY = "your_cloudinary_api_key"
$env:CLOUDINARY_API_SECRET = "your_cloudinary_api_secret"
$env:GEOAPIFY_API_KEY = "your_geoapify_key"
$env:HOMES_ADMIN_EMAIL = "your_admin_email"
```

Then run:

```powershell
.\mvnw.cmd clean compile
.un-homes.bat
```

The Geoapify key is public in browser traffic by design; restrict it to your
localhost and production domains and only the required Geoapify APIs.

## Media upload requirements
- Sign in using an account with LANDLORD or AGENT role.
- Open My Listings and choose Edit listing. Upload controls appear on the edit
  form after the owned property loads.
- Images: JPEG, PNG or WebP, maximum 10 MB each.
- Videos: MP4 or WebM, maximum 100 MB each.
- Cloudinary credentials must belong to an account with upload and delete
  permissions. This package cannot validate external Cloudinary credentials.

## Deployment health
Render health check must use `/health`, which checks database connectivity and
returns 503 if the database is unavailable.

## Security notice
The previously uploaded launcher contained Cloudinary credentials. Treat those
credentials as exposed and rotate the Cloudinary API secret in the Cloudinary
console, then update the local environment and Render environment variables.
