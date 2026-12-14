# MediBook – Hospital Appointment Booking REST API

A backend system that lets patients book, cancel and track appointments with doctors.
It prevents double-booking, respects each doctor's working hours and shows free time slots.

**Tech stack:** Java 17+ · Spring Boot 3 · HTML/CSS/JavaScript front end · Spring Data JPA (Hibernate) · H2 / MySQL · Bean Validation · JUnit 5 · Mockito · MockMvc · Swagger (OpenAPI)

---

## Features

- Register doctors (with specialization and working hours) and patients
- Book 30-minute appointment slots, with these business rules:
  - no booking in the past
  - slots must start at :00 or :30
  - the slot must fall inside the doctor's working hours
  - a doctor can't be double-booked
  - a patient can't have two appointments at the same time
- View a doctor's **available slots** for any date
- Cancel or complete appointments, with a status lifecycle (`BOOKED → COMPLETED / CANCELLED`)
- Input validation with clear field-level error messages
- Centralized exception handling: every error returns the same JSON format with the correct HTTP status (400 / 404 / 409)
- Interactive API docs with Swagger UI
- Unit tests (Mockito) and integration tests (MockMvc + H2)

## Architecture

```
Controller  →  Service  →  Repository  →  Database
 (REST/JSON)   (business rules)  (Spring Data JPA)   (H2 or MySQL)
     ↑               ↑
    DTOs      GlobalExceptionHandler
```

| Package | Responsibility |
|---|---|
| `controller` | REST endpoints; validates input with `@Valid` |
| `service` | All booking rules and transactions (`@Transactional`) |
| `repository` | Spring Data JPA interfaces with derived queries |
| `entity` | JPA entities: `Doctor`, `Patient`, `Appointment` |
| `dto` | Request/response records, so entities are never exposed directly |
| `exception` | Custom exceptions and the `@RestControllerAdvice` handler |
| `config` | `Clock` bean (for testable time) and sample-data loader |

## How to run

**In IntelliJ IDEA:** open the `medibook` folder, wait for Maven to download dependencies, then run `MediBookApplication`.

**From the command line** (with Maven installed):
```bash
mvn spring-boot:run        # start the app on http://localhost:8080
mvn test                   # run all tests
```

Then open:
- **Website: http://localhost:8080** (booking flow, appointments, doctors, patients)
- Swagger UI: http://localhost:8080/swagger-ui.html
- H2 console: http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:medibook`, user `sa`, no password)

The app starts with 3 sample doctors and 2 sample patients.

### Using MySQL instead of H2
```sql
CREATE DATABASE medibook;
```
Edit the username and password in `src/main/resources/application-mysql.properties`, then run:
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

## API endpoints

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/doctors` | Add a doctor |
| GET | `/api/doctors?specialization=Cardiology` | List doctors (optional filter) |
| GET | `/api/doctors/{id}` | Get a doctor |
| GET | `/api/doctors/{id}/available-slots?date=2026-12-20` | Free slots for that date |
| POST | `/api/patients` | Register a patient |
| GET | `/api/patients` · `/api/patients/{id}` | List or get patients |
| POST | `/api/appointments` | Book an appointment |
| GET | `/api/appointments/{id}` | Get an appointment |
| GET | `/api/appointments?patientId=1` or `?doctorId=1` | Appointment history |
| PATCH | `/api/appointments/{id}/cancel` | Cancel |
| PATCH | `/api/appointments/{id}/complete` | Mark completed |

### Example: book an appointment
```http
POST /api/appointments
Content-Type: application/json

{ "doctorId": 1, "patientId": 1, "startTime": "2026-12-20T10:00", "reason": "Chest pain" }
```
Response `201 Created`:
```json
{ "id": 1, "doctorId": 1, "doctorName": "Anita Raman", "patientId": 1, "patientName": "Arun Kumar",
  "startTime": "2026-12-20T10:00:00", "endTime": "2026-12-20T10:30:00", "status": "BOOKED", "reason": "Chest pain" }
```
Booking the same slot again returns `409 Conflict`:
```json
{ "timestamp": "...", "status": 409, "error": "Conflict",
  "message": "This slot is already booked for Dr. Anita Raman", "details": [] }
```

## Tests

- `AppointmentServiceTest`: 9 unit tests covering every booking rule. Dependencies are mocked with Mockito, and time is frozen with a fixed `Clock`.
- `AppointmentApiIntegrationTest`: full HTTP flow (create → book → conflict → slots → cancel), validation errors (400) and not-found (404).

## Possible future improvements
- JWT authentication with roles (ADMIN, DOCTOR, PATIENT)
- Email or SMS reminders before appointments
- Pagination for appointment history
- Docker Compose setup with MySQL
