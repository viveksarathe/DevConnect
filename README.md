# DevConnect API (Lab 01)

**Group:** Group B  
**Stack:** Java 17+, Spring Boot 4.1.2, Spring Web MVC, Spring Data JPA, PostgreSQL (with H2 for automated tests)

## Setup & Database Configuration

1. Create a local PostgreSQL database (for example, `devconnect`).
2. Configure connection credentials using environment variables (never commit passwords):
   ```sh
   export DB_URL="jdbc:postgresql://localhost:5432/devconnect"
   export DB_USERNAME="your_pg_user"
   export DB_PASSWORD="your_pg_password"
   ```
3. Run the application:
   ```sh
   ./mvnw spring-boot:run
   ```
   The server starts on `http://localhost:8080`.
4. Run automated tests (uses an in-memory H2 database in PostgreSQL compatibility mode):
   ```sh
   ./mvnw test
   ```

## API Endpoints

### Health & Status
| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/health` | Plain-text health check |
| `GET` | `/api/vi/status` | Service status JSON |

### Developer Module (`/api/v1/developers`)
| Method | Path | Description | Status Codes |
| --- | --- | --- | --- |
| `POST` | `/api/v1/developers` | Create a developer | `201`, `409` |
| `GET` | `/api/v1/developers` | List all developers | `200` |
| `GET` | `/api/v1/developers/{id}` | Get developer by ID | `200`, `404` |
| `PUT` | `/api/v1/developers/{id}` | Full update of developer | `200`, `404`, `409` |
| `PATCH` | `/api/v1/developers/{id}` | Partial update of developer | `200`, `404`, `409` |
| `GET` | `/api/v1/developers/search?skill={skill}` | Case-insensitive skill search | `200` |

### Project Module (`/api/v1/projects`)
| Method | Path | Description | Status Codes |
| --- | --- | --- | --- |
| `POST` | `/api/v1/projects` | Create a project | `201`, `404`, `409` |
| `GET` | `/api/v1/projects` | List all projects | `200` |
| `GET` | `/api/v1/projects/{id}` | Get project by ID | `200`, `404` |
| `PUT` | `/api/v1/projects/{id}` | Full update of project | `200`, `404`, `409` |
| `PATCH` | `/api/v1/projects/{id}` | Partial update of project | `200`, `404`, `409` |
| `GET` | `/api/v1/projects/search?skill={skill}` | Case-insensitive skill search | `200` |
| `GET` | `/api/v1/projects/developer/{developerId}` | Projects owned by or including developer | `200`, `404` |

## DTO Contracts & Update Semantics

- **Server-controlled fields:** `id`, `createdAt`, and `updatedAt` are never accepted in request DTOs and are managed by JPA/Hibernate.
- **No entity exposure:** Controllers accept and return DTOs only (`DeveloperResponseDTO`, `ProjectResponseDTO`, `ProjectMemberSummaryDTO`).
- **PUT (Full update):** Replaces all mutable fields, including optional fields and skill/member lists.
- **PATCH (Partial update):** Omitted fields and explicit `null` values leave the existing persisted values unchanged. Only non-null fields in the payload are applied.

## Verification Checklist

All endpoints above are covered by `DevConnectApiIntegrationTests` and can also be imported via `DevConnect.postman_collection.json`:
- Create, retrieve by ID, and list all for both `Developer` and `Project`.
- Full update (`PUT`) and partial update (`PATCH`) verifying untouched fields remain unchanged.
- Skill-based search for matching (case-insensitive) and nonmatching skills.
- Projects by developer ID (both owned and member projects) and `404` for unknown developer/project/developer IDs.
- Conflict checks (`409`) for duplicate developer email/phone/URLs and duplicate project member IDs.
