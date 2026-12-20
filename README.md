# Clinic Management System

A medical clinic management web application built with **Java 17**, **Spring Boot 3.5**, **Spring Data JPA / Hibernate**, **Vaadin Flow 24**, and **H2**.

Originally created as an individual university project for the *Design & Analysis of Information Systems (MAS)* course at PJATK, the project focuses on translating a rich UML domain model into clean, maintainable JPA/Hibernate entities, transactional business logic, and an interactive server-side UI.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Java 17 |
| **Backend Framework** | Spring Boot 3.5.14, Spring Data JPA, Hibernate 6, Jakarta Bean Validation |
| **Frontend UI** | Vaadin Flow 24.10.4 |
| **Database** | H2 (file-based for local runs, in-memory for tests) |
| **Build & Tooling** | Maven, Lombok |
| **Testing** | JUnit 5, Spring Boot Test (`@SpringBootTest`, `@Transactional`) |

---

## Implemented Features

- **Role-based Demo Login (`/`)** — staff login backed by `DemoAuthService` and Vaadin session state, pre-seeded with sample accounts via `DataInitializer`.
- **Receptionist Dashboard (`/dashboard`)** — central navigation hub for receptionist workflows.
- **Appointment Scheduling (`/appointments`)** — step-by-step booking backed by `AppointmentService`:
  - validates that appointment date and time are not in the past,
  - resolves the doctor's active `WorkSchedule` and matching `WorkDay`,
  - generates 30-minute available slots and excludes already occupied times,
  - prevents double-booking against active (non-canceled) appointments.
- **Appointment List & Cancellation (`/appointments/list`)** — filterable grid (by doctor, status, and date) with one-click cancellation (`SCHEDULED` → `CANCELED`) that immediately frees the time slot for re-booking.
- **Patient Registration (`/patients/register`)** — transactional registration form (`PatientService.registerPatient` + `RegisterPatientRequest`) creating a `User`, embedded `Address`, `Patient`, active `PublicInsurance` or `PrivateInsurance`, and `PatientRegistration` association record.
- **Patient Directory (`/patients`)** — read-only overview of patients displaying contact details, active insurance type (`Public` / `Private`), registration status and date, and total appointment count (fetched via `PatientService` / `PatientSummary` DTO to avoid lazy-loading issues).

---

## Key OOP & JPA/Hibernate Design Decisions

The domain model (`src/main/java/pl/pjatk/mas/clinic/model/`) implements several classic object-oriented and ORM patterns rather than anemic CRUD entities:

1. **Overlapping Roles via Composition (`User` ↔ `Patient` / `Staff`)**
   - A single person in the clinic can be both a `Patient` and a `Staff` member at the same time.
   - Instead of class inheritance, `User` composes optional `Patient` and `Staff` role entities linked through a shared primary key (`@MapsId`), unified by the `UserType` interface and `UserRole` enum, with guards against duplicate roles.
2. **Joined-Table Inheritance (`Staff` Hierarchy)**
   - `Staff` uses `@Inheritance(strategy = InheritanceType.JOINED)` for `Receptionist`, `Doctor`, `Supervisor`, and `DoctorSupervisor`, keeping shared employment attributes in the base table and role-specific columns normalized in subclass tables.
3. **Multiple Inheritance in Java (`DoctorSupervisor`)**
   - A doctor who also supervises a department extends `Doctor` and implements the `SupervisorRole` interface, inheriting both clinical behavior and management responsibilities.
4. **Dynamic Inheritance & `{XOR}` Constraint (`Insurance`)**
   - Patients can switch between public and private insurance over time (`changeToPublicInsurance()`, `changeToPrivateInsurance()`).
   - Modeled via composition (`Insurance` holding either `PrivateInsurance` or `PublicInsurance` with `CascadeType.ALL, orphanRemoval = true`) and enforced by Jakarta Validation `@AssertTrue` (`privateInsurance != null ^ publicInsurance != null`) as well as domain-level checks.
5. **Compositions & Dependent Value Objects**
   - `Address` is mapped as `@Embeddable` / `@Embedded` inside `User`.
   - `WorkSchedule` owns `WorkDay` entries (`CascadeType.ALL, orphanRemoval = true`) and validates both schedule validity dates (`validFrom` ≤ `validTo`) and working-hour boundaries (`startTime` < `endTime`).
6. **Association Class (`PatientRegistration`)**
   - Captures registration date and calculated fee between `Patient` and `Receptionist`, allowing registration cancellation without deleting the patient record.
7. **Recursive Many-to-Many Association (`Medication` Substitutes)**
   - `Medication` maintains bidirectional `substitutes` / `substitutedFor` sets in a self-referencing join table (`medication_substitutes`) and prevents a medication from being added as its own substitute.
8. **Qualified Association (`Prescription` ↔ `Medication`)**
   - Medications on a `Prescription` are indexed by their unique name (`Map<String, Medication>`), keeping `Medication` as a reusable dictionary entity.
9. **Polymorphic Salary Calculation (`calculateSalary()`)**
   - `Staff` calculates base salary with seniority bonus (`+5%` per year of service); `Doctor` adds a fixed bonus per specialization; `Receptionist` adds commissions based on private/public patient registrations; `Supervisor` and `DoctorSupervisor` apply their management bonus percentage on top.

---

## UML Diagrams

### Design Class Diagram
![Design Class Diagram](docs/images/class-diagram.png)

### Appointment Creation State Machine
![Appointment State Diagram](docs/images/appointment-state-diagram.png)

> Full Polish project documentation (requirements, use case diagram, analytical & design class diagrams, activity diagram, state machine, and design rationale) is available in [docs/dokumentacja_system_przychodni.pdf](docs/dokumentacja_system_przychodni.pdf).

---

## GUI Preview

### Receptionist Dashboard
![Receptionist Dashboard](docs/images/gui-dashboard.png)

### Appointment Scheduling & Doctor's Schedule
![Create Appointment View](docs/images/gui-create-appointment.png)

---

## Project Structure

```text
├── .github/workflows/
│   └── ci.yml                               # GitHub Actions CI (JDK 17 + mvn test)
├── docs/
│   ├── dokumentacja_system_przychodni.pdf   # Full UML & design documentation (PL)
│   └── images/                              # Exported UML diagrams and GUI screenshots
├── src/main/java/pl/pjatk/mas/clinic/
│   ├── config/          # DataInitializer (demo data seeding)
│   ├── model/           # 26 JPA entities, embeddables, enums & domain interfaces
│   ├── repository/      # Spring Data JPA repositories
│   ├── service/         # AppointmentService, PatientService, PatientSummary, RegisterPatientRequest, DemoAuthService
│   └── view/            # Vaadin Flow views (Home, Dashboard, Appointment, AppointmentList, PatientList, PatientRegistration)
└── src/test/
    ├── java/pl/pjatk/mas/clinic/
    │   ├── model/       # Unit tests for domain invariants and polymorphism
    │   └── service/     # Spring Boot integration tests on in-memory H2
    └── resources/
        └── application.properties           # Isolated H2 in-memory test configuration
```

---

## Getting Started

### Prerequisites
- **Java 17** or newer
- **Maven 3.9+**

### Run Locally

```bash
mvn spring-boot:run
```

Once started, the application is available at:
- **Web App:** `http://localhost:8080`
- **H2 Console:** `http://localhost:8080/h2-console`
  - **JDBC URL:** `jdbc:h2:file:./data/clinic-db`
  - **Username:** `sa`
  - **Password:** *(empty)*

> **Note:** On startup, `DataInitializer` seeds sample patients, doctors, schedules, departments, medications, prescriptions, and appointments. Because `spring.jpa.hibernate.ddl-auto=create-drop` is configured for local demos, the schema is recreated cleanly on each run.

### Demo Credentials

Select a role and staff member on the login screen and use password **`demo`**:
- **Receptionist (full implemented workflow):** `Ewa Recepcjonistka`
- **Doctors:** `Jan Kowalski`, `Maria Wisniewska`, `Katarzyna Ordynator` (`DoctorSupervisor`)
- **Supervisor:** `Tomasz Kierownik`

---

## Testing

Run the full test suite (uses an isolated H2 in-memory database and never touches `./data/clinic-db`):

```bash
mvn test
```

The test suite contains **97 JUnit 5 tests** across 7 test classes (also executed automatically via GitHub Actions on every push and pull request to `main`):

| Test Class | Type | Covered Behavior |
| :--- | :--- | :--- |
| `InsuranceTest` | Unit | `{XOR}` invariant, switching private/public insurance, fee calculation, age-based defaults (`createDefaultFor`) |
| `MedicationTest` | Unit | Bidirectional recursive substitutes (`addSubstitute` / `removeSubstitute`), self-substitution guard |
| `UserTest` | Unit | Overlapping `Patient` + `Staff` roles, duplicate-role rejection, phone number validation |
| `StaffSalaryTest` | Unit | Polymorphic `calculateSalary()` across `Staff`, `Doctor`, `Receptionist`, `Supervisor`, `DoctorSupervisor` |
| `WorkScheduleTest` | Unit | Schedule validity dates (`invalidateSchedule`) and `WorkDay` time-range invariants |
| `AppointmentServiceIntegrationTest` | Integration | Slot generation (`findAvailableHours`), schedule/day/collision/past-date validation, `scheduleAppointment`, `cancelAppointment` & slot release |
| `PatientServiceIntegrationTest` | Integration | `PatientSummary` aggregation and transactional `registerPatient` (public/private insurance + validation) |

---

## Scope & Future Improvements

This repository focuses on the core domain model and the full receptionist workflow (patient registration, patient directory, appointment scheduling, browsing, and cancellation). Natural next steps include:
- Replacing the demo session login (`DemoAuthService`) with **Spring Security** and hashed passwords (`BCrypt`).
- Building UI views for the **Doctor** (diagnoses, prescriptions, medical records) and **Supervisor** (staff and department management) roles, whose domain logic is already implemented in `model/`.
