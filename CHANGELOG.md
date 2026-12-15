# Module MoveWithShortcuts

# Changelog

## [4.1.1-SNAPSHOT]


### Changed

- `ProgressTracker` takes the `Analyzing shortcuts`, `Updating shortcuts`, `Finalizing`, `Parsing read results` and
  `Summarizing read results` labels from `IShortcutUpdater`, so a label and the line that an updater writes cannot drift
  apart any more (MWS-0055).

- Update the `dutil` dependency to its latest version.

- Update the `duserinputoutput` dependency to its latest version.

- Update the `dcommandlinearg` dependency to its latest version.

- Update the `dapplication` dependency to its latest version.

- Update the `dfile` dependency to its latest version.

- Update the `dparam` dependency to its latest version.


### Added

- The `mslinks-one-by-one` shortcuts-updater kind, which runs `WinShortcutsUpdater_OneByOne` over
  `WinShortcutUpdater_mslinks`; it is selectable with `-shortcuts-updater mslinks-one-by-one` or in the GUI combo
  box, and `ps-scripts-multi` remains the default (MWS-0043).


### Removed


### Fixed

- Progress lines are recognised whichever output method wrote them: the texts received through `outChars` and
  `asIsChars` are split into lines and run through the progress tracker like the ones received through `outLine`, so
  the `mslinks-one-by-one` updater's progress no longer fills the operation-detail area and the bar advances through
  the `Updating shortcuts` phase. The line was recomposed correctly but travelled on a channel the GUI did not filter
  (MWS-0054, live run 01).

- The progress lines of the `mslinks-one-by-one` updater are recognised again: they no longer flood the
  operation-detail area, and the progress bar shows the `Updating shortcuts` phase with the percentage actually reached
  (MWS-0052, live run 02).

- An invalid boolean value for `CreateContextMenu`, `Console` or `PreserveShortcutTimestamps` is now reported with the
  standard parameter-validation message (parameter name, value, accepted forms and configuration source) instead of only
  the bare parser text; these parameters are loaded through `AParams.loadBooleanParam`.


### Internal changes

- The one-by-one updater that delegates to `WinShortcutUpdater_mslinks` is exercised by `matchingLinkUpdated`,
  `nonMatchingLinkUntouched` and `testExecute01`: step 8.1b checks that a file move remaps the work folder, and it
  passes now that the updater remaps it too (MWS-0053).

- Run Mockito's agent from JVM startup (`-javaagent` on `mockito-core` plus `-Xshare:off` in surefire's `argLine`) instead of letting it self-attach: the test output no longer carries the `Java agent has been loaded dynamically` warnings and the CDS note (DLibs-0005).
