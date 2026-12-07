# Phase 4 — Central Queue / UIDT Baseline Audit

**Date:** 2026-12-07  
**Specification:** `docs/specs/SPEC-04-PHASE-4-CENTRAL-QUEUE-UIDT-2026-12-06.md`  
**Specification status:** APPROVED  
**Implementation status:** IN PROGRESS — baseline audit and implementation branch created  
**Approved global concurrency:** 2 active transfer tasks  
**Branch:** `feature/DEV-04-central-download-queue-uidt-20261207`  
**Base commit:** `fe4532aeb164b69ecc4046d417ab9684247c6930`

## 1. Owner decision

CEO explicitly approved the SPEC-04 proposed initial Global Queue Concurrency value of **2 active transfer tasks** on 2026-12-07. This limit applies globally across Direct and HLS transfers. Per-engine segment parallelism remains independently bounded.

## 2. Existing implementation baseline

The following facts were confirmed from the Phase 3 source branch at the base commit:

| Area | Existing implementation | Phase 4 gap |
|---|---|---|
| Persistence | `SqliteStorage` / `VideoRepository` use the existing `rain_browser.db` database | No queue-task table or transactional compare-and-set/lease API exists |
| Direct transfers | `VideoDownloadCoordinator` owns Direct transfers; the newer direct path uses a process-wide executor and in-memory active-job map | No global Direct+HLS scheduler, durable task lease, or execution generation |
| Legacy Direct | Android `DownloadManager` requests are persisted through `VideoRecord.downloadId` | Must reconcile existing request IDs without discarding active requests |
| HLS transfers | `HlsDownloadService` owns HLS work with a single-thread executor and in-memory cancellation map | HLS is not scheduled through a shared persistent queue |
| Background carrier | HLS service is declared as `foregroundServiceType="dataSync"` and starts with `FOREGROUND_SERVICE_TYPE_DATA_SYNC` | Must migrate long-running queue execution to UIDT; legacy service remains only during controlled migration |
| Boot behavior | `VideoDownloadBootReceiver` currently handles interrupted video transfers | Must recover queue records without automatically restarting a UIDT batch |
| Completion gate | `VideoRepository` has `VERIFYING` and `PENDING_PLAYER_VALIDATION` states | Queue must preserve these gates and never report READY prematurely |
| Authorization | Direct/HLS request authorization context is held in memory | Queue persistence must never store plaintext credentials or signed query secrets |

## 3. Required architecture work

Implementation must remain within SPEC-04 and preserve the existing repository/storage base:

1. Add an additive queue persistence schema to the existing SQLite database. Do not create a second database.
2. Add transactional storage operations needed for atomic state transitions, task identity uniqueness, version checks, and task leases. A process-local `synchronized` block alone is not sufficient for cross-component race safety.
3. Define the queue task model and explicit transition table for all SPEC-04 states.
4. Implement stable deduplication using a safe candidate/selection fingerprint. Do not persist raw credentials or signed query secrets.
5. Implement a single Queue Manager with global concurrency fixed at 2 and FIFO scheduling.
6. Introduce Direct and HLS adapters that preserve existing transfer engines, cancellation, checkpoints, validation, and player readiness gates.
7. Implement UIDT scheduling through JobScheduler user-initiated data transfer jobs. Starting a batch must require an eligible, explicit user action while the app is visible.
8. Implement queue notification actions: Open Library, Pause Queue, Cancel Queue. A user-triggered system Stop must not silently reschedule the stopped batch.
9. Implement recovery for process death, reboot, network loss, storage pressure, thermal/memory/system stops, and expired authorization.
10. Reconcile legacy DownloadManager requests and existing completed Library records without deleting or resetting them.

## 4. Acceptance and verification checklist

- [ ] Direct and HLS use one persistent queue state machine.
- [ ] Global concurrency is enforced at 2 active transfer tasks.
- [ ] Duplicate active task enqueue is prevented transactionally.
- [ ] Task leases and execution generations reject stale workers/callbacks.
- [ ] Pause, resume, cancel, and retry are idempotent and race-safe.
- [ ] Process-death recovery does not create duplicate workers.
- [ ] Reboot recovery requires explicit user action before restarting UIDT.
- [ ] UIDT eligibility and notification requirements are tested.
- [ ] System Stop preserves state and does not silently restart.
- [ ] Thermal/memory/system interruptions preserve durable checkpoints.
- [ ] Legacy DownloadManager requests remain tracked until complete/canceled.
- [ ] Completed Library records, likes, playback position, checksums, and timestamps survive migration.
- [ ] READY remains gated by structural validation and Player validation.
- [ ] Android 16 tests cover UIDT lifecycle, notification actions, quota/thermal, process death, and recovery.
- [ ] Lint, unit tests, debug build, and Android 16 instrumentation pass.

## 5. Project guardrails

- No PR merge.
- No Candidate/Official APK build or publication and no GitHub Release before Phase 6.
- Do not modify the original Keystore, Signing Certificate, Application ID, or `.github/workflows/android-release.yml`.
- Do not uninstall the app, clear app data, or perform physical-device testing before Phase 6.
- Do not bypass DRM, paywall, authentication, or access controls.
- No dependency additions or database reset. Any dependency change requires separate approval.
- Keep Phase 4 work on this feature branch; do not push implementation to `main`.

## 6. Current disposition

This audit is a baseline deliverable, not a claim that Phase 4 implementation or acceptance criteria are complete. The first code change must establish additive transactional queue persistence in the existing storage layer and its migration tests before adapters or UIDT scheduling can safely depend on it.
