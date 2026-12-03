# Project Architecture & Component Interaction Diagrams

This directory contains Mermaid UML diagrams (`.mmd`) illustrating the core architectures, data flows, and component interactions across all modules of the Organisation Management Suite.

---

## 📋 Diagram Index

### 1. Main Multi-Module System Architecture (`main_modules_architecture.mmd`)
Overview of the four main modules (`:app`, `:orgcore`, `:orgdatabase`, `:orglogger`) and their high-level inter-module communication.
- [View Main Modules Architecture Diagram](./main_modules_architecture.mmd)

### 2. High-Level Modular Dependencies (`architecture.mmd`)
Illustrates the component dependencies between UI, core business logic, persistence facades, and logging.
- [View Architecture Dependency Diagram](./architecture.mmd)

### 3. Database Layer Architecture `:orgdatabase` (`orgdatabase_architecture.mmd`)
Details the data persistence flow from public API facades (`AccountDataApi`, `OfflineRequestDataApi`) down through SPI providers, Room DAOs, entities, and the Room SQLite database.
- [View Database Architecture Diagram](./orgdatabase_architecture.mmd)

### 4. Offline-First Synchronizer Pipeline (`synchronizer_pipeline.mmd`)
Illustrates how `SequentialSynchronizer`, `AccountCompositeSynchronizer`, and concrete synchronizers (`UserAccountSynchronizer`, `RelatedAccountsSynchronizer`, `UserAttendanceRapportSynchronizer`) execute parallel and sequential data fetching, batch chunking, and local Room caching.
- [View Synchronizer Pipeline Diagram](./synchronizer_pipeline.mmd)

### 5. Hierarchical Request Executor Architecture (`request_executor_tree.mmd`)
Illustrates the B-tree routing pattern where `AppRequestExecutor` dispatches incoming requests to domain-specific execution routers down to leaf handlers (`LoginRequestExecutor`, `CancelAttendanceRequestExecutor`).
- [View Request Executor Tree Diagram](./request_executor_tree.mmd)

### 6. Background Queue & Offline Execution Flow (`background_queue.mmd`)
Illustrates how `TaskScheduler`, `WorkManagerTaskScheduler`, `OfflineQueueSyncTask`, and `PayloadProcessor` manage deferred offline mutations and background task synchronization.
- [View Background Queue Diagram](./background_queue.mmd)
