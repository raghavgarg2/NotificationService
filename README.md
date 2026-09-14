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

