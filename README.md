# Staff Tools

**Staff Tools** is a collection of utilities designed to assist staff members in managing their tasks and responsibilities efficiently.

## Current Features

* Fly command
* Time now w/ timezone support
* Help menu builder
* Command/event registry

## Future plans

* Finish time utils
* Add vanish command
* Add completion-aware auditing for asynchronous staff actions
* Add fake disconnect command with presets to choose from

## Command auditing

All plugin commands registered through `CommandRegistry` are audited automatically.
The registry wraps BasicCommand execution and every executable Brigadier node, including
redirect targets, while preserving permissions, requirements, arguments, and suggestions.
Add new commands through the registry helpers; commands need no repository dependency
or audit marker interface.

Entries contain a stable action path (for example `staff list`), sender UUID, source
world, result, timestamp, and sender name in metadata. Non-player senders receive a
stable namespaced UUID derived from their sender class and name. Raw arguments are
not stored. Positive Brigadier results and normally returning BasicCommand handlers
mean `SUCCEEDED`; zero/negative results and thrown exceptions mean `FAILED`.
For asynchronous handlers this describes dispatch, not completion of the later task.
Use `AuditRecorder` at the service operation's completion when that distinction matters.
Parsing failures and permission rejections before callback execution are handled by
Paper and are outside this audit boundary. Direct BasicCommand wrapper calls also
check permission and record `DENIED`.

SQLite writes run on the database executor. Persistence failures are logged at SEVERE
without replacing command results or exceptions. Shutdown drains queued work for up
to 30 seconds. `/staffutils logs` shows the newest 100 entries and requires
`stafftools.audit.view` (operator by default); failure responses return on the server
thread. Database failure means auditing is best effort, not a transactional guarantee.

Default configuration preserves data between restarts and does not insert sample
staff or audit entries. Existing installations should remove
`FORCE_FACTORY_NEW_ON_BOOT` from their saved `developer.flags` to retain their data.
Existing historical sample entries are preserved.

## Build

Use JDK 26 and `./gradlew build` (`gradlew.bat build` on Windows). Tests cover SQLite
persistence and command wrappers. The deployable JAR, including SQLite, is written
to `build/libs/`; building does not copy it into a running server.

## Migration regression tests

Run `./gradlew test --tests "me.refrizor.db.DatabaseMigratorTest"`
(or `.\gradlew.bat test --tests "me.refrizor.db.DatabaseMigratorTest"` in PowerShell).
These tests use temporary SQLite files. They automatically exercise fresh installation,
upgrade from every registered migration prefix, schema equivalence, migration history,
repeat runs, SQLite integrity, and foreign-key consistency. They also check migration
registration and simulate failures to verify ordering, rollback, and retry behavior.

Put migration implementations under `me.refrizor.db.migrations` and register them in
`DatabaseMigrator.registeredMigrations()`. The registration check fails if a concrete
migration in that package is omitted. Add new versions instead of editing applied
migrations. For migrations that transform data, also add representative before/after
fixtures: generic schema checks cannot prove that a transformation preserves its
intended meaning or detect edits to a migration already deployed elsewhere.
