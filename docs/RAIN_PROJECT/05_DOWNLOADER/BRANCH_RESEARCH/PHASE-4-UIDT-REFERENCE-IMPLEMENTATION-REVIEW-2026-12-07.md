# Phase 4 — Reference Download Engine and UIDT Implementation Review

**Date:** 2026-12-07  
**Reference archive:** `RAIN-Research-Full.zip`  
**Reference app:** All Video Downloader & Player  
**RAIN specification:** SPEC-04 — Central Download Queue and Background Lifecycle  
**Status:** Static research review; implementation findings are not runtime claims.

## 1. Scope and evidence

The owner-provided ZIP was materialized and inspected directly. The archive contains the reference APKs, Decompiled source, Browser-Report source/resources, manifest, and research indexes. It is a decompiled APK research package, not an original Gradle/Kotlin source project.

The archive's own `Research-Reports/README.md` states that the indexes are static-analysis indexes and are not proof of runtime behavior. The archive audit records 69,944 ZIP entries and successful CRC validation. The two source trees have matching relative paths but 19 differing file pairs; relevant classes must be checked in the selected tree rather than assuming both trees are interchangeable.

Evidence used for this review:
- `Decompiled/sources/defpackage/v22.java`
- `Decompiled/sources/com/liulishuo/filedownloader/services/DownloadTransferService.java`
- `Decompiled/sources/com/liulishuo/filedownloader/model/FileDownloadModel.java`
- `Decompiled/resources/assets/filedownloader.properties`
- `Decompiled/resources/AndroidManifest.xml`
- `Research-Reports/README.md`

No reference-app code, APK, assets, or proprietary resources were copied into RAIN.

## 2. Confirmed UIDT integration in the reference APK

### 2.1 Manifest

The decoded manifest records:
- Package: `videoplayer.videodownloader.downloader`
- Minimum SDK: 32
- Target SDK: 36
- Permission: `android.permission.RUN_USER_INITIATED_JOBS`
- UIDT service: `com.liulishuo.filedownloader.services.DownloadTransferService`
- Service binding permission: `android.permission.BIND_JOB_SERVICE`
- Service export: false

The manifest separately declares `NotifyService` with `foregroundServiceType="specialUse"` and a special-use description for notification-panel shortcuts. That service is distinct from the FileDownloader transfer engine and the UIDT JobService; the two must not be conflated.

### 2.2 Job scheduling path

Static analysis of `defpackage/v22.java`, method `g0(Notification, int)`, confirms the following path on API 34+:
1. It checks the FileDownloader task state and whether a matching JobParameters instance is already registered.
2. For the task-started state, it stores the task notification in a process-local map keyed by task/job ID.
3. It schedules a JobScheduler job with `setUserInitiated(true)`.
4. It sets `NETWORK_TYPE_ANY`.
5. It supplies an estimated download byte count from the engine task model and an upload estimate of zero.
6. When the engine reports terminal/intermediate stop states, it calls `jobFinished(..., false)` for the matching JobParameters and removes the tracked parameters.

This is a per-FileDownloader-task UIDT bridge. It is not evidence of a single app-wide Direct+HLS central queue.

### 2.3 JobService path

`DownloadTransferService` extends `JobService`. Its `onStartJob`:
- Looks up the notification associated with the job ID.
- On API 34+, passes that notification to `setNotification(...)`.
- Tracks the JobParameters while the transfer is active.

Its `onStopJob` returns true. This is a static observation of the reference implementation, not a behavior RAIN should copy. RAIN SPEC-04 requires that a user-triggered system Stop must not silently reschedule the stopped batch.

### 2.4 Transfer persistence and concurrency settings

The reference `filedownloader.properties` records:
- `download.min-progress-step=65536` bytes.
- `download.min-progress-time=2000` ms.
- `download.max-network-thread-count=3` by default, with configured bounds 1–12.
- A FIFO pending queue for tasks beyond the configured network-thread limit.
- Separate-process FileDownloader mode by default.

The reference FileDownloadModel stores task ID, URL, path, status, bytes received, total bytes, error, ETag, connection count, and path mode. This demonstrates the kinds of durable transfer metadata the engine tracks. It also stores a URL; RAIN must not adopt that persistence behavior for raw credentials or signed query strings because SPEC-04 explicitly prohibits persisting those secrets.

The reference has separate task-launch and network-thread controls. The observed default value of three is not proof of a global app-wide concurrency limit. RAIN's approved global Direct+HLS concurrency remains exactly two; HLS segment parallelism is separately bounded.

## 3. Comparison with RAIN SPEC-04

| Area | Reference evidence | RAIN requirement / disposition |
|---|---|---|
| UIDT carrier | JobScheduler UIDT per FileDownloader task | One UIDT job for the active central queue batch, as SPEC-04 states |
| Job declaration | RUN_USER_INITIATED_JOBS and BIND_JOB_SERVICE | RAIN manifest already declares both |
| User initiation | setUserInitiated(true) | RAIN JobInfo already uses setUserInitiated(true); scheduling must remain tied to an eligible visible user action |
| Notification | JobService.setNotification | RAIN JobService sets a queue notification with Open Library, Pause Queue and Cancel Queue actions |
| Network constraints | NETWORK_TYPE_ANY | RAIN currently uses NETWORK_TYPE_ANY |
| Estimated bytes | Reference supplies known engine estimate | Android recommends estimates; SPEC-04 does not make estimates an acceptance requirement. Consider only when reliable totals are available and without changing task behavior |
| Queue concurrency | FileDownloader network-thread count and FIFO pending queue | RAIN global queue limit is owner-approved at two active tasks across Direct + HLS |
| Persistence | FileDownloader model/SQLite engine database | RAIN must keep using existing `rain_browser.db`; no second database |
| Secrets | Reference model stores URL | RAIN must retain redacted source references and ephemeral authorized request context only |
| User Stop | Reference JobService returns true from onStopJob | Do not copy. Android's Task Manager Stop terminates the app process and does not call onStopJob for running UIDT jobs; it prevents those user-visible jobs from being rescheduled |
| Recovery | Reference restores in-flight records to paused and has a separate resume inquiry path | RAIN must persist checkpoints and require explicit user action; process-death recovery must not silently schedule a new UIDT batch |

## 4. Android platform behavior that affects Phase 4

Official Android UIDT guidance confirms:
- UIDT jobs are intended for long-running user-initiated transfers.
- The app must declare RUN_USER_INITIATED_JOBS, declare a JobService with BIND_JOB_SERVICE, and call setUserInitiated(true).
- JobService must call setNotification while the job is running; the notification is required shortly after onStartJob.
- Work must run asynchronously and jobFinished must be called when the batch ends.
- UIDT jobs should be scheduled while the app is visible or in an allowed state.
- When the user presses Stop in the system Task Manager, Android terminates the app process immediately, does not call onStopJob for running jobs, and prevents those user-visible jobs from being rescheduled.
- System health stops such as thermal or memory pressure are a different path; durable checkpoints and recovery are still required.

Official references:
- https://developer.android.com/develop/background-work/background-tasks/uidt
- https://developer.android.com/reference/android/app/job/JobService

### Critical implementation implication

A unit test that only checks `DownloadQueueStopPolicy.shouldReschedule(STOP_REASON_USER)` is not sufficient to prove user-Stop behavior, because the real Task Manager Stop path does not invoke onStopJob. The important acceptance path is process termination with durable queue state, no automatic UIDT reschedule, and an explicit later user action before a new batch starts.

The initial source review found that MainActivity startup did not independently reconcile stale RUNNING/VERIFYING queue tasks when no new UIDT job was scheduled. The Phase 4 implementation branch has since added `DownloadQueueManager.reconcileInterruptedTasks(...)` to startup reconciliation. It checks for an active or pending UIDT job, preserves tasks that still have an in-memory request context, restores the READY / PENDING_PLAYER_VALIDATION gates, and marks interrupted tasks without authorization context as NEEDS_AUTHORIZATION. It does not schedule a UIDT job. Android 16 automated tests were added for Direct + HLS recovery and for HLS reauthorization retry; CI verification is pending.

The same implementation review also found and corrected three related state/lifecycle gaps: HLS reauthorization now retries an existing NEEDS_AUTHORIZATION queue task; queue cancellation is allowed while a task is PENDING_PLAYER_VALIDATION; and DownloadQueueJobService clears its static active-service reference when destroyed. These changes remain subject to passing CI and full SPEC-04 acceptance.

## 5. Review conclusions

1. The ZIP does contain useful decompiled code examples for UIDT scheduling and JobService notification hand-off. The most relevant implementation is `v22.g0(...)` together with `DownloadTransferService`.
2. The reference uses one UIDT job per engine task; RAIN must retain SPEC-04's one-job-per-active-queue-batch design instead of copying the reference's job granularity.
3. The reference's three-thread network setting is not a reason to change RAIN's approved global concurrency of two.
4. The reference's raw URL persistence must not be copied; RAIN's credential/signed-URL redaction requirement is stricter.
5. The reference's `onStopJob() = true` must not be copied because it conflicts with RAIN's user-Stop policy and Android's actual Task Manager Stop lifecycle.
6. RAIN implements the main UIDT declaration/scheduling/notification shape. Process-death recovery, HLS reauthorization retry, player-gate cancellation and service lifecycle cleanup have now been added on the Phase 4 branch; automated verification is pending.
7. This review is static research only. It does not establish reference-app runtime behavior and does not authorize copying proprietary implementation code.

## 6. Guardrails

- Keep the approved global concurrency at two.
- Keep queue persistence in the existing SQLite database.
- Do not persist plaintext credentials, cookies, authorization headers, or signed URL query secrets.
- Do not add a long-running dataSync foreground service as the permanent queue carrier.
- Do not auto-start UIDT from BOOT_COMPLETED.
- Do not merge a PR, publish a Candidate/Official APK, or modify the Keystore, Signing Certificate, Application ID, or Release workflow.
- Do not perform real-device testing before Phase 6.
