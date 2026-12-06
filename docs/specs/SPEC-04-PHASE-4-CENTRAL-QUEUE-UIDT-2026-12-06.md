# SPEC-04 — Phase 4: Central Download Queue and Background Lifecycle

**Status:** `WAITING_APPROVAL` · **Depends on:** ARC-01 + SPEC-01..03 approval · **Implementation:** NOT AUTHORIZED

## 1. Objective
สร้าง Queue กลางให้ Direct และ HLS ใช้ lifecycle/state contract เดียวกัน และใช้ Android UIDT เป็น carrier หลักสำหรับ long-running downloads ที่ผู้ใช้เริ่มอย่างชัดเจน

## 2. Architecture contract
- Queue Manager เป็นเจ้าของ task lifecycle และ concurrency
- Engine Registry เลือก Direct/HLS engine ตาม validated media kind
- Engine adapter รับ task ID, selection, safe request context handle, staging destination และ cancellation token
- Engine ส่ง progress/state events กลับ Queue Manager; ห้ามแก้ persistent state โดยตรงนอก repository contract
- Existing `VideoRepository`/`Storage` เป็นฐานข้อมูลเดิม; ห้ามสร้างฐานข้อมูลคู่ขนาน
- `VideoDownloadCoordinator` และ `HlsDownloadService` ถูกห่อด้วย adapter ระหว่าง migration จนกว่า legacy work จะถูก reconcile

## 3. Queue states
Required states:
- `QUEUED`, `SCHEDULED`, `RUNNING`, `PAUSING`, `PAUSED`
- `WAITING_FOR_NETWORK`, `NEEDS_AUTHORIZATION`, `RETRY_WAIT`
- `VERIFYING`, `PENDING_PLAYER_VALIDATION`, `READY`
- `FAILED`, `FAILED_CORRUPTED`, `CANCELED`, `PAUSED_STORAGE`

State transitions must be explicit and persisted transactionally. Invalid transitions are rejected. Terminal states are immutable except via an explicit retry/re-enqueue transition.

## 4. Queue behavior
1. Enqueue only after candidate selection and user confirmation.
2. Assign stable task ID; prevent duplicate active tasks for the same candidate/selection fingerprint.
3. Persist task before scheduling execution.
4. Enforce a global concurrency limit; proposed initial value is **2 active transfer tasks**, subject to device benchmark and CEO approval. Per-engine segment parallelism remains separately bounded.
5. FIFO by default; no priority/automatic preemption in initial implementation.
6. Pause/cancel/retry are idempotent and task-scoped.
7. Progress events are throttled/coalesced; persist durable checkpoints independently of UI refresh.
8. A failure in one task must not mutate another task's state or output.
9. Queue UI reads repository snapshots; it does not own transfer state.
10. Transfer completion, integrity completion and Player readiness remain separate.

## 5. UIDT scheduling
- Use JobScheduler user-initiated data transfer jobs on current `minSdk=36` / `targetSdk=36`.
- Schedule only after explicit user action while app is visible/eligible.
- Use one persisted UIDT job for the active queue batch; Queue Manager controls which tasks run within the batch.
- JobService executes work asynchronously and always calls `jobFinished` when the batch ends.
- Persist byte/segment checkpoints frequently; `onStopJob` is not guaranteed for system Stop/termination paths.
- Notification must expose Open Library, Pause Queue and Cancel Queue actions with clear semantics.
- If user invokes system Stop, do not silently reschedule the stopped batch. Preserve state for later user action.
- If system stops job due to system health/thermal/memory, persist safe state and allow system retry only where permitted.
- Do not use ordinary WorkManager long-running workers as a substitute for UIDT; use WorkManager only for short, deferrable maintenance if separately approved.
- On reboot, recover records but require user action to restart the transfer batch; do not auto-start a user-initiated job from BOOT_COMPLETED.

## 6. Persistence and migration
- Additive schema migration only; no destructive reset.
- Keep legacy DownloadManager IDs until their requests are complete/canceled.
- Preserve completed library items, HLS packages, likes, playback position, checksums and timestamps.
- Persist task engine, state, selection, byte/segment checkpoint, ETag/Last-Modified, safe error code, safe source fingerprint and staging/final paths.
- Never persist plaintext credentials/signed query secrets.
- If context is unavailable after process death, mark task `NEEDS_AUTHORIZATION`.
- Atomic transitions and unique task identity prevent duplicate execution after process restart.

## 7. Concurrency and race handling
- Queue state updates use compare-and-set/version checks or equivalent transaction guards.
- Only one active worker owns a task lease at a time.
- Cancel wins over late progress/completion callbacks.
- Retry creates a new execution generation; stale callbacks from old generations are ignored.
- File promotion uses atomic replacement; two tasks cannot target the same final path.
- Queue shutdown persists state before worker termination.

## 8. Failure handling
- Network unavailable: WAITING_FOR_NETWORK
- User pause: PAUSED
- System stop: recoverable PAUSED/QUEUED according to stop reason; no false completion
- User system Stop: preserved but not auto-rescheduled
- Authorization expired: NEEDS_AUTHORIZATION
- Storage low: PAUSED_STORAGE
- Corrupt output: FAILED_CORRUPTED and remove/retain staging only according to recovery policy
- Unsupported engine/media: FAILED with stable reason code
- Database migration failure: do not start transfer; preserve old DB and surface safe error

## 9. Acceptance criteria
- [ ] Direct and HLS tasks use one persistent state machine.
- [ ] Queue enforces approved concurrency and no duplicate active task.
- [ ] Pause/resume/cancel/retry are idempotent and race-safe.
- [ ] Process death/reboot recovery restores state without duplicate workers.
- [ ] UIDT starts only from eligible user action and displays required notification.
- [ ] User system Stop does not silently restart.
- [ ] System stop/thermal/memory interruption preserves checkpoint and can recover.
- [ ] No long-running dataSync FGS remains as the permanent queue carrier.
- [ ] Existing DownloadManager requests and completed Library data survive migration.
- [ ] Task state never becomes READY before validation and required Player gate.
- [ ] Android 16 tests cover UIDT start/stop/retry, notification actions, quota/thermal and process death.

## 10. Required tests
Queue state transition table, concurrent enqueue dedupe, task lease race, pause/cancel race, stale callback generation, database migration, legacy DM reconciliation, UIDT eligibility failure, UIDT notification, system stop, user Stop, process kill, reboot recovery, network loss, low storage and task completion/validation ordering.

**Approval:** CEO approval of SPEC-04 is required before Phase 4 code changes.
