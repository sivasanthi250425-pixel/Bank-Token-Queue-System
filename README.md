# Bank Token Queue System

A complete Java Swing + JDBC desktop mini project for RIT Chennai, CSE.

| Detail | Value |
|---|---|
| Project | Bank Token Queue System |
| Student | SIVASANTHI R |
| Register Number | 2117250020425 |
| College | RIT Chennai |
| Department | CSE |
| Technology | Java 25, Swing, JDBC, MySQL 8.0 |
| Data Structure | Custom linked Queue |
| Build Tool | None (plain Eclipse Java project) |

## Overview

The application manages a bank's token queue from customer registration to completed service. It uses a
**real custom linked queue** (`LinkedQueue<T>` with private `Node<T>`, `front`, `rear` and `size`) to hold waiting
tokens in memory. MySQL is the permanent store; the queue is rebuilt from MySQL on startup in FIFO order using
`issued_at` and `token_id`.

## Features

1. Dashboard with total customers, waiting/serving/completed tokens, available counters and three counter status cards.
2. Customer registration with name/phone validation and a registered-customers table.
3. Token generation with unique token number, customer selection and service type selection.
4. Queue management table showing FIFO position, token, customer, service and issued time, plus a **Call Next Token** button.
5. Service counter management with **Call Next Token** and **Complete Service**.
6. Wait time estimation using customers ahead, FREE counters and a configurable average service duration (default 5 minutes).
7. Completed token history with customer, counter, service type and completion time.
8. Database transactions for multi-step updates (calling a token and completing service).
9. Background `SwingWorker` tasks so long database work does not freeze the GUI.
10. Local `db.properties` configuration; no MySQL password in Java source.

## Assigned modules

| Module | Main classes |
|---|---|
| Customer | `model.Person`, `model.Customer`, `dao.CustomerDAO`, `service.CustomerService`, `ui.CustomerPanel` |
| Service Counter | `model.ServiceCounter`, `dao.CounterDAO`, `service.CounterService`, `ui.CounterPanel` |
| Token | `model.Token`, `datastructure.LinkedQueue`, `dao.TokenDAO`, `service.TokenService`, `ui.TokenGenerationPanel`, `ui.QueuePanel` |
| Wait Time | `model.WaitTimeEstimate`, `service.WaitTimeService`, `ui.WaitTimePanel` |

## Technologies

- JDK 25 LTS
- Java Swing
- JDBC
- MySQL Server 8.0
- MySQL Connector/J 26.10.0 (copied to `lib/`)
- Eclipse IDE (plain Java project, no Maven/Gradle)

## Project structure

```text
BankTokenQueueSystem/
├── .classpath                  # Eclipse classpath, relative lib/ dependency
├── .project                    # Eclipse project description
├── .gitignore                  # ignores db.properties, bin/, *.class
├── db.properties.example       # placeholder database settings
├── schema.sql                  # safe script for future fresh setup only
├── lib/
│   └── mysql-connector-j-26.10.0.jar
├── screenshots/
│   └── README.md               # real screenshot capture checklist
├── docs/
│   └── Project_Report.md
└── src/
    ├── DBConnectionTest.java   # preserved, now reads db.properties
    ├── model/                  # Person, Customer, Token, ServiceCounter, enums, DTOs
    ├── datastructure/          # QueueADT, LinkedQueue
    ├── database/               # DatabaseConnection
    ├── dao/                    # CustomerDAO, TokenDAO, CounterDAO
    ├── service/                # CustomerService, TokenService, CounterService, WaitTimeService, DashboardService
    ├── ui/                     # BankTokenQueueApp and seven screens
    ├── util/                   # ConfigLoader, ValidationUtils, DateTimeUtils
    └── tests/                  # QueueTest, DatabaseStatus, IntegrationTest, TestRunner
```

## Database configuration

The existing database `bank_token_system` is used as-is. No schema changes were required.

1. Copy `db.properties.example` to `db.properties`.
2. Set `db.username` and `db.password` to your local MySQL credentials.
3. Optionally change `average.service.minutes` (default `5`).
4. Never commit `db.properties`; it is listed in `.gitignore`.

`schema.sql` is only for a future fresh installation. It uses `CREATE TABLE IF NOT EXISTS`, checks before creating
the index, and inserts the three counters only if they are missing. It contains no `DROP` statements.

## Import and run in Eclipse

1. Open Eclipse.
2. Choose **File > Import > General > Existing Projects into Workspace**.
3. Select this `BankTokenQueueSystem` folder and click **Finish**.
4. Confirm the JRE System Library is JDK 25 and `lib/mysql-connector-j-26.10.0.jar` is on the build path.
5. Create `db.properties` from `db.properties.example` and enter your MySQL username/password.
6. Run `DBConnectionTest.java` as **Java Application**. Expected output: `MySQL Connected Successfully!`
7. Run `ui.BankTokenQueueApp.java` as **Java Application**.

The application starts with a sidebar containing Dashboard, Customer Registration, Token Generation, Queue
Management, Service Counters, Wait Time and Completed History.

## Command line (optional)

From the project folder in PowerShell:

```powershell
$sources = Get-ChildItem -LiteralPath "src" -Recurse -Filter "*.java" | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -cp "lib\mysql-connector-j-26.10.0.jar" -d "bin" $sources
java -cp "bin;lib\mysql-connector-j-26.10.0.jar" ui.BankTokenQueueApp
java -cp "bin;lib\mysql-connector-j-26.10.0.jar" tests.TestRunner
```

## Queue design

`QueueADT<T>` is the abstraction. `LinkedQueue<T>` implements it with linked nodes.

| Operation | Complexity |
|---|---|
| `enqueue()` | O(1) |
| `dequeue()` | O(1) |
| `peek()` | O(1) |
| `isEmpty()` | O(1) |
| `size()` | O(1) |
| `toList()` | O(n) |

FIFO is preserved because `enqueue` inserts at `rear` and `dequeue` removes from `front`. When a token is called,
the database transaction commits first and only then is `dequeue()` called. If the queue does not match the
database afterwards, the queue is restored from MySQL.

## Testing

Tests are plain Java `main` methods, so no JUnit setup is needed.

Actually executed on this project:

```text
--- Queue and Wait Time Tests ---
Queue tests passed: 25, failed: 0

--- Database Integration Test ---
Integration tests passed: 18, failed: 0, skipped: 0

ALL AVAILABLE TESTS PASSED
```

The integration test registers a temporary customer, verifies the customer list, generates tokens, restores the
queue, checks wait time, calls a token, blocks assignment to a BUSY counter, completes service, verifies completed
history, and then deletes only its own test rows.
It skips the destructive call/complete checks when waiting tokens already exist, so existing customer data is
never changed.

Visual GUI verification is **NOT TESTED** in this environment. Startup code executed and the window title was
printed, but Windows process enumeration could not independently confirm the rendered Swing window. Verify it in
Eclipse on Windows using the steps below.

To run individual checks:

```powershell
java -cp "bin;lib\mysql-connector-j-26.10.0.jar" tests.DatabaseStatus
java -cp "bin;lib\mysql-connector-j-26.10.0.jar" tests.QueueTest
java -cp "bin;lib\mysql-connector-j-26.10.0.jar" tests.IntegrationTest
```

## Screenshots

No screenshots are bundled or fabricated. After running the application, capture these real screens and place
them in `screenshots/`:

| Screen | Suggested file name |
|---|---|
| Dashboard with populated cards and available counters | `screenshots/dashboard.png` |
| Customer Registration form and registered-customers table | `screenshots/customer-registration.png` |
| Token Generation confirmation | `screenshots/token-generation.png` |
| Queue Management in FIFO order with Call Next button | `screenshots/queue-management.png` |
| Service Counters with one FREE and one BUSY counter | `screenshots/service-counters.png` |
| Wait Time Estimation with token, free counters and estimate | `screenshots/wait-time.png` |
| Completed Token History | `screenshots/completed-history.png` |

See `screenshots/README.md` for the exact capture checklist.

## Manual verification checklist

1. Register a customer with an invalid phone number and confirm validation blocks it.
2. Confirm the registered customer appears in the customers table.
3. Generate tokens for two customers and confirm token numbers are unique.
4. Open Queue Management and confirm FIFO order matches issue time.
5. Use Call Next Token in Queue Management and confirm the counter becomes BUSY.
6. Try calling another token from the same BUSY counter and confirm it is blocked.
7. Complete the service and confirm the counter becomes FREE and history is updated.
8. Close and reopen the application; confirm waiting tokens are restored in the same FIFO order.
9. Change average service minutes and free-counter count in the Wait Time screen and confirm the estimate changes.

## Notes

- The original `DBConnectionTest.java` is preserved as a working smoke test; it now loads credentials from
  `db.properties` instead of hardcoded source values.
- All DAO queries use `PreparedStatement`.
- Counter assignment and service completion use JDBC transactions with `FOR UPDATE` row locks.
- The MySQL Connector/J JAR is referenced relatively in `.classpath` as `lib/mysql-connector-j-26.10.0.jar`.
