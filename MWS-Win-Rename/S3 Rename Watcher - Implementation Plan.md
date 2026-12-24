# MWS S3 ("Scenario 3") — Global Rename Watcher: Implementation Plan

**Status:** Draft v0.1 — for review with the user before any coding.
**Created:** 2026-12-21 (OC PowerBASIC dev session 0001).
**Task workspace:** `MoveWithShortcuts\MWS-Win-Rename\`
**PB source folder:** `MoveWithShortcuts\MWS-Win-Rename\PB\`
**Repo state:** Task workspace lives in the MWS repo; the plan was committed there as `119fd32`.
**Target program:** MWS (MoveWithShortcuts), the user's existing Java application.
**Scope:** **S3 only** — notify MWS after a file or folder rename completes, with the old and new paths, so MWS
can update all `.lnk` shortcuts pointing at the old path.

S2 ("Scenario 2") (Explorer-to-Explorer drag-drop) is deferred.

## 1. Requirement and constraints

### Functional

- Detect **any file or folder rename** on the system while MWS is running — initiated from Explorer or any other
  application (e.g. `Move-Item`, `Rename-Item`, Java, Office "Save As", shell operations).
- Deliver `(oldPath, newPath, kind, timestamp)` to MWS as soon as possible after the rename completes.
- Do **not** block, veto, or alter the rename; notification is strictly post-operation.
- MWS then runs its existing shortcut-scan/update logic for the old → new mapping, as if the user had entered the
  two paths manually.
- MWS must be running in the background/tray while watching. Renames while MWS is not running are not caught;
  manual before/after entry remains the fallback.
- No folder restrictions: watcher must not depend on a preconfigured list of watched directories.

### Chosen architecture (from session 0001 discussion)

- **Out-of-process 32-bit PB/Win helper EXE** (working name `MwsRenameWatcher.exe`), built with PB/Win 10.04.
- It listens for global **Shell change notifications** (`SHChangeNotifyRegister`), converts rename event PIDLs to
  paths, and sends events to the 64-bit Java MWS process over an IPC channel.
- 32-bit helper EXE on 64-bit Windows is fine (WoW64); no JNA DLL bitness problem because it is a separate
  process.
- Java `WatchService` is not the primary mechanism (no rename event; global recursive watching impractical).
  `ReadDirectoryChangesW` on selected roots is a fallback only.
- S2 will require a separate 64-bit in-process COM shell extension (`DropHandler`/`IDropTarget` +
  `IShellExtInit`) loaded into 64-bit Explorer; PB/Win 10 cannot produce it. S2 is out of scope here.

### Non-goals for S3

- Drag-drop interception (S2).
- Blocking/renaming/modifying shell operations.
- Persistent history across MWS restarts / catching renames that happened while MWS was off.
- A pure-Java-only watcher (not required; PB helper is acceptable/desired).

## 2. High-level architecture

```
Explorer / any app
       |  rename file/folder (normal Windows operation)
       v
Windows Shell  -- SHChangeNotify (rename events, item/folder PIDLs) -->  MwsRenameWatcher.exe (PB, 32-bit)
                                                                               |
                                                                               |  IPC: framed events
                                                                               v
                                                                    MWS (Java, usually 64-bit)
                                                                       - reader thread
                                                                       - PathChange event queue/dispatcher
                                                                       - existing scan/update .lnk logic
                                                                       - UI notification + log
```

MWS owns the helper lifecycle (launch at startup, stop at exit, restart on failure). Manual path entry and
automatic events converge on one MWS internal operation:
`handlePathChange(oldPath, newPath, source)` (existing scan/update logic behind it).

## 3. Component 1 — PB helper (`MwsRenameWatcher.exe`)

### 3.1 Build shape

- PB/Win 10.04: `#COMPILER PBWIN 10`, `#COMPILE EXE "MwsRenameWatcher.exe"`, `#DIM ALL`,
  `#INCLUDE ONCE "Win32API.inc"`, `/I"%PBWin10Path%\WinAPI"` (from the `PBWin10Path` env var; PB source itself
  does not expand env vars), CRLF + ASCII/ANSI source.
- Sources should stay small and modular (e.g. `main.bas`, optional `.inc` for protocol/constants), all in the task
  workspace until relocated.
- No visible UI/console window. It is a background helper process launched by MWS.
- Prefer no third-party runtime dependencies; standard Windows DLLs only (`shell32`, `ole32`, `kernel32`,
  `user32` as needed). PB's runtime is linked into the EXE.

### 3.2 Notification window and message loop

- Create a hidden message-only/non-visible window to receive Shell notifications.
- Use a PB-friendly Win32 window/callback strategy; verify in the spike whether DDT hidden dialog + `CALLBACK
  FUNCTION` or a raw Win32 window class/WndProc with `CODEPTR` works cleanly for the registered message.
- Register for Shell notifications:
  - API: `SHChangeNotifyRegister(hwnd, fSources, fEvents, wMsg, cEntries, pshcne)`.
  - Candidate flags/events to verify against Microsoft docs and this Windows version:
    - sources: `SHCNRF_ShellLevel`, `SHCNRF_InterruptLevel`, `SHCNRF_RecursiveInterrupt`, possibly
      `SHCNRF_NewDelivery` for cross-process-safe shared-memory delivery;
    - events: `SHCNE_RENAMEITEM`, `SHCNE_RENAMEFOLDER` (filter to these; include related events only if testing
      shows renames also arrive under other flags);
    - registered message: e.g. `WM_APP + 1` (or `RegisterWindowMessage`).
  - Handle delivery correctly: if `SHCNRF_NewDelivery` is used, lock/unlock the shell shared-memory notification
    (`SHChangeNotification_Lock`/`SHChangeNotification_Unlock` or equivalent — confirm exact API names/signatures
    from Microsoft docs and available PB declarations). If not using NewDelivery, confirm whether wParam/lParam
    PIDLs are valid cross-process; prefer NewDelivery if required.
- Message loop: `GetMessage`/`TranslateMessage`/`DispatchMessage`; exit on `WM_QUIT` or helper shutdown signal.
- On shutdown: `SHChangeNotifyDeregister`, destroy window, clean exit 0.
- A small hidden window that receives the message is enough; no Explorer integration, no shell extension.

### 3.3 Extracting and normalizing paths

- Rename notifications provide old/new item identifiers (PIDLs). Convert both:
  - Prefer `SHGetPathFromIDListW` for filesystem paths; or `SHGetNameFromIDList(SIGDN_FILESYSPATH)` if available
    (Vista+). Use wide (`WSTRING`) APIs throughout.
  - If conversion fails (virtual shell item, non-filesystem namespace, recycle bin, etc.), drop the event (or emit
    a diagnostic) rather than guessing.
- Determine `kind`: `"file"` / `"folder"` from event type (`SHCNE_RENAMEITEM` vs `SHCNE_RENAMEFOLDER`) and/or
  `GetFileAttributesW(newPath) & FILE_ATTRIBUTE_DIRECTORY` (if the new path exists). If ambiguous, emit
  `"unknown"`/both info fields rather than fail.
- Normalize only minimally; preserve the full Windows path (including spaces, Unicode, UNC `\\server\share` paths).
  Do not force case; MWS should treat paths case-insensitively as appropriate for Windows.
- Deduplicate/coalesce: one rename may produce multiple related shell notifications. Suppress duplicate
  `(oldPath, newPath, kind)` within a short debounce window (e.g. 150–300 ms, tune during tests); do not suppress
  legitimate rapid renames of the same path (A→B then B→C shortly after) unless tests show duplicates.

### 3.4 Helper lifecycle and self-protection

- Single instance per MWS process; if a second helper starts, it should exit cleanly or signal an error (decide
  during implementation; MWS can also hold a single-instance lock/port).
- Ready/error diagnostics: after successful registration, emit a `READY` event; on registration failure emit an
  `ERROR` event with the Win32 error code and exit non-zero (MWS can then show "automatic rename detection
  unavailable" while manual entry still works).
- Shutdown triggers:
  - parent/MWS exit: monitor parent process handle (`OpenProcess(SYNCHRONIZE, ...)` + wait in a helper thread) or
    stdin EOF/control message; post a quit message to the notification window;
  - explicit `QUIT` command from MWS (if stdin/protocol supports it);
  - session logoff/shutdown (`WM_QUERYENDSESSION`/`WM_ENDSESSION` if using a normal window, or OS termination).
  - Prefer graceful deregistration/exit; if MWS is killed hard, OS cleanup must leave no harmful state.
- Debug logging: optional `--debug`/env-gated log file in a caller-specified path; default silent except for
  protocol/error frames on stderr/stdout. Never write into arbitrary user folders by default.

## 4. IPC between PB helper and Java MWS

### 4.1 Candidate channels

| Option | Pros | Cons / unknowns |
|---|---|---|
| **Inherited stdio pipes** via Java `ProcessBuilder` (helper writes `GetStdHandle(STD_OUTPUT_HANDLE)` with `WriteFile`, reads stdin for control) | No ports/files; naturally scoped to child process; pure Java streams; simplest deployment | Must verify PB/Win GUI-subsystem EXE inherits usable stdout/stdin handles from `ProcessBuilder` (spike M0). Must handle blocking/partial reads, UTF-16/binary framing, stderr draining. |
| Named pipe (`\\.\pipe\...`) | Native Windows, local-only, robust | Java side needs JNA or reliable Java pipe access; helper must create/connect/listen; more code. |
| Local TCP loopback (`127.0.0.1`) | Pure Java `ServerSocket`/`Socket`; helper can use WinSock; easy to debug | Port allocation, loopback firewall/security heuristics, process association/authentication; more moving parts. |
| WM_COPYDATA to a Java window | No pipe | Java must create/own a window/message loop (JNA); size/encoding limits; brittle. |

**Recommendation to validate first:** inherited stdout/stdin pipes, because Java `ProcessBuilder` gives clean
lifecycle and pure-Java streams. If the M0 spike shows PB/Win cannot reliably use inherited handles, fall back to
a named pipe or local TCP loopback (decide in M0; document in the task notes).

### 4.2 Framing and encoding (proposed)

- **Binary framed protocol, length-prefixed UTF-16LE** for paths, rather than JSON:
  - PB works natively with UTF-16 (`WSTRING`) and avoids JSON escaping/code-page issues for arbitrary Unicode,
    backslashes, quotes, and control characters.
  - Java reads `DataInputStream` and decodes `UTF_16LE`; lengths are character counts (not bytes) for path fields.
- Proposed frame layout (little-endian integers; exact layout to be frozen in M0/M2):
  - `magic` / protocol version (e.g. 4 bytes `"MWR1"` or `uint32 version`),
  - `type` (`uint16`): `READY=1`, `RENAME=2`, `ERROR=3`, `PONG`/`HEARTBEAT` optional,
  - `flags` (`uint16`, e.g. kind: file/folder/unknown),
  - `oldLen` (`uint32`, UTF-16 code units), `newLen` (`uint32`),
  - `oldPath` (`oldLen * 2` bytes UTF-16LE), `newPath` (`newLen * 2` bytes UTF-16LE).
  - Error frame: `code` (`uint32`) + message length + UTF-16LE message (or UTF-8 stderr text).
- Max lengths: reject absurd values (e.g. > 32,767 code units per path) to avoid corrupt-frame allocations.
- Alternative if binary framing is deemed overkill in M0: UTF-8 JSON Lines (`ChrToUtf8$` + small JSON string
  escaper in PB, `BufferedReader.readLine()` in Java). Decide once, then write the exact frame spec in a separate
  `IPC-Protocol.md` note before coding both sides.
- **Java side:** dedicated reader thread continuously drains stdout; stderr drained to MWS log to avoid pipe
  blocking; on `EOF`/process exit, mark watcher stopped and schedule restart with backoff (e.g. 1s, 5s, 30s; stop
  after N failures and show status). Never block the Swing/JavaFX EDT on pipe reads or scans.
- **Helper side:** write frames atomically with `WriteFile` (loop on partial writes; handle `ERROR_BROKEN_PIPE`
  by exiting cleanly). Do not write diagnostics to stdout; use stderr or debug log only.

### 4.3 Event contract (to confirm with MWS)

- `PathChange(oldPath, newPath, kind, source = AUTO_SHELL, receivedAt)` — one internal Java event type used by
  automatic and manual input.
- `kind`: file / folder / unknown (folders require prefix-based shortcut matching; files exact target matching).
- MWS scan behavior should be idempotent and safe if the same event arrives twice (dedupe in MWS as a second
  layer).
- **Self-trigger feedback loop:** MWS updating `.lnk` files may itself create file operations/renames (e.g.
  writing a temp file and replacing the `.lnk`). Decide during MWS integration:
  - update shortcuts in place without rename, or
  - suppress/ignore expected self-generated rename events while applying a scan (time window or path-set
    matching), or
  - tag scan activity in MWS and filter automatic events originating from its own update window.
  Test explicitly; do not let MWS trigger infinite rescans.

## 5. Component 2 — MWS Java integration

> Prerequisite: inspect the existing MWS source before finalizing class-level steps. The repo location/structure
> has not been provided yet. The plan below describes responsibilities, not exact class names.

- **Watcher manager/service:**
  - Locate helper exe (bundled path relative to app installation or configured path) and start via
    `ProcessBuilder`; keep `Process`, stdout reader thread, stdin control writer, stderr drain.
  - Expose status: `STARTING`, `READY`, `STOPPED`, `FAILED`; surface in MWS UI/tray (e.g. “Auto-rename detection
    active”).
  - Start with MWS (configurable toggle if desired), stop on exit; restart with backoff on unexpected exit.
- **Event dispatch:**
  - Reader thread parses frames, emits `PathChange` to a thread-safe queue/executor.
  - A single scan worker consumes events in order (or coalesces consecutive events); avoids overlapping scans
    touching the same shortcut files.
  - UI notifications come from the EDT (`SwingUtilities.invokeLater` or JavaFX equivalent).
- **Refactor manual entry path to share the core operation:**
  - Existing manual "update shortcuts for oldPath → newPath" becomes `handlePathChange(...)`.
  - Automatic events call the same method; manual entry remains available.
  - Preserve existing behavior for files and folders; verify folder-prefix rewriting rules with existing MWS tests.
- **Selection/scope of `.lnk` scan:** keep MWS's existing scan scope (all relevant shortcut locations); do not
  narrow to watched folders. Confirm whether events for renames of `.lnk` files themselves should trigger a scan
  (probably yes/no per existing MWS semantics; decide with user).
- **User experience:** when automatic rename triggers a scan/update, show the same result feedback as the manual
  workflow (or a concise notification), with the old/new paths and counts of updated shortcuts. If watcher is
  stopped/unavailable, manual entry still works.

## 6. Milestones and sequence

### M0 — Risk-reduction spikes (do first; small throwaway or task-workspace tests)

1. Verify PB/Win 10 EXE can create a hidden message window/callback and receive a registered message; verify
   clean message loop and shutdown.
2. Verify `SHChangeNotifyRegister` delivers file/folder rename notifications to a regular 32-bit desktop process
   on this Windows machine, including:
   - rename file in same folder via Explorer (F2), PowerShell `Rename-Item`, `cmd ren`;
   - rename folder in same folder; shortcuts targeting files inside;
   - move/rename between folders on same volume (`Move-Item`, Explorer cut/paste or drag);
   - cross-volume move/copy (document whether rename events occur);
   - Unicode/space paths, nested dirs; optional UNC path if available;
   - confirm PIDL→path extraction and event flags (`SHCNE_RENAMEITEM` vs `SHCNE_RENAMEFOLDER`, duplicates).
3. Verify IPC hypothesis: Java `ProcessBuilder` (or a minimal 64-bit Java/PowerShell test) starts PB EXE and
   receives binary/text frames from inherited stdout; verify stdin control/EOF/parent-exit shutdown. If PB/Win
   stdio handles are not usable, switch to named pipe/local TCP and record decision.
4. Freeze the frame format and write a short protocol note in this task folder.

**Deliverable:** spike results/decision notes; go/no-go on `SHChangeNotifyRegister` + stdio pipe. Fallback:
`ReadDirectoryChangesW` on fixed drives (explicit rename records, but heavier) or named-pipe/local TCP IPC.

### M1 — PB helper core

- Implement hidden notification window/message loop, registration/deregistration, PIDL→path conversion, event
  filtering/dedupe, ready/error frames, graceful shutdown.
- Put PB source files in the task workspace's `PB\` subfolder. Keep debug logging optional. Build with
  `REPOS\PB-dev\tools\build.ps1` (`REPOS` is the unique root folder containing all modules; `PB-dev` sits directly
  under it, independent of where `MoveWithShortcuts` is nested under `REPOS`), or a direct PBWin command. Source
  files CRLF/ASCII.
- Add a small stand-alone test mode/harness (or log mode) to verify events without MWS.

### M2 — Java watcher client / protocol test harness

- Implement Java side of pipe/framing (reader thread, parser, status, restart logic) and a standalone test driver
  that prints received `PathChange` events.
- Exercise end-to-end with the helper: renames from Explorer and CLI; kill helper; stop MWS; malformed/truncated
  frames; large/Unicode paths.

### M3 — Integrate into MWS

- Add watcher lifecycle/config/status to MWS; refactor manual entry through shared `handlePathChange`; dispatch
  automatic events to scan worker; UI feedback; self-trigger suppression; error/restart handling.
- Run MWS existing shortcut-update tests plus new S3 cases.

### M4 — End-to-end hardening and acceptance tests

Test matrix (minimum):

- Rename a file with `.lnk` shortcuts pointing directly to it → shortcuts updated.
- Rename a folder containing targets of `.lnk` shortcuts → prefix-based targets updated.
- Rename nested folder / file inside a folder; shortcuts outside the renamed folder.
- Rename via Explorer F2, slow double-click if applicable, context-menu Rename, PowerShell `Rename-Item`,
  `Move-Item` within same volume, `cmd ren`/`move`.
- Move across directories on same volume; move across volumes/copy (document what S3 does/doesn't catch).
- Names with spaces, accented/Unicode characters, long paths, UNC paths (if applicable).
- Rapid successive renames, two renames in different folders, rename A→B then B→C.
- MWS busy scanning when another event arrives (queue/coalesce, no lost events/hangs).
- MWS updates shortcuts and does not retrigger itself into a loop.
- MWS not running: no notification (manual entry works). MWS starts/stops repeatedly; helper exits with MWS.
- Helper killed/crashes: MWS shows degraded status, restarts helper with backoff, manual fallback works.
- Elevated application renames (if testable) / UAC-related visibility.
- Windows logoff/shutdown while helper is running (no hang; OS cleanup).

### M5 — Packaging and handoff

- Decide final placement/packaging within MWS for the helper source/binary (currently under `MWS-Win-Rename\PB\`),
  MWS integration changes, tests, and task notes. Keep generated build artifacts out of version control unless
  deliberately chosen.
- Document helper deployment (x86 EXE, Windows 7+? confirm minimum target from PBWin/APIs), MWS configuration,
  logging/diagnostics, limitations (must be running; cross-volume behavior; shell-only filesystem paths).
- Update HON and final checkpoint.

## 7. Risks and open questions for review

1. **`SHChangeNotifyRegister` behavior/flags** — exact events for Explorer rename vs same-volume move vs
   cross-volume move; `SHCNRF_NewDelivery`/locking vs direct wParam/lParam; elevated processes; Windows versions.
   Resolve in M0 before building M1.
2. **PBWin hidden message window** — DDT callback vs raw SDK window/WndProc; verify messages reach our handler.
3. **PBWin inherited stdio** — `GetStdHandle`/`WriteFile` on stdout when launched by Java; if not reliable, pick
   named pipe vs local TCP.
4. **MWS source/integration details** — need repo location, Java version/UI toolkit, existing `handlePathChange`
   / scan API, config, tray/lifecycle, shortcut update mechanism (atomic replace? in-place?).
5. **Self-trigger loop** — MWS updating `.lnk` files may generate renames; suppression strategy required.
6. **Definition of rename** — should same-volume moves between folders count? The shell may report them as rename
   events; likely useful, but confirm. Cross-volume moves are copy/delete, not rename.
7. **Folder rename semantics** — MWS should update shortcuts whose target path equals the old folder or begins
   with old folder + separator; confirm existing behavior.
8. **Task workspace / MWS repo state** — workspace now at `MoveWithShortcuts\MWS-Win-Rename\`; `PB\` is reserved
   for PB source. The folder is not yet committed in the MWS repo (user will commit it later).
9. **S2 later** — do not design S3 to depend on S2. When the 64-bit shell extension exists, it may also emit
   rename events; keep dedupe/path events keyed to avoid double scans if both sources run.
10. **Permissions** — helper runs as the logged-in user; should not require admin. Check shell notification
    visibility for elevated apps and whether MWS/helper should ever run elevated (not by default).

## 8. Immediate next actions after plan review

- Get user approval of this plan and answers to the open questions (especially MWS integration location/API and
  protocol choice).
- Execute M0 spikes in the task workspace, record results in `M0-Spike-Notes.md` (or similar), then finalize
  protocol and start M1.
- No production changes to MWS or PB-dev knowledge base from this plan until separately requested.
