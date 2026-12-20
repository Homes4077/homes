# Homes private beta deployment (Render)

This package excludes IntelliJ metadata, compiled `target` output, local secrets files, and SMTP debug logs.
It retains source code and the Maven wrapper.

## Render Blueprint

1. Push this folder's contents to a **private GitHub repository**. Do not add `.env`, local BAT files, database dumps, or credentials.
2. In Render, choose **New → Blueprint**, connect the private repository, and apply `render.yaml`.
3. The Blueprint creates a free web service and free PostgreSQL database in Oregon. Review the plan before applying.
4. Enter the prompted values in the Render dashboard:
   - `HOMES_ADMIN_EMAIL` (the existing admin account email)
   - `CLOUDINARY_CLOUD_NAME`
   - `CLOUDINARY_API_KEY`
   - `CLOUDINARY_API_SECRET`
   - `GEOAPIFY_API_KEY`
   - `HOMES_PUBLIC_BASE_URL` (after first deployment, set to `https://<your-service>.onrender.com`, then redeploy)
5. Wait for `/health` to report `UP`, then test registration, login, browsing, listing details, media, map, saved homes, enquiries, and admin access.

## Beta limitations to understand

- Render's free web service sleeps after 15 minutes without traffic; waking it can take about a minute.
- Free Render Postgres is limited to 1 GB, has no backups, and expires after 30 days. Upgrade it or export data before expiry.
- Render free web services block outbound SMTP on port 587. Password-reset email will not work on this free plan. Keep `HOMES_MAIL_ENABLED=false` for this beta, or use a paid web service / supported HTTPS email provider before relying on password recovery.
- The Render URL is not access-controlled. Anyone who obtains it can visit and register; share it only with the five testers and do not treat it as a confidential/private system.
- This is a beta environment, not a production launch. Use test data and do not upload sensitive identity or financial documents.
- The Geoapify browser key is public by design; restrict it to the Render hostname after deployment.
- Do not reuse production credentials or local development database contents.

## Database connection

The application now accepts Render's individual `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, and `DB_PASSWORD` values. `JDBC_DATABASE_URL` remains supported as an override.
