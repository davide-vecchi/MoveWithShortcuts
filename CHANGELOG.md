# Module MoveWithShortcuts

# Changelog

## [4.1.0] - 2026-12-07


### Changed

- Update the `commons-lang3` dependency to its latest version.

- Update the `mockito-core` dependency to its latest version.

- Show the module's version in the start-up messages, in the log titles and in the usage text: the application description now includes the version read through `AAppContext.getVersion`, e.g. `MoveWithShortcuts v. 1.2.3 - ...` .

- Update the `threadsafenumberformat` dependency to its latest version.

- Update the `dlog` dependency to its latest version.

- Update the `dutil` dependency to its latest version.

- Update the `duserinputoutput` dependency to its latest version.

- Update the `dcommandlinearg` dependency to its latest version.

- Update the `dapplication` dependency to its latest version.

- Update the `dfile` dependency to its latest version.

- Update the `dparam` dependency to its latest version.

- The operation-detail area now reproduces the execution text faithfully: blank lines are no longer discarded, so the per-shortcut outcome blocks and the messages keep the separation they have in the console.

- The message reporting that the processing of the shortcuts has started no longer adds a trailing blank line, so the block that follows it is separated by a single blank line.

- A folder move now removes the source folders it leaves empty, walking up and stopping at the first non-empty folder; links and junctions are never removed, and `SourceFolderCleanup = none` restores the previous behaviour.

- In console mode the configured default search folder is used as the search folder without asking, when it is usable;
  the prompt appears only when no usable default is configured.


### Added

- The new `StatusAreaFontFamily` and `StatusAreaFontSize` configuration parameters set the font family and the point size
  of the GUI operation-detail area; the family defaults to `Consolas`, the size to 12, and an unusable value falls back
  to the default with a warning in the operation-detail area at startup.

- The new `SourceFolderCleanup` configuration parameter selects what happens to the source folders that a folder move
  leaves empty: `delete-ancestors` (the default), `delete-parent`, `report` or `none`.

- The new `PreserveShortcutTimestamps` configuration parameter, `-preserve-shortcut-timestamps` command-line option
  and GUI checkbox preserve the last-write time ("Date modified") of the shortcut files that are updated; only
  successful updates are restored, also when the shortcut file is renamed. Default off.


### Removed


### Fixed


### Internal changes

- Remove the explicit `byte-buddy` and `byte-buddy-agent` overrides: `mockito-core` now brings 1.18.17, which supports Java 21, and no source references them.

- The configuration parameters are now loaded once per process and read from the resulting `MoveWithShortcutsParams`
  instance, which `MoveWithShortcuts` keeps in a field like the other applications do; before, every parameter access
  re-read and re-validated the configuration file, up to seven times at GUI startup and once per operation.

- Use `duser_input_output.ConsoleColor` instead of Jansi's `Ansi.Color` for the console colours; the module no longer uses Jansi directly.

- Dependencies used directly by the sources are now declared explicitly instead of arriving transitively (DLibs-0037): org.jabref:mslinks and org.mockito:mockito-core, both used by the tests.

- The executable JAR manifest declares `Enable-Native-Access: ALL-UNNAMED` (JDK 24+ native-access handling).
