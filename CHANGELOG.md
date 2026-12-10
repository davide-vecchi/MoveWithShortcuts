# Module MoveWithShortcuts

# Changelog

## [4.1.1-SNAPSHOT]


### Changed

- Update the `dutil` dependency to its latest version.

- Update the `duserinputoutput` dependency to its latest version.

- Update the `dcommandlinearg` dependency to its latest version.

- Update the `dapplication` dependency to its latest version.

- Update the `dfile` dependency to its latest version.

- Update the `dparam` dependency to its latest version.


### Added


### Removed


### Fixed


### Internal changes

- Run Mockito's agent from JVM startup (`-javaagent` on `mockito-core` plus `-Xshare:off` in surefire's `argLine`) instead of letting it self-attach: the test output no longer carries the `Java agent has been loaded dynamically` warnings and the CDS note (DLibs-0005).
