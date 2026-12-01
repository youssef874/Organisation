# Organisation Management Suite & Core SDK

🚧 **Status:** Active Work-In-Progress (Early Development / Alpha)

An enterprise-grade, offline-first organization management suite and modular SDK built with **Jetpack Compose**, **Kotlin Coroutines & Flow**, **Clean Architecture**, and a **Modular Multi-Module Architecture**. 

This repository serves as a robust foundation for workforce operations—currently establishing core infrastructural engines, secure authentication, hierarchical request routing, and resilient offline-first synchronization.

---

## 🏗️ Project Architecture & Modules

The repository is structured into decoupled, maintainable modules:

- **`:app`**: The primary Android application module featuring Jetpack Compose UI, Material 3 design, navigation, and feature screens.
- **`:orgcore`**: The core business logic layer containing domain models, synchronizers, authentication services, request executors, and caching pipelines.
- **`:orgdatabase`**: The data persistence layer built with Room, providing public API facades (`AccountDataApi`, `OfflineRequestDataApi`) and pluggable SPI providers (`AccountProvider`, `OfflineRequestProvider`) for test fakability.
- **`:orglogger`**: Structured logging framework and debug strategies.

---

## 📊 Architecture & System Diagrams

To visualize how components interact across the project, detailed Mermaid UML diagrams are available in the [diagram directory](./diagram/README.md):
- [High-Level Architecture](./diagram/architecture.mmd)
- [Offline-First Synchronizer Pipeline](./diagram/synchronizer_pipeline.mmd)
- [Hierarchical Request Executor Tree](./diagram/request_executor_tree.mmd)
- [Background Queue & Offline Execution Flow](./diagram/background_queue.mmd)

---

## ⚙️ Core Architectural Highlights

### 1. Offline-First Synchronization Engine (`sync`)
- **Dual-Pipeline Execution**: Powered by `BaseSynchronizer`, `AccountCompositeSynchronizer` (parallel execution for independent data streams), and `SequentialSynchronizer` (ordered, fail-fast dependency pipelines).
- **Batch Chunking**: Efficiently processes and persists large datasets in manageable batches (e.g., related accounts and attendance records).
- **Type-Safe Error Resilience**: Maps network and database errors into structured `SyncResult` states (`Success`, `PartialSuccess`, `Error.NetworkError`, `Error.DatabaseError`, `Error.Unauthorized`, `Error.Unknown`).

### 2. Hierarchical Request Executor Architecture (B-Tree Pattern)
- **Decoupled Request Routing**: Instead of monolithic network clients, constraints flow down a hierarchical tree of routers (`AppRequestExecutor` $\rightarrow$ domain routers like `AttendanceRequestExecutor` $\rightarrow$ leaf executors like `LoginRequestExecutor` or `CancelAttendanceRequestExecutor`).
- **High Testability**: Each executor is independently testable using reusable test fakes.

### 3. Background Queue & Offline Execution
- **Task & TaskScheduler (`WorkManagerTaskScheduler`)**: Encapsulates background work units (`Task`) and schedules them robustly using WorkManager (e.g., executing `OfflineQueueSyncTask` when network connectivity returns).
- **PayloadProcessor (`AppPayloadProcessor`, `AttendancePayloadProcessor`)**: Inspects, deserializes, and routes incoming server payloads and queued offline mutations type-safely.

---

## 🗺️ Feature Roadmap & Extensibility

Because this project is in active development, attendance and management features are being introduced incrementally. The architecture has been intentionally designed with clean abstractions (such as pluggable SPI providers and synchronizers) to allow seamless integration of upcoming components:

- **Current / Implemented:**
  - Modular Clean Architecture & dependency boundaries.
  - Secure Authentication service and DataStore login caching.
  - Core parallel/sequential synchronizer pipelines and caching layers.
  - Extensive Robolectric unit & integration test suites using stateful fakes.
- **Planned / Upcoming Modules & Extensions:**
  - Complete attendance tracking workflows (check-ins, leave requests, and reporting).
  - Payroll and payment processing modules.
  - Task assignment, coordination, and tracking.
  - Server push notification handling and background event dispatchers.

---

## 🧪 Testing Strategy

The project emphasizes rigorous testability without heavy mocking frameworks. It utilizes rich, in-memory stateful test fakes (`FakeAccountProvider`, `FakeAuthenticationProvider`, `FakeCache`, `FakeSynchronizer`, `FakeNetworkMonitor`).

To run unit and Robolectric integration tests:

```bash
# Run core unit and integration tests
./gradlew :orgcore:testDebugUnitTest

# Run database tests
./gradlew :orgdatabase:testDebugUnitTest

# Run app unit tests
./gradlew :app:testDebugUnitTest
```

---

## 📦 Tech Stack & Libraries
- **UI**: Jetpack Compose, Material 3, Navigation, Lifecycle Compose.
- **Concurrency**: Kotlin Coroutines, StateFlow, SharedFlow, `runTest`.
- **Persistence**: Room Database, Jetpack DataStore.
- **Testing**: JUnit 4, Robolectric, Coroutines Test.
