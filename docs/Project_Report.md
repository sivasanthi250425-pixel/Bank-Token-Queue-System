# Bank Token Queue System - Project Report

## Title page

**Project Name:** Bank Token Queue System  
**Student Name:** SIVASANTHI R  
**Register Number:** 2117250020425  
**College:** RIT Chennai  
**Department:** Computer Science and Engineering  
**Course:** Data Structures Mini Project  
**Technology:** Java Swing, JDBC, MySQL 8.0  
**Data Structure:** Queue (custom linked implementation)  
**Guide:** Department faculty  
**Year:** 2026

---

## 1. Aim

To design and implement a desktop application that manages customer tokens in a bank using a real FIFO queue,
with permanent storage in MySQL and a simple Swing graphical interface.

## 2. Problem statement

Banks must serve customers in the order of arrival. A manual or paper-based token system can lose order, duplicate
token numbers, leave counters busy without tracking, and cannot estimate waiting time. The system should:

- register customers;
- issue unique tokens in arrival order;
- display the waiting queue;
- assign the next token to a free counter;
- complete service and update statuses;
- estimate wait time;
- keep completed history;
- restore the queue after restart using MySQL data.

## 3. Requirements

### Functional requirements

1. Customer registration with validation.
2. Token generation from registered customers and fixed service types.
3. FIFO waiting queue using a custom linked data structure.
4. Three service counters with FREE/BUSY status.
5. Call Next Token only for a FREE counter.
6. Complete Service only for a SERVING token.
7. Wait time estimation from customers ahead and FREE counters.
8. Dashboard with available counters, customer list and completed history screens.
9. Database persistence and restart restoration.

### Non-functional requirements

- User-friendly, clean Swing UI.
- PreparedStatement for all SQL.
- Transactions when multiple rows must change together.
- No hardcoded database credentials.
- GUI remains responsive during database operations.
- Clear validation and error messages.

## 4. Hardware and software requirements

| Category | Requirement |
|---|---|
| Hardware | Personal computer with 4 GB RAM (minimum), keyboard, mouse, display |
| Operating System | Windows |
| JDK | JDK 25 LTS |
| IDE | Eclipse IDE |
| Database | MySQL Server 8.0 |
| JDBC Driver | MySQL Connector/J 26.10.0 |
| Build Tool | None; plain Eclipse Java project |

## 5. Procedure

1. Inspect the existing Eclipse project, `.classpath` and JDBC test.
2. Copy the connector JAR into `lib/` and update `.classpath` to a relative path.
3. Move database credentials from Java source into local `db.properties`.
4. Implement model classes with encapsulated fields, validation and inheritance.
5. Implement `QueueADT<T>` and `LinkedQueue<T>` using linked nodes.
6. Implement DAO classes for customers, tokens and counters.
7. Implement service classes for registration, token handling, counters, dashboard and wait time.
8. Build seven Swing screens with navigation and background tasks.
9. Compile all sources and fix errors.
10. Run queue unit tests and database integration tests.
11. Capture screenshots after manual UI verification.

## 6. System architecture

```text
                  +---------------------------+
                  |      ui (Swing screens)   |
                  | BankTokenQueueApp + panels|
                  +-------------+-------------+
                                |
                                v
                  +---------------------------+
                  |        service layer      |
                  | CustomerService           |
                  | TokenService <-- Queue    |
                  | CounterService            |
                  | WaitTimeService           |
                  | DashboardService          |
                  +-------------+-------------+
                                |
                +---------------+---------------+
                |                               |
                v                               v
      +--------------------+          +--------------------+
      |       dao layer    |          |  datastructure     |
      | CustomerDAO        |          | QueueADT<T>        |
      | TokenDAO           |          | LinkedQueue<T>     |
      | CounterDAO         |          +--------------------+
      +---------+----------+
                |
                v
      +--------------------+
      | database layer     |
      | DatabaseConnection |
      | db.properties      |
      +---------+----------+
                |
                v
      +--------------------+
      |   MySQL 8.0 DB     |
      +--------------------+
```

## 7. Database design

### customers

| Column | Type | Description |
|---|---|---|
| customer_id | INT AUTO_INCREMENT PRIMARY KEY | Unique customer id |
| name | VARCHAR(100) NOT NULL | Customer name |
| phone | VARCHAR(15) NOT NULL | Phone number |
| created_at | TIMESTAMP DEFAULT CURRENT_TIMESTAMP | Registration time |

### service_counters

| Column | Type | Description |
|---|---|---|
| counter_id | INT AUTO_INCREMENT PRIMARY KEY | Unique counter id |
| counter_name | VARCHAR(50) NOT NULL | Counter display name |
| status | ENUM('FREE','BUSY') DEFAULT 'FREE' | Current counter status |

### tokens

| Column | Type | Description |
|---|---|---|
| token_id | INT AUTO_INCREMENT PRIMARY KEY | Unique token id |
| token_number | VARCHAR(20) NOT NULL UNIQUE | Display token number |
| customer_id | INT NOT NULL | FK to customers |
| counter_id | INT NULL | FK to service_counters |
| service_type | VARCHAR(50) NOT NULL | Banking service selected |
| status | ENUM('WAITING','SERVING','COMPLETED') DEFAULT 'WAITING' | Token lifecycle |
| issued_at | TIMESTAMP DEFAULT CURRENT_TIMESTAMP | Token issue time |
| completed_at | TIMESTAMP NULL | Completion time |

**Index:** `idx_token_queue(status, issued_at, token_id)` supports FIFO restoration of WAITING tokens.

No schema changes were essential for this project. `schema.sql` is only for future fresh setup and never drops
existing tables.

## 8. Modules

### 8.1 Customer module

- `Person` is an abstract base class with private `name` and `phone`.
- `Customer extends Person` and adds `customerId` and `createdAt`.
- `CustomerDAO` inserts and reads customers using PreparedStatement.
- `CustomerPanel` validates input and shows registration confirmation.

### 8.2 Service Counter module

- `ServiceCounter` stores id, name and FREE/BUSY status.
- `CounterDAO` reads counters and updates status inside transactions.
- `CounterPanel` displays three cards with Call Next and Complete buttons.

### 8.3 Token module

- `Token` stores token, customer, counter, service type, status and timestamps.
- `LinkedQueue<Token>` keeps waiting tokens in FIFO order.
- `TokenService.generateToken()` saves a unique token to MySQL, then enqueues it.
- `TokenService.restoreWaitingQueue()` rebuilds the queue after restart.
- `QueuePanel` prints the queue in FIFO order with position numbers and can call the next token.

### 8.4 Wait Time module

- `WaitTimeService` reads queue position from `TokenService` and counts FREE counters from `CounterService`.
- Customers ahead = queue position - 1.
- Effective counters = maximum of 1 and the number of FREE counters.
- Estimated minutes = ceil(customers ahead / effective counters) x configured average service minutes.
- UI clearly states that the estimate is approximate.

## 9. Algorithms

### 9.1 Enqueue

```text
START
CREATE node with token
IF queue is empty
    front = node
ELSE
    rear.next = node
rear = node
size = size + 1
END
```

### 9.2 Dequeue

```text
START
IF queue is empty
    RETURN null
value = front.data
front = front.next
IF front is null
    rear = null
size = size - 1
RETURN value
END
```

### 9.3 Startup restoration

```text
START
SELECT waiting tokens ORDER BY issued_at ASC, token_id ASC
CREATE empty LinkedQueue
FOR EACH token
    enqueue(token)
REPLACE in-memory queue with restored queue
END
```

### 9.4 Call next token

```text
START
peek queue head
BEGIN TRANSACTION
LOCK selected counter row
IF counter is not FREE -> rollback and stop
LOCK token row
IF token is not WAITING -> rollback and stop
UPDATE token to SERVING with counter id
UPDATE counter to BUSY
COMMIT
dequeue only after successful commit
END
```

### 9.5 Complete service

```text
START
BEGIN TRANSACTION
LOCK selected counter row
FIND SERVING token for that counter
IF no serving token -> rollback and stop
UPDATE token to COMPLETED and set completed_at
UPDATE counter to FREE
COMMIT
END
```

### 9.6 Wait time estimate

```text
START
position = position of token in linked queue
customersAhead = position - 1
effectiveCounters = maximum(1, FREE counter count)
rounds = ceil(customersAhead / effectiveCounters)
estimate = rounds x average service minutes
display estimate with approximate warning
END
```

## 10. Data Structures concepts used

- Queue Abstract Data Type (`QueueADT<T>`).
- Linked implementation using a private inner `Node<T>` class.
- `front`, `rear` and `size` references.
- FIFO ordering: enqueue at rear, dequeue from front.
- Restoration of queue state from persistent storage.
- `toList()` creates a display copy without exposing internal nodes.

## 11. OOPS concepts used

| Concept | Where used |
|---|---|
| Encapsulation | Private fields with validated getters/setters in `Person`, `Customer`, `Token`, `ServiceCounter` |
| Inheritance | `Customer extends Person` |
| Abstraction | `QueueADT<T>` interface and `Person` abstract class |
| Polymorphism | `LinkedQueue<T>` implements `QueueADT<T>`; `Customer` overrides `getDisplayName()` |
| Classes and Objects | Model objects, DAO objects, service objects and UI panel objects |

No meaningless OOPS code was added; every concept supports the application.

## 12. Time and space complexity

| Operation | Time | Space |
|---|---|---|
| `enqueue()` | O(1) | O(1) per node |
| `dequeue()` | O(1) | O(1) |
| `peek()` | O(1) | O(1) |
| `isEmpty()` | O(1) | O(1) |
| `size()` | O(1) | O(1) |
| `toList()` | O(n) | O(n) |
| Queue storage for n tokens | - | O(n) |

## 13. Testing

### Tests executed

| Test area | Result |
|---|---|
| Enqueue, peek and size | Passed |
| Dequeue and FIFO ordering | Passed |
| Empty queue behaviour | Passed |
| `toList()` order | Passed |
| Clear queue | Passed |
| Wait time calculation with free counters | Passed |
| Customer registration | Passed |
| Registered customer list retrieval | Passed |
| Token generation | Passed |
| Waiting token restoration after restart simulation | Passed |
| Call next token | Passed |
| Queue removal after DB commit | Passed |
| Prevent assignment to BUSY counter | Passed |
| Complete service | Passed |
| Counter status updates | Passed |
| Completed token history retrieval | Passed |

Actual summary from `tests.TestRunner`:

```text
Queue tests passed: 25, failed: 0
Integration tests passed: 18, failed: 0, skipped: 0
ALL AVAILABLE TESTS PASSED
```

The integration test deletes only its own temporary records. If existing waiting tokens are present, the test
skips call/complete actions instead of modifying another customer's token.

Visual GUI verification: **NOT TESTED** in the command-line environment. Startup code and window-title creation
were executed, but an on-screen Swing window could not be independently confirmed. Verify visually in Eclipse.

### Manual tests still recommended

- Capture real screenshots of every screen after running the GUI.
- Verify the UI visually after restarting the application with waiting tokens.
- Verify MySQL state in Workbench while calling and completing tokens.

## 14. Screenshots

No screenshots are fabricated in this report. Capture the following real images and place them in `screenshots/`,
then replace each placeholder below.

```text
[SCREENSHOT PLACEHOLDER: Dashboard with total customers, token counts, available counters and three counter cards]

[SCREENSHOT PLACEHOLDER: Customer Registration form and registered-customers table]

[SCREENSHOT PLACEHOLDER: Token Generation screen showing token confirmation]

[SCREENSHOT PLACEHOLDER: Queue Management table in FIFO order with Call Next button]

[SCREENSHOT PLACEHOLDER: Service Counters with one FREE and one BUSY counter]

[SCREENSHOT PLACEHOLDER: Wait Time Estimation showing customers ahead, free counters and approximate minutes]

[SCREENSHOT PLACEHOLDER: Completed Token History table]
```

## 15. Result

The Bank Token Queue System was implemented successfully as a plain Eclipse Java project. The custom linked queue
works with O(1) insertion, removal, peek, empty check and size lookup. Customer registration, token generation,
counter assignment, service completion, wait time estimation and completed history are connected to MySQL through
PreparedStatement-based DAOs. Transactions protect counter and token updates. All executed queue and integration
tests passed, and the application is ready for demonstration after the user captures real screenshots.
