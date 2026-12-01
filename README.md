# Staff Tools

**Staff Tools** is a collection of utilities designed to assist staff members in managing their tasks and responsibilities efficiently.

## Current Features

* Fly command
* Time now w/ timezone support
* Help menu builder
* Command/event registry

## Future plans

* Finish time utils
* Implement NMS visibility for vanish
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

## Vanish state (NMS integration pending)

The `me.refrizor.vanish` feature owns `VanishedPlayerRecord`, its mapper and
repository, `VanishService`, and `CommandVanish`. Staff identity remains in
`me.refrizor.player`; the initial migration already provides the
`vanished_players` table, so no schema change is needed.

Vanish state is loaded before command registration. Reads (`isVanished`,
`find`, `getVanishedPlayers`) are in-memory and thread-safe. Mutations
(`toggle`, `vanish`, `unvanish`, `setFlags`) are asynchronous, serialized
on the existing database executor, and publish state only after successful SQL
writes. A record exists only while vanish is enabled; its timestamp and
64-bit flags persist across restarts. Flag meanings are reserved for the NMS
integration.

To test the state-only command, set `commands.vanish.enabled: true` in
config.yml, restart the plugin, and use `/vanish` as a registered staff player
with `stafftools.vanish` (operator by default). Enabling vanish requires an
existing `staff_players` row, matching the schema's foreign-key intent.
Staff registration commands are not implemented yet. Unvanish does not require
a fresh membership check. The repository checks membership at insertion even
though the existing SQLite connection configuration does not enable foreign
keys globally. Future staff removal must coordinate with the vanish service
to clear persistent and cached state.

The command is disabled by default and does not hide any player, intercept
packets, change entity tracking, or suppress join/quit messages. A separate
`vanish state` audit records asynchronous success, failure, or denial; the
ordinary `vanish` audit still records command dispatch. When integrating NMS,
use the service's cached lookup for visibility decisions and apply visibility
changes on the appropriate server thread after successful transitions.

## Configurable messages

`messages.yml` is created in the plugin data directory on first startup.
Fly and vanish use a shared injected `MessageService` and typed `MessageKey`
values. Missing keys fall back to the bundled YAML without rewriting existing
customizations. Messages support Adventure MiniMessage and tag resolvers.

`prefix.visibility` accepts `all`, `successful`, or `none`. Explicit
`<prefix>` tags work in any mode and prevent automatic duplication.
Success classification belongs to the message key, not its text.
Restart the plugin to apply edits for now; the service supports reloading
but no reload command is registered yet. Other commands and Paper-generated
permission or parsing errors have not been migrated.

## Build

Use JDK 26 and `./gradlew build` (`gradlew.bat build` on Windows). Tests cover SQLite
persistence and command wrappers. The deployable JAR, including SQLite, is written
to `build/libs/`. Both `jar` and `build` also copy the bundled JAR to
`dev-server/plugins/StaffTools.jar`, replacing the previous deployment.
The server is not automatically restarted or reloaded.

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
