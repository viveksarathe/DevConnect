# DevConnect

A small Java 17 and Spring Boot project for learning how to expose HTTP endpoints and check that a service is running.

## Run locally

With JDK 17 installed, start the app using the included Maven wrapper from the repository root.

```sh
./mvnw spring-boot:run
```

On Windows, use `mvnw.cmd spring-boot:run`. The server runs on port 8080.

| Endpoint | Response |
| --- | --- |
| `GET /health` | Plain-text health message |
| `GET /api/vi/status` | JSON with `status` and `Service` fields |

```sh
curl http://localhost:8080/health
curl http://localhost:8080/api/vi/status
```

Run `./mvnw test` to execute the existing Spring application context test.
