# Notification Service

A Java 17 and Spring Boot service for storing and delivering notifications through email and SMS channels.

The project started as a collaborative implementation with [Akshita Rastogi](https://github.com/akshita2703). This version builds on that work and keeps the original Spring Boot structure.

## Features

- REST endpoints to create, retrieve, filter, and retry notifications.
- PostgreSQL persistence for notifications and a transactional outbox.
- Kafka workers for asynchronous delivery, with retries and a dead-letter topic.
- Redis caching for notification lists by user.
- SMTP email delivery using environment-based credentials.
- SMS delivery is simulated. A real SMS provider has not been connected.
- Input validation and consistent API error responses.
- Docker Compose setup for the application and local dependencies.

## Run with Docker Compose

Docker Compose starts PostgreSQL, Kafka, Redis, and the application:

```sh
docker compose up --build
```

The API is available at `http://localhost:8080`. Health checks are available at `/health` and `/actuator/health`.

To send real email, copy `.env.example` to `.env` and set `MAIL_USERNAME` and `MAIL_PASSWORD` to SMTP credentials. Do not commit `.env`. If credentials are missing or invalid, email attempts are recorded as failed after Kafka retries.

The bundled database credentials are for local development only. Change them before using this setup outside a local machine.

## API

| Method | Endpoint | Description |
| --- | --- | --- |
| `POST` | `/api/notifications` | Create and queue a notification |
| `POST` | `/api/notifications/send` | Alias for creating a notification |
| `GET` | `/api/notifications` | List notifications |
| `GET` | `/api/notifications/{id}` | Get one notification |
| `GET` | `/api/notifications/user/{userId}` | List notifications for a user |
| `GET` | `/api/notifications/status/{status}` | Filter by status |
| `POST` | `/api/notifications/{id}/retry` | Retry a failed notification |

Example email request:

```sh
curl -X POST http://localhost:8080/api/notifications \
  -H 'Content-Type: application/json' \
  -d '{
    "userId": "user-123",
    "channel": "EMAIL",
    "email": "recipient@example.com",
    "message": "Your order has shipped."
  }'
```

The create endpoint returns `202 Accepted` with the notification record. The initial status is `PENDING`; a Kafka consumer later updates it to `SENT`, `SIMULATED`, or `FAILED`.

For SMS, provide `"channel": "SMS"` and a phone number in international format. The current implementation records the notification as `SIMULATED`; it does not send an SMS.

## Statuses

- `PENDING`: saved and waiting for delivery.
- `PROCESSING`: a worker is attempting delivery.
- `SENT`: SMTP accepted the email.
- `SIMULATED`: the SMS path ran without a real provider.
- `FAILED`: delivery or queue publication exhausted its retry policy.

Outbox publication retries with increasing delays and marks an event failed after five attempts. Kafka consumers retry a failed delivery three times after the initial attempt, then publish it to `notification.dlq`. Failed notification records can be retried through the API.

## Development notes

Run the dependencies with `docker compose up -d postgres kafka redis`, set the environment variables described in `application.properties`, and start the service with `mvn spring-boot:run`.

The outbox poller is intended for a single application instance. It does not yet claim rows safely across multiple instances. Kafka delivery is at-least-once: a process failure after a provider accepts an email but before the database records success can cause a duplicate delivery. The API currently has no authentication, and list endpoints are not paginated; this is a learning/demo project rather than a production-ready service.
