# Flight Reservation System

![Java](https://img.shields.io/badge/Java-11%2B-ED8B00?logo=openjdk&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-3.9%2B-C71A36?logo=apachemaven&logoColor=white)
![SQLite](https://img.shields.io/badge/SQLite-JDBC%203.46-003B57?logo=sqlite&logoColor=white)
![JUnit 5](https://img.shields.io/badge/JUnit-5.11-25A162?logo=junit5&logoColor=white)
![Swing](https://img.shields.io/badge/UI-Java%20Swing-4A6FA5)
![License](https://img.shields.io/badge/License-MIT-blue.svg)

A full-featured **Flight Reservation System** built in Java with a strict **4-layer object-oriented architecture**, embedded **SQLite relational persistence (JDBC)**, **4 classic GoF / Enterprise design patterns**, and an automated **JUnit 5** test suite.

Designed around real airline booking workflows—interactive cabin seat maps with anti-double-booking seat holds, pluggable card payment simulation with decline rollback, automated monthly promotion delivery via the Observer pattern, and role-based dashboards for Customers, Flight Agents, and System Administrators.

---

## Table of Contents

- [Key Features](#key-features)
- [Screenshots](#screenshots)
- [4-Layer Architecture](#4-layer-architecture)
- [Design Patterns](#design-patterns)
- [Database ER Diagram](#database-er-diagram)
- [Quick Start & Run Guide](#quick-start--run-guide)
- [Demo Accounts & Payment Simulation](#demo-accounts--payment-simulation)
- [Automated Test Suite](#automated-test-suite)
- [Project Structure](#project-structure)
- [Author & License](#author--license)

---

## Key Features

| Role | Capabilities |
| :--- | :--- |
| **Customer** | Self-registration with SHA-256 password hashing, multi-criteria flight search (origin/destination code or city, date, airline), interactive color-coded cabin seat map (Business `+40.00 CAD` vs Economy), seat hold & checkout payment, versioned booking confirmations (`FR-YYYY-XXXXX`), seat upgrades with automatic price-difference billing, cancellations with full refunds, booking & payment history, and a promotion news inbox. |
| **Flight Agent** | Search and manage customer profiles, inspect customer reservations and payment records, and assist customers with flight bookings and changes on their behalf. |
| **System Administrator** | Full CRUD for Flights, Routes, and Aircraft (with automatic seat-map generation and aircraft schedule overlap detection), active-reservation deletion guard, Employee account management, and scheduled monthly Promotion publishing. |

---

## Screenshots

| Role-Based Login Screen | Upcoming Flight Search |
| :---: | :---: |
| ![Login Screen](docs/screenshots/01-login.png) | ![Flight Search](docs/screenshots/02-flight-search.png) |

| Interactive Cabin Seat Map (`WS123`) | Admin Flight, Route & Aircraft Management |
| :---: | :---: |
| ![Interactive Seat Map](docs/screenshots/03-seat-map.png) | ![Admin Flight Management](docs/screenshots/04-admin-management.png) |

---

## 4-Layer Architecture

The codebase comprises **58 Java classes** strictly separated across four packages so that UI views never touch SQL and controllers stay decoupled from Swing components:

```mermaid
flowchart TB
    subgraph L1["Presentation Layer (flightreservation.presentation — 16 classes)"]
        APP["FlightReservationApp / LoginForm / Dashboard"]
        VIEWS["FlightSearchForm · FlightDetailsView · PaymentForm<br/>ReservationListView · ConfirmationView · NewsInbox<br/>FlightManagementView · CustomerManagementView · PromotionEditor"]
    end

    subgraph L2["Business Control Layer (flightreservation.business.control — 12 classes)"]
        CTRL1["LoginController · RegistrationController<br/>CustomerController · EmployeeController"]
        CTRL2["FlightController · RouteController · AircraftController"]
        CTRL3["ReservationController · PaymentController · PromotionController"]
        STRAT["PaymentProcessor (Interface)<br/>SimulatedCardProcessor"]
    end

    subgraph L3["Domain Entity Layer (flightreservation.business.entity — 21 classes)"]
        ENT1["User (abstract) → Customer · Agent · Admin"]
        ENT2["Flight · Route · Airport · Aircraft · Seat"]
        ENT3["Reservation · BookingConfirmation · Payment"]
        ENT4["Promotion · PromotionSubscriber (Interface)"]
    end

    subgraph L4["Data Access Layer (flightreservation.data — 9 classes)"]
        DAOS["UserDAO · FlightDAO · RouteDAO · AircraftDAO<br/>ReservationDAO · PaymentDAO · PromotionDAO"]
        DBM["DatabaseManager (Singleton)<br/>DataAccessException"]
    end

    DB[("SQLite Database<br/>(flightreservation.db)<br/>11 Normalized Tables + FK Constraints")]

    L1 -->|"Delegates user actions"| L2
    L2 -->|"Manipulates domain state"| L3
    L2 -->|"Persists & queries via DAOs"| L4
    CTRL3 -.->|"Uses Strategy"| STRAT
    DAOS -->|"Acquires connection"| DBM
    DBM -->|"JDBC + PRAGMA foreign_keys = ON"| DB
```

| Package | Classes | Responsibility |
| :--- | :---: | :--- |
| `flightreservation.presentation` | 16 | Java Swing boundary windows, tables, seat-map rendering, and input forms extending `View`. |
| `flightreservation.business.control` | 12 | Application workflows, validation rules, seat locking/rollback, payment strategy orchestration, and scheduled promotion publishing. |
| `flightreservation.business.entity` | 21 | Core domain models, value enums (`Role`, `SeatClass`, `SeatStatus`, `FlightStatus`, `ReservationStatus`, `PaymentStatus`, `PaymentType`), and state transitions. |
| `flightreservation.data` | 9 | JDBC persistence, transactional writes, schema bootstrap/recovery, and `SQLException` translation into unchecked `DataAccessException`. |

---

## Design Patterns

Four design patterns anchor the architecture and are directly covered by automated JUnit 5 tests:

```mermaid
classDiagram
    class DatabaseManager {
        <<Singleton>>
        -static DatabaseManager instance
        -Connection connection
        -DatabaseManager()
        +static getInstance() DatabaseManager
        +getConnection() Connection
        +initSchema() void
        +static reset() void
    }

    class UserDAO {
        <<DAO>>
        -DatabaseManager db
        +findByUsername(String) User
        +findSubscribers() List~Customer~
        +save(User) void
        +update(User) void
        +delete(User) void
    }

    class PaymentController {
        -PaymentProcessor processor
        -ReservationController reservationController
        +validatePaymentDetails(...) boolean
        +processPayment(...) Payment
        +recordRefund(Reservation) Payment
    }

    class PaymentProcessor {
        <<interface / Strategy>>
        +process(double, String, YearMonth) boolean
    }

    class SimulatedCardProcessor {
        <<Concrete Strategy>>
        -DECLINED_SUFFIX = "0000"
        +process(double, String, YearMonth) boolean
    }

    class Promotion {
        <<Subject / Observer>>
        -List~PromotionSubscriber~ subscribers
        +attach(PromotionSubscriber) void
        +detach(PromotionSubscriber) void
        +notifySubscribers() void
        +isDue(LocalDate) boolean
    }

    class PromotionSubscriber {
        <<interface / Observer>>
        +update(Promotion) void
    }

    class Customer {
        <<Concrete Observer>>
        -boolean subscribed
        -List~Promotion~ inbox
        +update(Promotion) void
    }

    UserDAO --> DatabaseManager : obtains connection
    PaymentController --> PaymentProcessor : delegates payment
    PaymentProcessor <|.. SimulatedCardProcessor : implements
    Promotion o-- PromotionSubscriber : notifies
    PromotionSubscriber <|.. Customer : implements
```

| Pattern | Participants | Engineering Rationale |
| :--- | :--- | :--- |
| **Singleton** | `DatabaseManager` | Owns the single shared SQLite JDBC connection, enforces `PRAGMA foreign_keys = ON`, initializes/seeds schema once, and recovers stale `HELD` seats / `PENDING` bookings on startup. |
| **Observer** | `Promotion` (Subject), `PromotionSubscriber` (Observer), `Customer` (Concrete Observer) | Decouples scheduled monthly promotion publication (`PromotionController`) from customer notification delivery; only subscribed customers receive due promotions in their inbox. |
| **Strategy** | `PaymentProcessor` (Interface), `SimulatedCardProcessor` (Concrete Strategy), `PaymentController` (Context) | Isolates payment gateway logic behind a single-method interface so payment providers can be swapped or mocked cleanly in unit tests without modifying checkout logic. |
| **DAO (Data Access Object)** | `UserDAO`, `FlightDAO`, `RouteDAO`, `AircraftDAO`, `ReservationDAO`, `PaymentDAO`, `PromotionDAO` | Encapsulates all parameterized SQL queries, transactions, and result-set mapping behind clean domain methods, wrapping `SQLException` into `DataAccessException`. |

---

## Database ER Diagram

SQLite foreign keys (`PRAGMA foreign_keys = ON`) and cascading rules enforce referential integrity across all **11 tables**:

```mermaid
erDiagram
    users {
        INTEGER id PK
        TEXT username UK
        TEXT password
        TEXT name
        TEXT email
        TEXT phone
        TEXT role
        INTEGER subscribed
        INTEGER employee_id
    }

    airports {
        TEXT code PK
        TEXT name
        TEXT city
    }

    routes {
        INTEGER id PK
        TEXT origin FK
        TEXT destination FK
        INTEGER distance_km
    }

    aircraft {
        TEXT registration PK
        TEXT model
        INTEGER rows
        INTEGER seats_per_row
    }

    flights {
        TEXT flight_number PK
        TEXT airline
        INTEGER route_id FK
        TEXT aircraft FK
        TEXT departure
        TEXT arrival
        REAL base_price
        TEXT status
    }

    seats {
        INTEGER id PK
        TEXT flight_number FK
        TEXT seat_number
        TEXT seat_class
        REAL surcharge
        TEXT status
    }

    reservations {
        INTEGER id PK
        INTEGER customer_id FK
        TEXT flight_number FK
        TEXT seat_number
        TEXT passenger_name
        REAL total_price
        TEXT status
        TEXT created_at
    }

    confirmations {
        TEXT confirmation_number PK
        INTEGER reservation_id FK
        TEXT issued_at
    }

    payments {
        INTEGER id PK
        INTEGER reservation_id FK
        REAL amount
        TEXT type
        TEXT card_holder
        TEXT card_last_four
        TEXT timestamp
        TEXT status
    }

    promotions {
        INTEGER id PK
        TEXT title
        TEXT text
        REAL discount
        TEXT month
        TEXT release_date
        INTEGER published
    }

    inbox {
        INTEGER customer_id PK,FK
        INTEGER promotion_id PK,FK
    }

    airports ||--o{ routes : "origin / destination"
    routes ||--o{ flights : "scheduled on"
    aircraft ||--o{ flights : "assigned to"
    flights ||--|{ seats : "contains (CASCADE)"
    users ||--o{ reservations : "books (CASCADE)"
    flights ||--o{ reservations : "reserved for (CASCADE)"
    reservations ||--o{ confirmations : "issues (CASCADE)"
    reservations ||--o{ payments : "paid/refunded by (CASCADE)"
    users ||--o{ inbox : "receives (CASCADE)"
    promotions ||--o{ inbox : "delivered via (CASCADE)"
```

---

## Quick Start & Run Guide

### Prerequisites

- **JDK 11+** (verified on Java 11 bytecode target, JDK 17 / 21 / 27)
- **Apache Maven 3.8+** (automatically resolves `org.xerial:sqlite-jdbc` and `junit-jupiter` — no manual JDBC driver setup required)

### Build, Test & Run

```bash
# 1. Clone the repository
git clone https://github.com/l345ez/FlightReservationSystem.git
cd FlightReservationSystem

# 2. Clean & compile all 58 source files
mvn clean compile

# 3. Run the automated JUnit 5 test suite (24 tests)
mvn test

# 4. Launch the desktop application directly via Maven
mvn exec:java
```

### Package Executable Uber-JAR (for GitHub Releases)

```bash
mvn clean package
java -jar target/FlightReservationSystem-1.0.0.jar
```

On first launch, `flightreservation.db` is created automatically in the working directory and seeded with airports, routes, aircraft, flights, seats, users, and promotions.

### Optional JVM Runtime Flags

| JVM Property | Description | Example |
| :--- | :--- | :--- |
| `-Dfrs.db=<path>` | Use a custom SQLite database file path instead of `./flightreservation.db`. | `java -Dfrs.db=demo.db -jar target/FlightReservationSystem-1.0.0.jar` |
| `-Dfrs.today=yyyy-MM-dd` | Override the system date (`Clock.fixed`) to test scheduled monthly promotion release. | `java -Dfrs.today=2026-12-01 -jar target/FlightReservationSystem-1.0.0.jar` |

You can also pass these flags directly to `mvn exec:java`:

```bash
mvn exec:java -Dfrs.today=2026-12-01
```

---

## Demo Accounts & Payment Simulation

### Seeded Demo Accounts

| Role | Username | Password | Notes |
| :--- | :--- | :--- | :--- |
| **Customer** | `sarah.k` | `sarah123` | Subscribed to monthly promotion news; has a completed past trip in history. |
| **Customer** | `mark.b` | `mark123` | Not subscribed to promotion news (useful for verifying Observer filtering). |
| **Flight Agent** | `tom.w` | `tom123` | Can manage customer profiles and assist with bookings. |
| **System Administrator** | `lisa.a` | `admin123` | Full access to Flights, Routes, Aircraft, Employees, and Promotions. |

New customer accounts can also be created from the **Register as new customer** screen.

### Payment Simulation Rules (`SimulatedCardProcessor`)

- **Approved**: Any 16-digit card number (spaces or hyphens allowed) with a non-blank cardholder name and a future `MM/YY` expiry date. Only the last 4 digits are stored in SQLite.
- **Simulated Decline**: Any 16-digit card number ending in **`0000`** (e.g. `4111 1111 1111 0000`) is declined. The reservation remains `PENDING` so the user can retry; clicking **Cancel payment** rolls back the reservation to `CANCELLED` and releases the `HELD` seat back to `AVAILABLE`.

---

## Automated Test Suite

All tests run against isolated temporary SQLite databases (`@TempDir` + `DatabaseManager.reset()`) so every run is deterministic and leaves zero database files behind.

| Test Class | Tests | Core Scenarios Covered |
| :--- | :---: | :--- |
| `ReservationControllerTest` | 6 | Anti-double-booking seat hold enforcement (`HELD`/`BOOKED` guard), departed-flight rejection, Business vs Economy surcharge pricing, confirm/cancel state persistence, seat upgrade & confirmation versioning (`-2`), crash recovery of stale `HELD`/`PENDING` rows. |
| `PaymentControllerTest` | 5 | `0000`-suffix simulated decline & rollback releasing held seat, valid card approval & `FR-YYYY-XXXXX` confirmation issuance, input validation (blank holder, non-16-digit, expired card), custom `PaymentProcessor` Strategy injection, full refund calculation & persistence. |
| `PromotionObserverTest` | 4 | Pure Observer unit test (`attach`, duplicate guard, `detach`, `notifySubscribers`), fixed-`Clock` scheduled delivery to subscribed customers only, idempotent repeated runs, promotion field validation. |
| `CoreDaoCrudTest` | 6 | `DatabaseManager` Singleton identity, full CRUD across `UserDAO`, `AircraftDAO`, `RouteDAO`, `FlightDAO`, and `PromotionDAO`, SQLite `UNIQUE` / `PRIMARY KEY` / `FOREIGN KEY` constraint violations caught as `DataAccessException`. |
| `AuthAndFlightControllerTest` | 3 | SHA-256 credential authentication & role resolution, customer registration & username uniqueness, aircraft schedule overlap detection. |
| **Total** | **24** | **All passing (`mvn test` — 0 failures, 0 errors)** |

---

## Project Structure

```text
FlightReservationSystem/
├── .github/
│   └── workflows/
│       └── ci.yml                       # GitHub Actions CI (mvn clean compile & mvn test)
├── docs/
│   └── screenshots/                     # Application UI screenshots
│       ├── 01-login.png
│       ├── 02-flight-search.png
│       ├── 03-seat-map.png
│       └── 04-admin-management.png
├── src/
│   ├── main/java/flightreservation/
│   │   ├── business/
│   │   │   ├── control/                 # 12 controllers + PaymentProcessor Strategy
│   │   │   └── entity/                  # 21 domain entities, enums & Observer types
│   │   ├── data/                        # 9 classes: DatabaseManager Singleton, DAOs, DataAccessException
│   │   └── presentation/                # 16 Java Swing views & application entry point
│   └── test/java/flightreservation/     # JUnit 5 test suite (5 test classes + isolated DB harness)
├── .gitignore                           # Excludes target/, *.jar, *.zip, *.db, IDE files
├── LICENSE                              # MIT License
├── pom.xml                              # Maven build, SQLite JDBC, JUnit 5, Shade & Exec plugins
└── README.md
```

---

## Author & License

Developed and maintained by **Leo Zheng**.
Released under the [MIT License](LICENSE).
