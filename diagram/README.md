# Project Architecture & Component Interaction Diagrams

This directory contains Mermaid UML diagrams (`.mmd`) illustrating the core architectures, data flows, and component interactions within the Organisation Management Suite and Core SDK.

---

## 📋 Diagram Index

### 1. High-Level Modular Architecture (`architecture.mmd`)
Illustrates the relationship between the application module (`:app`), core SDK (`:orgcore`), persistence layer (`:orgdatabase`), and structured logging (`:orglogger`).
- [View Architecture Diagram](./architecture.mmd)

### 2. Offline-First Synchronizer Pipeline (`synchronizer_pipeline.mmd`)
Illustrates how `SequentialSynchronizer`, `AccountCompositeSynchronizer`, and concrete synchronizers (`UserAccountSynchronizer`, `RelatedAccountsSynchronizer`, `UserAttendanceRapportSynchronizer`) execute parallel and sequential data fetching, batch chunking, and local Room caching.
- [View Synchronizer Pipeline Diagram](./synchronizer_pipeline.mmd)

### 3. Hierarchical Request Executor Architecture (`request_executor_tree.mmd`)
Illustrates the B-tree routing pattern where `AppRequestExecutor` dispatches incoming requests to domain-specific execution routers down to leaf handlers (`LoginRequestExecutor`, `CancelAttendanceRequestExecutor`).
- [View Request Executor Tree Diagram](./request_executor_tree.mmd)

### 4. Background Queue & Offline Execution Flow (`background_queue.mmd`)
Illustrates how `TaskScheduler`, `WorkManagerTaskScheduler`, `OfflineQueueSyncTask`, and `PayloadProcessor` manage deferred offline mutations and background task synchronization.
- [View Background Queue Diagram](./background_queue.mmd)
