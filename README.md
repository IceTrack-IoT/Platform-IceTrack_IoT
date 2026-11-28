# IceTrack Platform API

> Spring Boot REST API for ice tracking — Java 26 · Spring Boot 4.1.1 · PostgreSQL 18 · Docker-ready.

[![Java](https://img.shields.io/badge/Java-26-orange?style=for-the-badge&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.1.1-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-18-336791?style=for-the-badge&logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?style=for-the-badge&logo=docker&logoColor=white)](https://docs.docker.com/compose/)
[![Swagger](https://img.shields.io/badge/Swagger-OpenAPI-85EA2D?style=for-the-badge&logo=swagger&logoColor=black)](https://swagger.io/)

Exposes versioned resources under `/api/v1/*` (e.g. `/api/v1/authentication`, `/api/v1/users`, `/api/v1/profiles/owners`, `/api/v1/profiles/technicians`) with OpenAPI/Swagger docs out of the box.

---

## Table of Contents

- [Features](#features)
- [Tech Stack](#tech-stack)
- [Prerequisites](#prerequisites)
- [Services (Compose)](#services-compose)
- [Configuration](#configuration)
- [API conventions](#api-conventions)
- [User authentication](#user-authentication)
- [Alerts and notifications](#alerts-and-notifications)
- [Edge devices](#edge-devices)
- [Edge configuration, events and grants](#edge-configuration-events-and-grants)
- [Service requests](#service-requests)
- [Maintenance windows](#maintenance-windows)
- [Sites, address verification and reports](#sites-address-verification-and-reports)
- [Real-time telemetry stream](#real-time-telemetry-stream)
- [Integration events and technician metrics](#integration-events-and-technician-metrics)
- [Run locally with Docker](#run-locally-with-docker)
- [Access](#access)
- [Useful commands](#useful-commands)
- [Troubleshooting](#troubleshooting)

---

## Features

- **Auth built-in** — local sign-up/sign-in + Google OIDC deferred registration (`/google/verify` → `/google/complete-registration/{owner|technician}`), explicit Google account linking (`/google/link`), role explicit local sign-up (`/sign-up/{owner|technician}`), JWT bearer auth with a `role` claim (JJWT 0.13.0), rotating refresh tokens (`/refresh-token`), `/logout` and `/me`; see [User authentication](#user-authentication)
- **Role-channel authorization** — owners sign in only through the `WEB` channel and technicians only through `MOBILE`; uniform `401` on bad credentials and per-address/per-account sign-in throttling (`429`)
- **Alert lifecycle** — `OPEN` → `ACKNOWLEDGED` → `RESOLVED` / `DISMISSED`, recording who did each transition and when; dismissal requires a reason; see [Alerts and notifications](#alerts-and-notifications)
- **Immutable roles** — every account is `OWNER_ROLE` or `TECHNICIAN_ROLE`, chosen once at registration, and gets its `OwnerProfile` / `TechnicianProfile` in the same transaction
- **IAM + Profiles** bounded contexts (`/api/v1/authentication`, `/api/v1/users`, `/api/v1/roles`, `/api/v1/profiles/owners`, `/api/v1/profiles/technicians`)
- **Edge device authentication** — IoT boards call the edge routes (`POST /api/v1/telemetry`, `POST /api/v1/telemetry/events`, `/api/v1/devices/me/**`) with an `X-API-Key` header and no user JWT; see [Edge devices](#edge-devices)
- **Edge configuration and grants** — gateways poll `GET /api/v1/devices/me/config` (ETag / `304`) for thresholds, alert policy and technician edge grants; excursion events open and resolve alerts; see [Edge configuration, events and grants](#edge-configuration-events-and-grants)
- **Maintenance windows** — gateway-reported windows put the unit in `MAINTENANCE`, suppress excursion alerts for the instants they cover, link to the service request in progress and are audited with `GET /api/v1/maintenance-windows`; see [Maintenance windows](#maintenance-windows)
- **Transactional outbox and technician metrics** — service request events are delivered at least once to a technician metrics read model and to notifications; owners read `GET /api/v1/profiles/technicians/{id}/public`; see [Integration events and technician metrics](#integration-events-and-technician-metrics)
- **Real-time telemetry stream** — owners receive readings and alert status changes of their own units over Server-Sent Events, opened with a single-use stream ticket; see [Real-time telemetry stream](#real-time-telemetry-stream)
- **OpenAPI first** — springdoc-openapi 3.1.1 with Swagger UI; every operation documents the standard error body for `400`, `401`, `429`, `500` and `503`; see [API conventions](#api-conventions)
- **Postgres persistence** — Spring Data JPA/Hibernate with custom snake-case + pluralized naming strategy
- **Docker-first dev loop** — multi-stage build, Compose healthchecks, dev/prod overlays

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 26 |
| Framework | Spring Boot 4.1.1 (Web, Data JPA, Validation, Security, OAuth2 Resource Server) |
| Database | `postgres:18-alpine` (database `icetrack`) |
| Build | Maven 3.9 (`mvnw` wrapper included) |
| Runtime | Multi-stage `Dockerfile` (Maven 3.9 + Temurin 26 build → Temurin 26 JRE) |
| Docs | springdoc-openapi 3.1.1 |

## Prerequisites

- [ ] Docker Desktop (or Docker Engine + Compose v2)
- [ ] Ports `8080` (API) and `5432` (Postgres) free
- [ ] Files in project root: `Dockerfile`, `docker-compose.yml`, `docker-compose.dev.yml`, `.env`

## Services (Compose)

Base file `docker-compose.yml` defines:

- `db` — Postgres 18, `POSTGRES_USER=postgres`, `POSTGRES_PASSWORD=postgres`, `POSTGRES_DB=icetrack`, with `pg_isready` healthcheck. Named volume `pgdata`.
- `app` — built from `.` (`Dockerfile`), waits for `db` healthy (`service_healthy`).

Dev overlay `docker-compose.dev.yml` adds:

- `db` — `5432:5432`, volume `pgdata:/var/lib/postgresql`
- `app` — `8080:8080`, `env_file: .env`, `SPRING_PROFILES_ACTIVE=dev`

> Production uses `docker-compose.prod.yml` instead (`SPRING_PROFILES_ACTIVE=prod`, host-mounted volume, `restart: unless-stopped`).

## Configuration

Defaults come from `src/main/resources/application.properties`:

| Variable | Default | Description |
|---|---|---|
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/icetrack` | JDBC URL (override in `.env` for Docker networking, e.g. `jdbc:postgresql://db:5432/icetrack`) |
| `SPRING_DATASOURCE_USERNAME` | `postgres` | DB user |
| `SPRING_DATASOURCE_PASSWORD` | none (required) | DB password; startup fails without it |
| `SPRING_PROFILES_ACTIVE` | `dev` | Set to `dev` by `docker-compose.dev.yml` |
| `JAVA_OPTS` | serial GC, heap capped at 60% of container memory, metaspace and stack limits | JVM flags of the Docker image (see `Dockerfile`); override to resize the heap for a larger instance |
| `GCS_CREDENTIALS_JSON` / `FCM_CREDENTIALS_JSON` | empty | Content of the Google service-account keys, for platforms that cannot mount files (Railway). Takes precedence over `GCS_CREDENTIALS_PATH` / `FCM_CREDENTIALS_PATH`; used when `REPORTING_STORAGE_PROVIDER=gcs` / `PUSH_PROVIDER=fcm` |
| `JWT_SECRET` | none (required) | Base64-encoded HS512 signing key of at least 64 decoded bytes, e.g. `openssl rand -base64 64 \| tr -d '\n'` (the command wraps its output, so without stripping the line break only the first line reaches `.env` and the key is too short); startup fails when it is missing, blank, not Base64 or too short |
| `JWT_EXPIRATION_MINUTES` | `30` | Access token TTL |
| `REFRESH_TOKEN_EXPIRATION_DAYS` | `7` | Refresh token TTL (each refresh rotates the token) |
| `REFRESH_TOKEN_REUSE_GRACE_SECONDS` | `20` | Window in which re-presenting a just-rotated refresh token is a concurrent refresh (`401 REFRESH_TOKEN_RECENTLY_ROTATED`, retry once) instead of a replay (`401 REFRESH_TOKEN_REPLAY_DETECTED`, revokes all sessions); `0` disables it |
| `REFRESH_TOKEN_PURGE_CRON` | `0 0 3 * * *` | Schedule of the purge of expired refresh tokens (Spring cron) |
| `GOOGLE_CLIENT_ID` | `google-client-id` | Google OIDC client ID for `id_token` validation |
| `SIGN_IN_RATE_LIMIT_MAX_FAILURES` | `5` | `401` answers a client address or an account may collect within one window before sign-in answers `429` |
| `SIGN_IN_RATE_LIMIT_WINDOW_MINUTES` | `5` | Length of the sign-in throttling window |
| `EDGE_GRANT_TTL_HOURS` | `24` | Lifetime of the edge grant issued when a technician accepts a service request |
| `MAINTENANCE_WINDOW_EXPIRY_GRACE_MINUTES` | `30` | Minutes after its expiration an open maintenance window is closed by the platform as `EXPIRED`, when its gateway never reported the end |
| `MAINTENANCE_WINDOW_EXPIRY_SWEEP_MS` | `60000` | Interval of the sweep that closes those overdue windows |
| `OFFLINE_DETECTION_ENABLED` | `true` | Runs the offline detection, which marks silent units offline and raises `DEVICE_OFFLINE` alerts |
| `OFFLINE_DETECTION_DELAY_MS` / `OFFLINE_DETECTION_INITIAL_DELAY_MS` | `60000` / `60000` | Interval between two detection rounds (one synchronization window), and delay before the first |
| `OFFLINE_DETECTION_LOCK_LEASE_MS` | `50000` | Lease a round takes in `scheduled_task_locks`, so only one instance runs it; keep it shorter than the interval |
| `OUTBOX_DISPATCH_DELAY_MS` | `2000` (`5000` in the `prod` profile) | Interval at which the transactional outbox delivers pending integration events |
| `ADDRESS_VALIDATION_SECRET` | none (required) | Base64-encoded key, at least 32 decoded bytes, that signs address validation tokens (`openssl rand -base64 32`); startup fails when it is missing, not Base64 or too short. It is separate from `JWT_SECRET` |
| `GOOGLE_MAPS_API_KEY` | `YOUR_MAPS_DEMO_KEY` | Google Maps Geocoding key; with the placeholder every address validation answers `503` |
| `OUTBOX_MAX_ATTEMPTS` | `10` | Failed deliveries after which an outbox event is no longer tried (it stays in `outbox_events`, unpublished) |
| `TELEMETRY_STREAM_MAX_PENDING_TICKETS_PER_OWNER` | `10` | Unredeemed stream tickets one owner may hold; one more answers `429` |
| `TELEMETRY_STREAM_MAX_PENDING_TICKETS` | `10000` | Stream tickets the instance keeps in total; one more answers `429` |
| `TELEMETRY_STREAM_MAX_PER_OWNER` | `10` | Telemetry streams one owner may keep open; opening one more closes the oldest |
| `TELEMETRY_STREAM_HEARTBEAT_MS` | `25000` | Interval of the heartbeat comment written to every open stream |
| `APP_TASK_POOL_CORE_SIZE` / `APP_TASK_POOL_MAX_SIZE` / `APP_TASK_POOL_QUEUE_CAPACITY` | `8` / `16` / `5000` | Default `@Async` pool (push notifications, maintenance window notices) |
| `TOMCAT_MAX_THREADS` / `TOMCAT_MAX_CONNECTIONS` | `200` / `8192` | Request threads and open connections; an open telemetry stream holds a connection, not a thread |
| `DB_POOL_MAX_SIZE` / `DB_CONNECTION_TIMEOUT_MS` | `10` / `5000` (`5` pool size in the `prod` profile, with `DB_POOL_MIN_IDLE=1`) | Database connection pool size, and how long a request waits for a free connection before failing |

`server.port` is `8080`. Hibernate `ddl-auto` is `update`.

**Thread pools.** Readings are ingested on the request threads and hold a database connection for a few milliseconds. Slow work has its own bounded pool: the default `@Async` pool for push notifications, `reportTaskExecutor` (1 to 2 threads) for reports, and `streamTaskExecutor` (4 to 8 threads, queue of 1000) for every write to a telemetry stream. When the stream pool's queue is full, the oldest pending update is dropped with a warning. Three scheduler threads run the periodic jobs, so a slow outbox run or offline detection round never delays the stream heartbeat. These defaults are sized for 500 reading batches per minute with a p95 ingestion latency of at most 500 ms; the device API key check on every edge request is a SHA-256 digest looked up through the unique index on `devices.api_key_digest`, so it costs microseconds.

## API conventions

**Naming.** Every JSON field and every query parameter is `snake_case`. The query parameters below were renamed in this version, and the old names are no longer read, so clients must be updated with it:

| Endpoint | Old name | New name |
|---|---|---|
| `GET /api/v1/notifications` | `unreadOnly` | `unread_only` |
| `GET /api/v1/service-requests` | `assignedTo` | `assigned_to` |
| `GET /api/v1/assets/equipments` | `equipmentType`, `siteId` | `equipment_type`, `site_id` |
| `GET /api/v1/maintenance-windows` | `equipmentId` | `equipment_id` |

Path variables keep their names (`{equipmentId}`, `{siteId}`, ...): they only appear in the documentation, never on the wire.

**Equipment directory and site names.** `GET /api/v1/assets/equipments/directory` (owner JWT) returns the identity of every unit of the caller, sorted by name and unpaged: `id`, `uid`, `name`, `equipment_type`, `status`, `site_id` and `site_name`. Optional `site_id` and `status` (comma-separated). It carries no telemetry, so it only changes when a unit or a site is created, renamed or changes status. Every `EquipmentResource` also carries the read-only `site_name`.

**Conditional reads.** The equipment directory and `GET /api/v1/alert-policies` return an `ETag`, a digest of the answer. Sending it back in `If-None-Match` answers `304` with an empty body while the answer is unchanged. CORS exposes `ETag`, `Retry-After`, `X-Telemetry-Bucket` and `Idempotent-Replayed`, so a browser application can read them.

**Retrying a creation (`Idempotency-Key`).** `POST /api/v1/service-requests`, `/reviews`, `/devices`, `/assets/equipments`, `/assets/sites` and `/reports` accept an optional `Idempotency-Key` header: a UUID the client generates once per submission and resends only when it retries that submission. Keys are remembered per caller and endpoint for 24 hours, in the `idempotency_records` table. A retry with the same body is answered with the stored status and body plus `Idempotent-Replayed: true`, without running again. The same key with another body, or while the first request is still running, answers `409 IDEMPOTENCY_KEY_CONFLICT` (`details: "in progress"` and `Retry-After: 1` in the second case). A key that is not a UUID answers `400 VALIDATION_ERROR`. Only a successful (2xx) answer is stored; a failed first request frees the key. A replay of `POST /devices` answers the device without `api_key`, which is never stored: rotate the key to see a new one.

**Concurrent edits (`version` and `If-Match`).** `SiteResource`, `EquipmentResource`, `OwnerProfileResource` and `DashboardConfigResource` carry `version`, which grows on every change. `PUT /assets/sites/{id}` and `/address`, `PUT /assets/equipments/{id}`, `/threshold` and `/status`, `PUT /profiles/owners/{id}`, and the dashboard `PUT .../layout`, `PUT .../defaults` and `PATCH .../cards/{cardId}/visibility` accept `If-Match: "<version>"` (quoted or bare). A version other than the current one answers `409 CONCURRENT_MODIFICATION_CONFLICT`, `details` naming the current version, and changes nothing; a malformed header answers `400`. Without `If-Match` the behavior is unchanged: only writes that overlap in time are refused. A unit's `version` does not move with telemetry (readings, `online`, maintenance coverage), only with what the owner edits.

**Session bootstrap.** `GET /api/v1/me/context` (any authenticated user) answers, with `Cache-Control: no-store`, the signed-in `user` (`id`, `username`, `email`, `role`, `provider`), its `owner_profile` (`null` for a technician), its `dashboard_config` (`null` while not set up), `counts` (`sites`, `equipment`; `0` for a technician) and `server_time`. It never carries a token. `GET /api/v1/profiles/owners/me` (owner) and `GET /api/v1/profiles/dashboard-configs/me` (any authenticated user) read the caller's profile and configuration without an account identifier; they answer `404 OWNER_NOT_FOUND` / `404 DASHBOARD_CONFIG_NOT_FOUND` when there is none. `OwnerProfileResource` carries the address both composed (`address`) and in the parts an update takes (`street`, `number`, `city`, `postal_code`, `country`).

**Equipment connectivity.** Every `EquipmentResource` carries `connectivity`, evaluated by the server on every read with the offline detection's rule: `state` (`REPORTING`, `SILENT`, `NEVER_REPORTED`, or `NOT_MONITORED` for a `DEACTIVATED` unit), `last_received_at` (server arrival time of the latest batch, stored in `equipments.last_received_at`), `silent_after_seconds` (60 × the policy's `missed_sync_windows_for_offline`), `silent_since` (only when `SILENT`), `under_maintenance` and `evaluated_at`. A client keeps it current with `skew = evaluated_at - now`. `online` is deprecated and kept for compatibility. The equipment directory does not carry `connectivity`, so its `ETag` stays stable.

**Errors.** Error answers carry the standard body `{"code": "...", "message": "...", "details": "..."}` (`ErrorResponse` in the OpenAPI document). The `401` of the edge routes is empty, and an endpoint documents its own body where it differs, such as the candidates of `422 ADDRESS_NOT_VERIFIED`. `message` is always present (a code without a message of its own falls back to a generic text), and validation `details` name the snake_case request properties (`Field min_celsius: ...`), sorted and without repetitions. The OpenAPI document declares the standard body for these codes on every operation, without per-method repetition:

| Code | Documented on |
|---|---|
| `400 VALIDATION_ERROR` | every operation taking parameters or a body; a required query parameter that is missing also answers `400` |
| `401 UNAUTHORIZED` | every operation that requires a JWT; a missing or invalid bearer token is now answered with the standard body instead of the container's default error page |
| `429 TOO_MANY_REQUESTS` | `sign-in/local`, `google/verify`, `google/link`, `validate-address`, `geocoding/retry` and `stream-ticket`, with a `Retry-After` header |
| `500 UNEXPECTED_ERROR` | every operation; `details` carries only a reference to the server log |
| `503 GEOCODING_UNAVAILABLE` | `validate-address` and `geocoding/retry`, with a `Retry-After` header |

Public routes (sign-in, sign-up, the Google token exchange, refresh, logout and the telemetry stream) are documented as requiring no security scheme.

## User authentication

All endpoints live under `/api/v1/authentication`. Errors use the standard `{code, message, details}` body.

**Client channel.** `sign-in/local`, `google/verify` and `google/link` require `"channel": "WEB" | "MOBILE"`. `WEB` admits only `OWNER_ROLE`, `MOBILE` only `TECHNICIAN_ROLE`. Valid credentials on the wrong channel answer `403 ROLE_CHANNEL_MISMATCH` (the message names the application to use) and issue no token. The channel is checked after the credentials, so it never reveals an account's role to someone without its password. A session keeps its channel: `/refresh-token` accepts an optional `channel`, and one that differs from the session's answers `403 ROLE_CHANNEL_MISMATCH` without consuming the refresh token. `google/complete-registration/owner` implies `WEB` and `/technician` implies `MOBILE`, so an existing Google account of the other role gets `403` there too.

**Local sign-in** (`POST /sign-in/local`, body `username`, `password`, `channel`). `username` accepts a username or the profile's email (matched case-insensitively). An unknown account, a Google-only account and a wrong password all answer the same `401 BAD_CREDENTIALS` ("Invalid username, email, or password"). When no stored hash exists, the password is still compared against a dummy hash of the same cost, so response time does not reveal whether an account exists. Missing fields answer `400 VALIDATION_ERROR` naming the field.

**Google** (`POST /google/verify`, body `id_token`, `channel`):

| Situation | Answer |
|---|---|
| Token forged, expired, malformed, wrong audience, or email not verified | `401 INVALID_TOKEN` ("Unable to authenticate with Google"); the same on `/google/link` and `/google/complete-registration/*` |
| Google identity already bound to an account | `200` with tokens (subject to the channel) |
| Verified email unknown to the platform | `404 GOOGLE_ACCOUNT_NOT_FOUND`; complete the onboarding |
| Verified email belongs to an account registered with a password | `409 ACCOUNT_LINK_REQUIRED`; never linked silently |

`POST /google/link` (body `id_token`, `password`, `channel`) links the Google identity to the password account whose profile uses the verified Google email, after checking that account's password (`401 BAD_CREDENTIALS` otherwise), then signs it in. An email Google has not verified is never matched against existing accounts. A linked account keeps its password and can still sign in locally.

**Password policy.** Local sign-up (`/sign-up/owner`, `/sign-up/technician`) requires a password of 8 to 64 characters with at least one uppercase letter, one lowercase letter and one digit, otherwise `400 VALIDATION_ERROR`. Sign-in does not check the policy, so existing accounts keep working.

**Email normalization.** Emails are trimmed and lowercased at sign-up, at sign-in and from Google, and by the profiles `EmailAddress` value object, so `Ana@x.com` and `ana@x.com` are the same account. Rows stored before this change keep their original case; normalize them once with `UPDATE profiles SET email_address = lower(trim(email_address));` (check first that no two rows collide).

**Throttling.** `sign-in/local`, `google/verify` and `google/link` count every `401` against the client address, and `sign-in/local` also against the submitted username or email. After `SIGN_IN_RATE_LIMIT_MAX_FAILURES` failures within `SIGN_IN_RATE_LIMIT_WINDOW_MINUTES`, further requests answer `429 TOO_MANY_REQUESTS` with a `Retry-After` header until the window ends. A successful sign-in clears the account's count, not the address's. Counters are in memory, per instance. Behind a reverse proxy, set `server.forward-headers-strategy` so the client address is not the proxy's.

## Alerts and notifications

**Alert lifecycle** (`/api/v1/alerts`, owner JWT for transitions):

| Transition | Endpoint | Allowed from | Records |
|---|---|---|---|
| Acknowledge | `PUT /{alertId}/acknowledge` | `OPEN` | `acknowledged_by`, `acknowledged_at` |
| Resolve | `PUT /{alertId}/resolve` | `OPEN`, `ACKNOWLEDGED` | `resolved_by`, `resolved_at` |
| Dismiss | `PUT /{alertId}/dismiss`, body `{"reason": "...", "evidence": "..."}` | `OPEN`, `ACKNOWLEDGED` | `dismissed_by`, `dismissed_at`, `dismiss_reason`, `dismiss_evidence` |

The actor is always the authenticated caller (IAM user id). `reason` is mandatory, at most 500 characters; `evidence` is optional, at most 1000. A missing or blank reason answers `400 VALIDATION_ERROR`. A transition the status forbids answers `409 INVALID_STATUS_TRANSITION`; an alert the caller does not own answers `404 ALERT_NOT_FOUND`. An alert resolved automatically, because readings returned within range, has `resolved_by: null`. Dismissed alerts are excluded from the thermal excursion report figures.

**Owner-wide reads** (owner JWT). They answer for every unit of the caller at once, so a client never asks unit by unit; a `site_id` or `equipment_id` filter that is not the caller's answers `404`:

| Endpoint | Answers |
|---|---|
| `GET /api/v1/alerts` | The alerts of every unit, active or closed, paged (`{content, page, size, total_elements, total_pages}`), newest first. Filters: `status`, `equipment_id`, `site_id`, `type`, `severity` (comma-separated where plural), `opened_from`, `opened_to`. `page` defaults to `0`, `size` to `20`, capped at `100` |
| `GET /api/v1/alert-policies` | The policy applicable to each unit: `{equipment_id, source, policy}`, `source` being `EQUIPMENT` or `DEFAULT`. Optional `equipment_id` list of at most 100; units of another owner are left out, not refused. Conditional (`ETag` / `304`) |
| `GET /api/v1/dashboard/summary` | The dashboard totals: sites, units per status, units `reporting` / `silent` / `never_reported` (judged by the server clock against each unit's offline window), active alerts per status and severity, service requests per status and linked devices. Optional `site_id` |

**Offline detection.** Every `OFFLINE_DETECTION_DELAY_MS` (60 s) a connected unit whose latest batch arrived at least its offline window ago (60 s × `missed_sync_windows_for_offline`, 3 minutes by default) is marked offline and gets a `DEVICE_OFFLINE` alert, unless a maintenance window covers it; the owner is notified and the stream receives the alert and a `connectivity-changed` event. The next batch resolves the alert. With several instances, one runs each round: it takes a lease in the `scheduled_task_locks` table first. `EQUIPMENT_UPTIME` reports are computed from these alerts.

**Telemetry history.** `GET /api/v1/telemetry/equipment/{id}?from=...&to=...` returns every stored batch. With `bucket` (`1m`, `5m`, `15m`, `1h`, `6h` or `auto`) the batches are aggregated into epoch-aligned buckets, oldest first, each with `bucket_start`, `bucket_end`, `min_temperature`, `max_temperature`, `avg_temperature` and `avg_humidity` (weighted by `sample_count`), `sample_count`, `batch_count`, `under_maintenance`, `door_open_seconds` and `last_received_at`. Empty buckets are omitted, so a gap is a real gap in reporting. `auto` picks the smallest bucket that keeps the answer at or below `max_points` (10 to 2000, default 500); the `X-Telemetry-Bucket` header names the bucket used. An unknown bucket, `max_points` out of range, `from` after `to`, or a fixed bucket that would exceed 2000 points answers `400`.

Thermal excursion alerts are opened only by the edge gateway's `THERMAL_EXCURSION_DETECTED` event (see [Edge configuration, events and grants](#edge-configuration-events-and-grants)), with severity `CRITICAL`, never by a single reading batch. Every alert response also carries the triggering reading (`triggering_reading_id`, `triggering_temperature`, `triggering_recorded_at`) and `total_duration_seconds` once closed.

**Notifications** (`/api/v1/notifications`, the recipient is always the authenticated caller, owner or technician):

- `GET /api/v1/notifications?page=0&size=20&unread_only=false` returns `{items, page, size, total_elements, total_pages}`, most recent first. Dismissed notifications are never listed. `size` defaults to `20` and is capped at `100`; a negative `page` or a `size` below `1` answers `400`. Optional filters, combined with each other: `severity` and `type` (comma-separated; an unknown value answers `400 VALIDATION_ERROR` naming the parameter) and `equipment_id`. They only narrow the caller's own notifications, so a unit of another owner yields an empty page.
- `PUT /api/v1/notifications/read-all` marks every unread notification of the caller as read, or only those matching the optional `severity`, `type` and `equipment_id` filters. No body. Idempotent: a second call updates `0`.
- `PUT /api/v1/notifications/read` with `{"notification_ids": [12, 13, 20]}` (1 to 100 identifiers, otherwise `400`) marks those notifications as read; identifiers not addressed to the caller, already read or dismissed are skipped silently.
- Both bulk reads answer `200` with `{"updated_count": 7, "unread_count": 0}`, the unread count after the change, so the badge needs no second request.
- Every notification carries `created_at`, when it was raised, and `service_request_id` when it is about a service request (assignment, rejection, cancellation, or a maintenance window linked to a request), `null` otherwise. Notifications stored before `created_at` existed carry the moment the column was added.
- `GET /api/v1/notifications/unread-count` returns `{"unread_count": 7}`: notifications neither read nor dismissed.
- `PUT`/`DELETE /api/v1/notifications/device-tokens` register or remove the caller's FCM token; `403` only for an account with neither an owner nor a technician profile.

What creates a notification, and for whom:

| Source | Recipient | `type` / `severity` |
|---|---|---|
| Alert raised | Owner of the unit | `TEMPERATURE_EXCURSION` (or the alert type) / the alert severity |
| Technician assigned or reassigned | New technician (request, service type, priority, unit, site, date); the replaced technician, if any | `SERVICE_REQUEST_UPDATE` / `INFO` |
| Request rejected | Owner, with the technician's reason | `SERVICE_REQUEST_UPDATE` / `WARNING` |
| Request canceled | Technician assigned at the time, if any, with the owner's reason | `SERVICE_REQUEST_UPDATE` / `WARNING` |
| Maintenance window opened or closed | Owner of the unit (origin, times, order and technician when known, closure reason) | `MAINTENANCE_WINDOW` / `INFO` |
| Maintenance window opened with no service request | Owner of the unit, at once | `UNLINKED_MAINTENANCE_WINDOW` / `WARNING` |

`message` is composed once, in English, from the `notification.*` keys of `messages.properties`. Every notification also carries `message_key` and `message_params`, the same text in machine form, so a client renders it in the user's language and falls back to `message` for a key it does not know:

| `message_key` | `message_params` |
|---|---|
| `alert.temperature_excursion.raised` | `equipment_id`, `equipment_name`, `temperature`, `limit` (`MAX` or `MIN`), `threshold` |
| `alert.device_offline.raised` | `equipment_id`, `equipment_name`, `silent_minutes` |
| `alert.sensor_failure.raised` | `equipment_id`, `equipment_name` |
| `alert.door_open.raised` | `equipment_id`, `equipment_name` |
| `maintenance_window.button_limit_reached` | `equipment_id`, `equipment_name` |
| `service_request.assigned` | `service_request_id`, `equipment_name`, `technician_name` |
| `service_request.unassigned` | `service_request_id`, `equipment_name` |
| `service_request.rejected` | `service_request_id`, `equipment_name`, `reason` |
| `service_request.canceled` | `service_request_id`, `equipment_name`, `reason` |
| `maintenance_window.opened` | `equipment_name`, `origin` (`APP` or `BUTTON`) |
| `maintenance_window.closed` | `equipment_name`, `closure_reason` |

A value that is not known when the notification is raised (a renamed unit's name, a peak inside the band) is left out of `message_params` rather than sent as `null`. Values are strings or numbers, never markup; `reason` is user content and is shown as typed. Notifications stored before templates existed carry `message_key: "notification.untemplated"` and empty `message_params` (columns `notifications.message_key` and `message_params`).

## Edge devices

Two separate security filter chains guard the API:

| Chain | Routes | Credential |
|---|---|---|
| Edge | `POST /api/v1/telemetry`, `POST /api/v1/telemetry/events`, `/api/v1/devices/me/**` | `X-API-Key: it_dev_<64 hex>` only; a user JWT is not accepted |
| User | everything else | `Authorization: Bearer <JWT>`; `GET /api/v1/telemetry/stream` takes a stream ticket instead (see [Real-time telemetry stream](#real-time-telemetry-stream)) |

The edge endpoints are `POST /api/v1/telemetry`, `POST /api/v1/telemetry/events` and `GET /api/v1/devices/me/config`. A missing, unknown, revoked or malformed key answers `401`. The key identifies the device and its equipment, so telemetry is stored under the identifiers the key is paired with. `equipment_id` / `device_id` in the body are optional and, when sent, must match (`403` otherwise). There is no device authentication endpoint.

**Device lifecycle** (`/api/v1/devices`, owner JWT):

| Action | Endpoint | Result |
|---|---|---|
| Pair | `POST /api/v1/devices` | `201` with the API key, shown only once. `404` if the equipment is not the caller's; `409` "Device already paired" if the board is linked to an equipment, or "Equipment already has a paired device" |
| Rotate key | `POST /{deviceId}/rotate-api-key` | `200` with a new key; the old one stops working. Also how a `REVOKED` device resumes |
| Revoke | `PUT /{deviceId}/status` `{"new_status": "REVOKED"}` | Key invalidated immediately; device stays linked to its equipment |
| Unpair | `POST /{deviceId}/unpair` | Equipment link and key cleared; both the board and the equipment can be paired again |
| List | `GET /api/v1/devices` | Every device linked (paired or revoked) to the caller's units, ordered by `device_uid`. Optional `equipment_id`, `site_id`, `status` and `connectivity` (comma-separated) and `search` (uid or board model); `page` and `size` together return `{content, page, size, total_elements, total_pages}`. A site or unit that is not the caller's answers `404`; an unknown `status` or `connectivity` answers `400` |

Every device response carries `paired_equipment_name` and `paired_site_id`, both `null` when unpaired, and `connectivity`, evaluated by the server on every read: `state` (`REPORTING`, `SILENT`, `NEVER_REPORTED` when paired with no batch yet, `KEY_REVOKED` for a `REVOKED` device, `UNPAIRED`), `silent_after_seconds` (the offline window of the paired unit's policy; `null` when unpaired), `silent_since` (`last_seen_at` plus the window, only when `SILENT`) and `evaluated_at`. Silence is measured from `last_seen_at`, the server arrival time. The `connectivity` filter is applied after that evaluation, so a paged answer with it counts only the matching devices.

Statuses are `UNPAIRED`, `PAIRED` and `REVOKED`. Keys are stored only as SHA-256 digests (unique index on `devices.api_key_digest`).

**Telemetry ingestion** (`POST /api/v1/telemetry`) answers `201` for a new batch and `200` with the stored reading when the same `reading_uid` is resubmitted. Every new batch, in the same transaction, sets the unit `online` (unless `DEACTIVATED`) and moves its `last_reading_at` / `last_known_temperature` to the batch's `recorded_at` / `avg_temperature` (never backwards for a batch delivered late), sets the device's `last_seen_at` to the arrival time, and resolves the unit's active `DEVICE_OFFLINE` alert.

**Device offline detection.** A unit is offline once no reading arrived for `60 s × missed_sync_windows_for_offline` of its alert policy (3 minutes by default). `EquipmentConnectivityCommandService` marks such units offline and raises one `OPEN`, `WARNING` `DEVICE_OFFLINE` alert each (none during a maintenance window, never a second one while one is active), which notifies the owner. `OfflineDetectionScheduler` runs the detection every `OFFLINE_DETECTION_DELAY_MS` (60 s); `OFFLINE_DETECTION_ENABLED=false` switches it off.

Each batch carries temperatures twice:

- `raw_min/max/avg_temperature`: what the DHT11 measured.
- `min/max/avg_temperature`: the raw values corrected by the calibration offset the edge applied. Thresholds are evaluated on these.

Both sets are stored. Optional fields are `light_level_max` (0–100 %), `door_open_seconds` and `presence_detected`; an omitted presence is stored as unavailable (`null`), never as `false`.

Any of the following is rejected with `400` "Invalid reading payload" and nothing is stored:

- a raw temperature outside 0–50 °C, or a humidity outside 20–90 % (DHT11 range)
- a calibrated temperature more than 5 °C away from its raw value
- `min <= avg <= max` not holding, for either set
- `light_level_max` outside 0–100, or a negative `door_open_seconds`
- `sample_count` outside 1–360
- a missing `applied_config_version`
- a non-numeric value

**Equipment rules:** thresholds must lie within 0–30 °C with `min_celsius < max_celsius`. Types are `DISPLAY_CASE`, `COLD_ROOM`, `REFRIGERATOR` and `OTHER`. Statuses are `ACTIVE`, `MAINTENANCE`, `REPAIR` and `DEACTIVATED`, with these transitions:

- `ACTIVE` → `MAINTENANCE` / `REPAIR` / `DEACTIVATED`
- `MAINTENANCE` → `ACTIVE` / `REPAIR` / `DEACTIVATED`
- `REPAIR` → `ACTIVE` / `DEACTIVATED`
- `DEACTIVATED` → `ACTIVE`

`MAINTENANCE` is also entered and left automatically by maintenance windows (see [Maintenance windows](#maintenance-windows)): an `ACTIVE` unit moves to `MAINTENANCE` when a window opens and returns to `ACTIVE` when it closes. A unit `REPAIR` or `DEACTIVATED` keeps its status during a window, and a status the owner sets while a window is open is kept when the window closes.

## Edge configuration, events and grants

**Configuration version.** Every equipment has a `config_version` (returned in `EquipmentResponse`), starting at `1`. It goes up by one, atomically, whenever anything the gateway enforces changes:

- the threshold (`PUT /api/v1/assets/equipments/{id}/threshold`, whose response already carries the new version);
- the probe calibration offset (`PUT /api/v1/assets/equipments/{id}/calibration`, `calibration_offset_celsius` from -5 to +5 °C, `400 VALIDATION_ERROR` outside it; returned as `calibration_offset_celsius` in `EquipmentResponse`);
- the unit's alert policy, including its door policy: `door_open_light_threshold_percent` (1-100, default 30), `door_open_alert_minutes` (1-60, default 3) and `light_debounce_seconds` (1-60, default 5), optional in `PUT /api/v1/alert-policies` (an omitted value keeps the current one);
- an edge grant of one of its service requests being issued or revoked.

**Configuration poll** (`GET /api/v1/devices/me/config`, `X-API-Key`): returns `config_version`, `min_celsius`, `max_celsius`, `sustained_excursion_minutes`, `hysteresis_margin_celsius`, `missed_sync_windows_for_offline`, `grants` (`sha256`, `technician_id`, `service_request_id`, `expires_at`), `door_open_light_threshold_percent`, `door_open_alert_minutes`, `light_debounce_seconds` and `calibration_offset_celsius` for the unit the key is paired with. The `ETag` header is `"<config_version>"`; sending it back in `If-None-Match` answers `304` with an empty body while nothing changed. `404` when the paired unit no longer exists.

**Edge grants** (`it_grt_` + 64 hex characters; only the SHA-256 digest is stored):

| Event | Effect |
|---|---|
| Technician accepts (`PUT /api/v1/service-requests/{id}/accept`) | A grant is issued; the response carries `edge_grant.token`, shown only there |
| Owner reassigns, owner cancels, technician completes the intervention | The request's grants are revoked |
| Technician regenerates (`POST /api/v1/service-requests/{id}/edge-grant`) | Previous grant revoked, a new one issued and returned once. Assigned technician only (`403` otherwise), request `ACCEPTED` or `IN_PROGRESS` (`409` otherwise) |

Grants expire after `EDGE_GRANT_TTL_HOURS`. Every issuance and revocation moves the unit's `config_version`, so the gateway learns about it on its next poll.

**Edge events** (`POST /api/v1/telemetry/events`, `X-API-Key`), idempotent by `event_uid`:

| `type` | Result | Status |
|---|---|---|
| `THERMAL_EXCURSION_DETECTED` (requires `temperature_celsius`) | Opens a `CRITICAL` alert dated at `occurred_at`; `reading_uid`, when sent and stored for this unit, becomes the triggering reading | `201` `ALERT_OPENED` |
| `THERMAL_EXCURSION_DETECTED` while an alert is `OPEN` or `ACKNOWLEDGED` | Nothing opened | `200` `ALERT_ALREADY_ACTIVE` |
| `THERMAL_EXCURSION_DETECTED` with `occurred_at` inside a maintenance window | Nothing opened; existing alerts untouched | `200` `SUPPRESSED_BY_MAINTENANCE` |
| `THERMAL_EXCURSION_NORMALIZED` (optional `peak_temperature_celsius`) | Resolves the active alert, recording peak and total duration | `200` `ALERT_RESOLVED` |
| `THERMAL_EXCURSION_NORMALIZED` with no active alert | Nothing changes | `200` `NO_ACTIVE_ALERT` |
| `MAINTENANCE_WINDOW_STARTED` (requires `origin`; optional `technician_id`, `service_request_id`) | Opens the unit's maintenance window at `occurred_at` | `201` `MAINTENANCE_WINDOW_OPENED` |
| `MAINTENANCE_WINDOW_STARTED` with `origin: APP` while a `BUTTON` window is active | The active window becomes `APP`, keeps its id, gains technician and order, expires 2 h after `occurred_at` | `200` `MAINTENANCE_WINDOW_PROMOTED` |
| `MAINTENANCE_WINDOW_STARTED` while any other window is active | The active window is kept | `200` `MAINTENANCE_ALREADY_ACTIVE` |
| `MAINTENANCE_WINDOW_ENDED` (requires `closure_reason`; optional `start_event_uid`) | Closes the window opened by `start_event_uid`, or the active one, at `occurred_at` | `201` `MAINTENANCE_WINDOW_CLOSED` |
| `MAINTENANCE_WINDOW_ENDED` with no matching open window | Nothing changes | `200` `NO_ACTIVE_MAINTENANCE` |
| `SENSOR_FAULT_DETECTED` (requires `reason`: `INVALID_READINGS` or `FROZEN_VALUE`) | Opens a `WARNING` `SENSOR_FAULT` alert, never a `DEVICE_OFFLINE` one, since the unit keeps reporting | `201` `ALERT_OPENED`, or `200` `ALERT_ALREADY_ACTIVE` |
| `SENSOR_FAULT_CLEARED` | Resolves the active `SENSOR_FAULT` alert | `200` `ALERT_RESOLVED` or `NO_ACTIVE_ALERT` |
| `DOOR_OPENED` (optional `presence_detected`, `during_maintenance`) | Stored as context of the opening | `200` `EVENT_RECORDED` |
| `DOOR_OPEN_LIMIT_EXCEEDED` (optional `duration_seconds`, `presence_detected`, `during_maintenance`) | Opens a `WARNING` `DOOR_OPEN` alert dated when the door opened, unless one is active or the opening happened during maintenance | `201` `ALERT_OPENED`, `200` `ALERT_ALREADY_ACTIVE` or `SUPPRESSED_BY_MAINTENANCE` |
| `DOOR_CLOSED` (requires `duration_seconds`) | Resolves the active `DOOR_OPEN` alert, recording its total duration | `200` `ALERT_RESOLVED` or `NO_ACTIVE_ALERT` |
| `MAINTENANCE_BUTTON_LIMIT_REACHED` | Notifies the owner of the repeated use of the button | `200` `EVENT_RECORDED` |

`presence_detected` is stored as unavailable when it is `null`, never as nobody present. Every response carries `alert_id` and `maintenance_window_id` (each `null` when it does not apply). A resent `event_uid` answers `200` with the stored outcome; one already used by another device answers `409`. Reading batches no longer open alerts. They only resolve the active one as a fallback for a lost normalization event, and only once every batch of the last `sustained_excursion_minutes` (at least one per minute, all recorded after the excursion began, none taken during maintenance) lies back within range by `hysteresis_margin_celsius` on the breached side.

## Service requests

**Listing** (`GET /api/v1/service-requests`, owner or technician JWT). An owner lists the requests it created, a technician the requests assigned to it. Always paged (`{content, page, size, total_elements, total_pages}`), newest first. Filters, combined with each other: `status`, `type` (`PREVENTIVE_MAINTENANCE`, `REPAIR`) and `priority` (`LOW`, `MEDIUM`, `HIGH`, `URGENT`), comma-separated; `equipment_id`, `site_id`, `source_alert_id`; `created_from` and `created_to`, inclusive instants (`created_from` after `created_to` answers `400`). The filters only narrow the caller's own requests, so a unit, site or alert of another owner yields an empty page. An unknown enum value answers `400 VALIDATION_ERROR` naming the parameter.

**Summary view.** `view=summary` (default `full`) answers lighter items, without history, intervention details or maintenance windows: `id`, `equipment_id`, `site_id`, `technician_id`, `type`, `priority`, `status`, `created_at`, `assigned_at`, `started_at`, `completed_at`, `canceled_at`, `equipment_name`, `site_name`, `technician_name`, `has_intervention`, `has_review` and `source_alert_id`. Any other `view` answers `400`.

**Display names.** Every `ServiceRequestResource` carries the read-only `equipment_name`, `site_name` and `technician_name` (the assigned technician's full name, `null` while unassigned). Each is `null` when the other context no longer knows the value. A listing resolves them with one read per owner on the page and one for the technicians, never one per request.

**Linking a repair to its alert.** `POST /api/v1/service-requests` accepts an optional `source_alert_id`. The alert must be one of the caller's and raised on the same `equipment_id`, in any status, since the repair may come after the alert closed. An alert of another of the caller's units answers `400 VALIDATION_ERROR` (`Field source_alert_id: belongs to another unit`); an unknown alert, or one of another owner, answers `404 ALERT_NOT_FOUND`. Every request carries `source_alert_id` (`null` when it has none), stored in the `service_requests.source_alert_id` column.

## Maintenance windows

A maintenance window is the period a unit is being worked on, as reported by its gateway with `MAINTENANCE_WINDOW_STARTED` / `MAINTENANCE_WINDOW_ENDED` events (see above). A unit has at most one active window, shared by the mobile app and the hardware button.

| | `APP` | `BUTTON` |
|---|---|---|
| Started by | The technician, from the mobile app with its edge grant | Pressing the gateway's button |
| Lifetime | 2 hours | 30 minutes |

Closure reasons are `MANUAL_APP`, `MANUAL_BUTTON`, `INTERVENTION_COMPLETED`, `EXPIRED` and `SAFETY_LIMIT`. Timestamps are the gateway's `occurred_at` (read in the server's zone), so a window covers what happened during it even when the events or readings arrive late from the gateway's offline buffer.

While a window covers an instant:

- a reading batch recorded then is stored with `under_maintenance: true` and changes no alert; it is also left out of the fallback resolution described above;
- a `THERMAL_EXCURSION_DETECTED` dated then opens no alert (`SUPPRESSED_BY_MAINTENANCE`); alerts already active are left as they are. The offline detection applies the same coverage check: a unit silent during a window is neither marked offline nor alerted.

Other effects:

- **Equipment status** — opening a window moves an `ACTIVE` unit to `MAINTENANCE`; closing it restores the previous status.
- **Order attribution** — a start without `service_request_id` is attributed to the service request that was `IN_PROGRESS` on the unit at that instant, and its technician, when there is one; otherwise the window is *unlinked* and the owner is notified at once.
- **Service request link** — a window attributed to a request is recorded on it, in `maintenance_windows` of `GET /api/v1/service-requests/{id}` (oldest first: `window_id`, `origin`, `technician_id`, `started_at`, `ended_at`, `closure_reason`), only when the request was `IN_PROGRESS` at the window's start (or, for a window taken over from the app, at that moment); otherwise the inconsistency is logged and nothing is linked. Duplicate events never link twice, and closing the window completes the link.
- **Expiration** — a window still open `MAINTENANCE_WINDOW_EXPIRY_GRACE_MINUTES` after its expiration is closed by the platform as `EXPIRED`, dated at its expiration. A later start on a unit whose active window is already past its expiration closes that window the same way first.

**Audit** (`GET /api/v1/maintenance-windows?equipment_id=10&from=2026-11-01T00:00:00Z&to=2026-11-30T23:59:59Z`, owner JWT): the windows of one of the caller's units, newest first, each with `id`, `equipment_id`, `origin`, `started_at`, `expires_at`, `ended_at`, `closure_reason`, `technician_id`, `service_request_id`, `unlinked` and `active`. `from` and `to` are optional ISO-8601 instants bounding the start inclusively; `from` after `to` answers `400`. A unit the caller does not own answers `404 EQUIPMENT_NOT_FOUND`.

## Sites, address verification and reports

**Address verification.** An owner verifies an address before a site is saved: `POST /api/v1/assets/sites/validate-address` (owner JWT, body `{"address": "...", "place_id": null}`) asks Google Maps synchronously, with at most 2 seconds to connect and 3 to answer. A single match inside Metropolitan Lima or the Constitutional Province of Callao answers `200` with `formatted_address`, `latitude`, `longitude`, `place_id`, `district`, `area` (`LIMA_METROPOLITANA` or `CALLAO`) and a `validation_token`. Nothing is saved. The token is signed with `ADDRESS_VALIDATION_SECRET`, bound to the owner, and valid for 15 minutes.

| Outcome | Status and code |
|---|---|
| Outside the coverage area | `422 ADDRESS_OUT_OF_COVERAGE` |
| No match, or several (`details` lists up to five candidates, one per line; the body carries them as `candidates`) | `422 ADDRESS_NOT_VERIFIED` |
| Maps service timed out, unreachable, or refused | `503 GEOCODING_UNAVAILABLE`, with `Retry-After: 30` |
| More than 20 validations per owner in a minute | `429 TOO_MANY_REQUESTS`, with `Retry-After: 60`; Google is not queried |
| Caller is a technician | `403` |

The coverage check uses bounding boxes around the two jurisdictions. It is an approximation: an address near the border of the two areas can be accepted or refused by a few hundred meters.

**Registering and moving a site.** `POST /api/v1/assets/sites` takes `name`, `contact_name`, `phone`, `validation_token` and an optional `pin` (`{"latitude": ..., "longitude": ...}`). `PUT /api/v1/assets/sites/{siteId}/address` takes `validation_token` and an optional `pin`. Both save the site as `RESOLVED` at the verified point, or at the pin when one is given; Google Maps is not queried. A pin farther than 150 meters from the verified point answers `400 PIN_OUT_OF_RANGE`. A missing, forged, expired or foreign token answers `400 ADDRESS_VALIDATION_REQUIRED`. `PUT /api/v1/assets/sites/{siteId}` now changes only `name`, `contact_name` and `phone`; the address changes only through the address endpoint.

A site's `location` and `navigation_url` are omitted from the JSON when it has no coordinates. Sites created before verification keep their stored `geocoding_status` (`PENDING`, `FAILED` or `NOT_FOUND`) and carry no location until they are located again or moved to a verified address. Every site carries `geocoding_failure_reason`, `null` unless the status is `FAILED` or `NOT_FOUND`: `ADDRESS_NOT_FOUND`, `PROVIDER_UNAVAILABLE`, `OUT_OF_COVERAGE`, or `UNKNOWN` for a site that failed before reasons were recorded (column `sites.geocoding_failure_reason`).

**Locating a site again.** `POST /api/v1/assets/sites/{siteId}/geocoding/retry` (owner JWT, no body) looks the site's current address up with Google Maps, charged to the same 20-per-minute quota as address validation. It answers `200` with the site once the lookup finished (`RESOLVED`, or `NOT_FOUND` with its reason), or `202` with `geocoding_status: PENDING` when the maps service could not answer right away; the lookup then continues in the background (after 5, 20 and 60 seconds) and ends `RESOLVED`, `NOT_FOUND` or `FAILED` with `PROVIDER_UNAVAILABLE`. A refused request (invalid key, exhausted daily quota) leaves the site `FAILED` and answers `503 GEOCODING_UNAVAILABLE` with `Retry-After: 30`. A site already `RESOLVED` answers `409 INVALID_STATUS_TRANSITION`; a site of another owner `404 SITE_NOT_FOUND`; an exhausted quota `429` with `Retry-After: 60`.

**Report requests.** `POST /api/v1/reports` (owner JWT) takes `name`, `type`, `format` (`PDF`, `XLSX` or `CSV`) and `filters` (`site_id`, `equipment_id`, `technician_id`, `service_request_id`, `from`, `to`). The requester is the authenticated caller; there is no `user_id`. The answer is `202 Accepted` with the report in `PENDING`. Poll `GET /api/v1/reports/{id}`: a `COMPLETED` report carries a `download_url` signed for 15 minutes and `kpis`, a `FAILED` one carries `failure_reason`. A report of another owner answers `404 REPORT_NOT_FOUND`. The download route `GET /api/v1/reports/{id}/download` has been removed.

**Download links.** `GET /api/v1/reports/{id}/download-link` (owner JWT) answers `200` with `Cache-Control: no-store` and `{download_url, expires_at, file_name, content_type, size_bytes}`. `expires_at` is read from the signature itself, so it is the instant the link stops working. The link asks the browser to save the file as `file_name` (the report name in lower case with hyphens, plus the extension, e.g. `excursions-october-2026.pdf`) instead of opening it; the local storage adapter returns a `file:` URI and ignores the name. A report that is not `COMPLETED` answers `409 INVALID_STATUS_TRANSITION`, `details` naming its status.

**KPIs.** A `COMPLETED` report carries `kpis`, the same values as `result_payload` as a JSON array of `{key, label, value, unit}`: `key` is a stable machine key (`excursion_count`, `excursion_hours`, `uptime_pct`, `time_in_range_pct`, ...; a per-unit KPI ends in `.unit_<equipment_id>`), `value` is always a number, and `unit` is empty for a plain count (`%`, `h`, `°C`, `°C·min` or `stars` otherwise). `result_payload` is kept as it was. Reports generated before keys existed get a key derived from their label (`Total excursions` becomes `total_excursions`).

**History.** `GET /api/v1/reports` lists the caller's reports, most recent first. Filters, combined with each other: `search` (case-insensitive fragment of the name, at most 150 characters), `type` and `status` (comma-separated), `requested_from` and `requested_to` (inclusive instants; `requested_from` after `requested_to` answers `400`). Without paging the answer is the plain array; `include=summary` leaves `result_payload` and `kpis` out of each item. When both `page` and `size` are sent the answer is `{content, page, size, total_elements, total_pages}` (`size` capped at `100`), whose items are always summaries. No list item carries a `download_url`.

For a `TEMPERATURE_EXCURSION` report, each unit gets its Mean Kinetic Temperature (Arrhenius form, activation energy 83.144 kJ/mol), the standard deviation of its temperatures, the degree-minutes outside its threshold band, and the share of time in range. Readings taken during maintenance are excluded, so are dismissed alerts and any alert opened inside a maintenance window, and durations lose the part that overlaps a window; the same window exclusion applies to the uptime report. A unit's time between two readings is credited at most 60 minutes. If no unit in scope recorded any telemetry in the period, the report is `FAILED` with `Insufficient telemetry data for the period`.

Files are stored at `reports/{ownerId}/{reportId}.{ext}` in the private bucket. A storage failure is retried three times with backoff before the report is marked `FAILED`.

**Deleting a report.** `DELETE /api/v1/reports/{id}` (owner JWT) deletes a `COMPLETED` or `FAILED` report of the caller and answers `204`; its stored file is removed once the deletion commits, so a link issued before stops working. A report still `PENDING` or `GENERATING` answers `409 INVALID_STATUS_TRANSITION`; a report of another owner, or one already deleted, `404 REPORT_NOT_FOUND`.

**Service documents.** A `SERVICE_INTERVENTION` report documents one completed service request: `filters.service_request_id` is required for it and refused (`400`) for every other type, and `from` / `to` may be left out to cover the request's own period (from the start of the work to its completion); every other type still requires them. The request must be the caller's (`404 SERVICE_REQUEST_NOT_FOUND` otherwise) and `COMPLETED` (`409 INVALID_STATUS_TRANSITION` otherwise). The file holds the request, its status history, the intervention (diagnosis, actions taken, spare parts, photo links) and the review, if any; its KPIs are `intervention_duration_min`, `spare_parts_count`, `photo_count` and, when reviewed, `review_average`, `review_communication`, `review_efficacy` and `review_performance`. A `SERVICE_INTERVENTION` report carries `service_request_id`; other types omit it (column `reports.service_request_id`).

Clients must be updated for the renamed fields: the report request uses `name` and `filters`, and the report response uses `name` and `failure_reason`.

## Real-time telemetry stream

The web application receives the owner's events over one Server-Sent Events connection, without polling: readings and alert status changes of the owner's units, notifications, report status changes, device lifecycle changes and connectivity changes. A browser `EventSource` cannot send an `Authorization` header, so the stream is opened in two steps:

1. `POST /api/v1/telemetry/stream-ticket` (owner JWT) answers `200` with `{"ticket": "st_<64 hex>", "expires_in": 60}` and `Cache-Control: no-store`. The ticket is bound to the authenticated owner, valid for 60 seconds and redeemable once. An owner may hold up to `TELEMETRY_STREAM_MAX_PENDING_TICKETS_PER_OWNER` unredeemed tickets; one more answers `429 TOO_MANY_REQUESTS` with `Retry-After: 60`. A technician gets `403`.
2. `GET /api/v1/telemetry/stream?ticket=st_...` (no JWT) consumes the ticket, whatever the outcome, and opens a `text/event-stream` response for 30 minutes. A missing, malformed, unknown, used or expired ticket answers `401 UNAUTHORIZED` with the standard JSON body; `EventSource` does not retry a `401`, so request a new ticket and reconnect.

```js
const { ticket } = await (await fetch('/api/v1/telemetry/stream-ticket', {
  method: 'POST', headers: { Authorization: `Bearer ${jwt}` } })).json();
const stream = new EventSource(`/api/v1/telemetry/stream?ticket=${ticket}`);
stream.addEventListener('telemetry-update', (e) => render(JSON.parse(e.data)));
```

| Event | Data |
|---|---|
| `stream-opened` | First event: `timeout_seconds`, `heartbeat_seconds`, `replayed`, `replay_complete`, and a `retry` of 5 seconds |
| `telemetry-update` with `"type": "READING_RECORDED"` | `reading_uid`, `equipment_id`, `device_id`, `min/max/avg_temperature`, `humidity`, `sample_count`, `recorded_at`, `received_at`, `under_maintenance` |
| `telemetry-update` with `"type": "ALERT_STATUS_CHANGED"` | `alert_id`, `equipment_id`, `alert_type`, `severity`, `previous_status` (`null` when just raised), `status`, `peak_temperature`, `changed_at` |
| `notification-created` | `notification_id`, `type`, `severity`, `equipment_id`, `source_alert_id`, `created_at`, `unread_count` (after this notification); no message text |
| `unread-count-changed` | `unread_count`, `changed_at`: a notification arrived, or one or several were read or dismissed |
| `report-status-changed` | `report_id`, `previous_status`, `status` (`GENERATING`, `COMPLETED` or `FAILED`), `changed_at` |
| `device-status-changed` | `device_id`, `paired_equipment_id` (`null` once unpaired), `previous_status`, `status`, `changed_at`: a board was paired, rotated (both statuses `PAIRED`), revoked or unpaired, from any session |
| `connectivity-changed` | `equipment_id`, `device_id`, `previous_state`, `state`, `last_received_at`, `under_maintenance`, `changed_at`: offline detection found the unit silent, its next batch brought it back, it was deactivated or reactivated, or a maintenance window opened or closed |
| comment `heartbeat` | Every `TELEMETRY_STREAM_HEARTBEAT_MS`, so proxies keep idle streams open |

An alert update is sent when an alert opens and on every later transition, manual or automatic. Events are pushed only once the change is committed, so a rejected or duplicate batch is never streamed. `last_seen_at` changes of devices are not pushed: `telemetry-update` already announces every batch.

**Replay.** Every event but `stream-opened` carries an SSE `id` (`<instance start in epoch ms>-<sequence>`, increasing per owner). The instance keeps each owner's last 1000 events of the last 5 minutes, whichever is fewer, while the owner has a stream open and for 5 minutes after the last one closed. Reconnect with `GET /api/v1/telemetry/stream?ticket=...&last_event_id=<id of the last event received>` (a query parameter, because every reconnection builds a new `EventSource` and the browser never sends `Last-Event-ID`): the events after it are sent right after `stream-opened`, before live events. `replay_complete: false` means some events are no longer kept (or the id comes from another instance or before a restart) and the client must reload over REST.

**Tenant isolation.** Streams and replay buffers are kept per owner profile, the one the ticket was issued for. The recipient of an event is resolved by the context that owns the change: from the unit (unit, then site, then owner) for readings, alerts, connectivity and devices, from the recipient for notifications, and from the requester's owner profile for reports. The event is written to that owner's streams only; a change whose owner cannot be resolved is streamed to nobody.

**Limits.** An owner keeps up to `TELEMETRY_STREAM_MAX_PER_OWNER` streams open (browser tabs); opening one more closes the oldest. A stream is dropped as soon as a write to it fails, or when it times out; the browser then needs a new ticket. Writes run on `streamTaskExecutor`, never on a request thread, and opening a stream uses no database connection. Tickets and streams live in the instance's memory: with several replicas, route a client's ticket and stream to the same instance (sticky sessions) and fan events out between instances, for example through PostgreSQL `LISTEN/NOTIFY`. Behind nginx, the `X-Accel-Buffering: no` header the stream sends disables response buffering.

## Integration events and technician metrics

**Transactional outbox.** Service request assignments, rejections, cancellations and completions, and review submissions and edits, are stored as integration events in `outbox_events` in the same transaction as the change. A dispatcher delivers them every `OUTBOX_DISPATCH_DELAY_MS`, each in its own transaction (rows are locked `FOR UPDATE SKIP LOCKED`, so several instances never deliver the same event at once), and sets `published_at`. A consumer that fails rolls back with its delivery, which is retried on a later run; after `OUTBOX_MAX_ATTEMPTS` failures the event stays unpublished, with `attempts` and `last_error`, for inspection. Delivery is at least once, so every consumer is idempotent. Maintenance window events are not part of the outbox: Assets moves the unit's status in the window's transaction, and the service request link and the owner's notification run after it commits.

**Technician metrics read model.** Profiles projects the outbox events into `technician_metrics_projections` (one row per technician: `completed_services_count`, `rating_sum`, `rating_count`, `average_rating`):

- a completion counts once per service request;
- a review counts once per review; an edit replaces that review's score, and an event older than the score already counted is ignored;
- `average_rating = rating_sum / rating_count`, and stays `null` until the first review.

The projection only covers events stored from this version on; completions and reviews recorded before it are not back-filled.

**Public technician profile** (`GET /api/v1/profiles/technicians/{technicianId}/public`, owner JWT): `id`, `full_name`, `speciality`, `certification_number`, `completed_services`, `average_rating` and `rating_available` (`false` while `average_rating` is `null`). Email, phone and address are never included. Unknown technician: `404`.

**Public technician directory** (`GET /api/v1/profiles/technicians/public`, owner JWT): the same public profile for every technician, one page at a time (`{content, page, size, total_elements, total_pages}`). Optional `search` (name or speciality), `speciality` (exact), `min_rating` (0 to 5; leaves out technicians not rated yet) and `sort` (`name`, `rating` or `completed_services`; default `name`). `page` defaults to `0`, `size` to `20` and is capped at `100`.

## Run locally with Docker

Create the network:

```bash
docker network create ice-track-net
```

From the project root:

```bash
docker compose -f docker-compose.yml -f docker-compose.dev.yml up
```

> First run builds the JAR inside Docker (`mvn clean package -Dmaven.test.skip=true`), so it takes several minutes.

Run detached:

```bash
docker compose -f docker-compose.yml -f docker-compose.dev.yml up -d
```

Rebuild after code changes:

```bash
docker compose -f docker-compose.yml -f docker-compose.dev.yml up --build
```

## Access

| Service | URL / Address |
|---|---|
| API | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui.html (OpenAPI JSON at `/v3/api-docs`) |
| Postgres | `localhost:5432`, db `icetrack`, user/password `postgres`/`postgres` |

## Useful commands

```bash
# Logs (all services)
docker compose -f docker-compose.yml -f docker-compose.dev.yml logs -f

# Logs (app only)
docker compose -f docker-compose.yml -f docker-compose.dev.yml logs -f app

# Stop (keep data)
docker compose -f docker-compose.yml -f docker-compose.dev.yml down

# Stop and delete DB data (pgdata volume)
docker compose -f docker-compose.yml -f docker-compose.dev.yml down -v
```

## Troubleshooting

| Symptom | Fix |
|---|---|
| App can't reach DB (`Connection to localhost:5432 refused` inside container) | Set `SPRING_DATASOURCE_URL=jdbc:postgresql://db:5432/icetrack` in `.env`. Inside Compose, the DB host is `db`, not `localhost`. |
| Ports already in use | Stop local Postgres/backend on `5432`/`8080`, or edit the `ports` mappings in `docker-compose.dev.yml`. |
| Stale build | Use `up --build` to force a Maven rebuild. |

---