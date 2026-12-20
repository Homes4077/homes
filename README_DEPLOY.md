# Homes

Homes is a Spring Boot 4 / Java 21 property discovery application for Kenya.
The project uses PostgreSQL, JdbcTemplate, Flyway, JWT authentication and
Cloudinary media storage. The static frontend is served by Spring Boot.

## Deploy
Read [RENDER_DEPLOYMENT.md](RENDER_DEPLOYMENT.md), configure the environment
variables listed there, then deploy the Docker service from the repository root.

## Important
The Render ZIP is a deployment candidate, not a verified live deployment.
The Maven wrapper could not download its Maven distribution in the packaging
environment, so a clean Maven build has not been confirmed here. Run
`mvnw.cmd -B -DskipTests clean package` on Windows with internet access before
deploying, and fix any compiler/test issues reported by your environment.
