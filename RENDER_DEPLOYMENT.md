# Homes deployment on Render

The app remains a single Spring Boot service serving the vanilla frontend and API.
It uses Java 21, JdbcTemplate, PostgreSQL and Flyway; this deployment does not
introduce Hibernate.

## Database
Create a PostgreSQL database in Render. Copy its **internal** host, database
name, username and password. Configure the web service variables:
- `JDBC_DATABASE_URL`: `jdbc:postgresql://<internal-host>:5432/<database-name>`
- `DB_USERNAME`: Render database username
- `DB_PASSWORD`: Render database password
- `HOMES_JWT_SECRET`: long random secret (Render can generate one)
- `HOMES_ADMIN_EMAIL`: email address to bootstrap as ADMIN
- `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET`
- `GEOAPIFY_API_KEY`: new browser key, restricted to the deployed domain
- `HOMES_CORS_ALLOWED_ORIGINS`: blank for same-origin deployment; comma-separated trusted origins only if needed.

## Web service
Connect the repository and deploy the Docker service using the included
`render.yaml`, or create a Docker web service from the repository root.
Health check: `/api/v1/health`. The Dockerfile builds the Maven project with
Java 21 and runs the packaged Spring Boot JAR.

Flyway applies the project's existing migrations at startup. Check deployment
logs for migration and startup errors before opening the site to the public.

## Local development
If `JDBC_DATABASE_URL` is unset, the app uses
`jdbc:postgresql://localhost:5432/homes`. Continue setting local
`DB_PASSWORD`, `HOMES_JWT_SECRET`, Cloudinary variables and `GEOAPIFY_API_KEY`.

## Launch checklist
- Rotate the Geoapify key that was previously hardcoded in the browser bundle.
  Treat that old key as exposed and restrict the replacement to your production
  domain and required APIs.
- Verify Cloudinary uploads and deletions with the production account.
- Test account registration/login, role restrictions, draft creation/editing,
  photo/video upload and deletion, publishing, search, details, map coordinates,
  saved homes, enquiries, viewing requests and admin moderation.
- Configure a custom domain, HTTPS, database backups and monitoring.
- Review `privacy.html` and `terms.html` for the real operator identity,
  contact details, retention practices and third-party processors.
- Never commit production secrets or populated `.env` files.
