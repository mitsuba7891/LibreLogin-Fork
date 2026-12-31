# Changelog

All notable changes in this fork are documented here. This release is based on [kyngs/LibreLogin](https://github.com/kyngs/LibreLogin) and preserves its Mozilla Public License 2.0 notices.

## 0.25.1 — 2FA setup polish and QR delivery fixes

- The `/2fa` setup message is a centered multi-line banner: the `otpauth://` URI is a clickable link and the secret/URI are compact click-to-copy buttons (`[COPY SECRET] | [COPY URI]`, full value on hover). Messages stay configurable via `%secret%`/`%uri%`; `FifthMessagesMigrator` rewrites older layouts automatically.
- `/2fa` asks the backend to snap the player to the lobby spawn through the `wheily:auth_guard` channel, in front of the QR map display. Paper backends running AquaSpawn with WheilyAuthGuard 1.4.7+ teleport to the AquaSpawn join spawn; other backends fall back to the vanilla world spawn. The snap never runs while the player is locked.
- The QR map is delivered in the middle hotbar slot (slot 5) so it is in hand immediately, in both the PacketEvents and Protocolize projectors.
- `Usage: /login` and the help menu only mention `[2fa_code]` for accounts that actually have second factor enabled. `syntax.login` uses a dynamic `%2fa%` marker (same pattern as the login prompt) and `SixthMessagesMigrator` migrates the old default. Already-authenticated players get the normal "already authorized" reply instead of a usage reminder, and the usage line renders through ACF again so its `<c2>`/`<c3>` colour tags work.
- Optional QR maps now work with PacketEvents 2.15.x and Minecraft clients up to 26.4 (protocol 778); 26.4.1 clients are clamped to 26.4 by PacketEvents and also receive the map.
- Fixed a class-shadowing bug: the Velocity jar no longer downloads its own PacketEvents API copy through Libby, which previously hid the installed PacketEvents plugin and disabled QR maps. The Paper jar keeps the full Libby list because LibreLogin bootstraps PacketEvents itself there.
- Updated Velocity API to 4.4.1, Paper API to `26.4.1.build.94-beta` and PacketEvents to 2.15.1. `isProxyConfigured` moved to Paper's `ServerConfiguration#isProxyEnabled` (`Bukkit.spigot().getSpigotConfig()`/`getPaperConfig()` were removed in 26.4.1); tests updated for Adventure 5's typed `ClickEvent` payload.

## 0.25.0 — Complete help, fork identity and Minecraft 26.3

- Replaced the fixed eight-command help list with all registered, permitted commands, including optional account features and alias details.
- Added six-command pages, clickable Previous/Next navigation, `/librelogin [page]` and `/librelogin help [page]`, page completion and invalid-page recovery. Account/staff commands remain suggestions, never click-to-execute actions.
- First-time configuration generation is informational rather than a fatal-error/refusal announcement; real startup failures continue to block authentication. Removed duplicate platform-level refusal logs.
- Renamed the internal Paper/Velocity plugin ID/name to `librelogin-fork`, preserving commands, permission nodes, database IDs and existing data directories. Paper retains the legacy `LibreLogin` provider alias.
- Updated PacketEvents to 2.14.0, Paper API to `26.3.build.206-stable` and the supported client protocol upper bound to 777 (Minecraft 26.3). Older PacketEvents mappings fall back to Protocolize's legacy range or manual 2FA instead of being advertised as 26.3-compatible.
- Missing optional QR integrations now produce an INFO notice explaining that manual 2FA remains available, with current PacketEvents/version guidance. Real incompatible installed integrations still produce actionable warnings.
- Updated CI to JDK 25 and added tests plus release-archive verification to the artifact build. Source promotion to `master` does not create a GitHub release or tag.

## 0.25.0-beta.5 — Interactive administrator help

- `/librelogin` now displays version, platform, database, TOTP and email status.
- The help output lists useful administrator commands with hover descriptions; clicking a command suggests it in the chat bar without executing it.
- `/librelogin about` keeps the original license/version information message.
- Beta.4 SQLite keepalive fix and beta.3 startup/spawn fixes are included unchanged.

## 0.25.0-beta.4 — SQLite pool warning fix

- Disabled Hikari keepalive pings for the local SQLite connector. This removes the misleading `keepaliveTime is greater than or equal to maxLifetime` warning without changing database behavior.
- Beta.3 startup-restart and modern Paper async-spawn fixes are included unchanged.
- The release remains a pre-release; the real server's database type is controlled by `config.yml` and is not changed by the JAR.

## 0.25.0-beta.3 — Startup restart and modern Paper spawn handling

- A first startup that generates configuration now requests a Paper restart or shuts down the Velocity proxy instead of leaving an empty authentication configuration active. A process supervisor must relaunch Velocity/Paper when required.
- Paper now listens to `AsyncPlayerSpawnLocationEvent`, eliminating the deprecated `PlayerSpawnLocationEvent` warning and avoiding premature `Player` creation.
- Paper destination selection now works from the pre-login profile UUID and preserves the post-login location cache by UUID.
- Updated English user guides and release documentation with the first-start restart behavior.
- `BUILD SUCCESSFUL`: 73 tests, `licenseCheck`, platform JARs and release archive.
- This remains a pre-release; tablist textures and live Minecraft server/proxy matrix testing remain pending.

## 0.25.0-beta.2 — Authentication fixes and user guides

- Made `/log` optional with `login-log-alias`, preserving `/login` and `/l`.
- Preserved Velocity's connection failure reason and handled missing connection results.
- Enabled manual TOTP setup on Paper independently of QR support; added `totp.qr-enabled: false` for text-only setup on either platform.
- Refused login for accounts with an existing second factor when the TOTP provider is disabled instead of silently skipping verification.
- Restricted unauthenticated and pending-2FA Velocity players to configured limbos, checking effective redirected destinations.
- Prevented unregistered offline accounts from reusing stale IP sessions; rejected incomplete, expired and future-dated session metadata.
- Validated Mojang session response names and premium UUIDs on Paper, preserving the expected premium UUID across the encrypted handshake.
- Used a constant-time nonce comparison and added 35 regression cases (73 tests total).
- Updated README badges, Spanish user guides, migration notes and the review of all 22 LibreLoginProd issues.
- Resolved the TOTP license uncertainty through the inherited MIT declaration and exact release-tag license; bundled its notice in the JARs and ZIP.
- Included user guides and dependency license information in the release ZIP.
- Retained all beta.1 hardening: verified database TLS defaults, SMTP TLS on 465, the packaged password list, licence-resource portability and startup failure refusal without terminating the server/proxy process.
- This is a pre-release. Paper spawn-event migration and tablist textures remain pending; no live Minecraft server/proxy matrix has been certified by these unit tests.

## 0.24.12 — Login brute-force protection & authentication bossbar

### Brute-force protection

- Failed login/TOTP attempts are counted per account and reset after a configurable cooldown window, configurable from `config.yml`:
  - `max-login-attempts` — how many failed attempts are allowed (default `5`, `0` or less disables the protection).
  - `milliseconds-to-refresh-login-attempts` — the time window in milliseconds before the attempts expire (default `60000`).
- Once the limit is reached the player is kicked with a dedicated, configurable message that includes the remaining cooldown, and `/login` is refused with the remaining wait time while the account is blocked.
- New messages in `messages.yml`: `kick-error-too-many-attempts` and `error-too-many-attempts` (both accept the `%seconds%` placeholder).

### Authentication bossbar

- While a player is awaiting login/registration a bossbar counts down the remaining authentication time (`seconds-to-authorize`).
- New configuration keys in `config.yml`:
  - `use-boss-bar` — enable/disable the countdown bossbar (default `true`).
  - `bossbar-color` — color of the bossbar (default `GREEN`).
  - `bossbar-style` — style of the bossbar (default `PROGRESS`).
- New messages in `messages.yml`: `bossbar-login` and `bossbar-register` (both accept the `%time%` placeholder, formatted as `MM:SS`).
- The bossbar is removed automatically when the player authenticates, disconnects or is kicked by the time limit, and the global chat prefix is not applied to it.

## 0.24.10 — GitHub update-check fallback

- Added a resilient update-source chain: Modrinth remains primary and the public `mitsuba7891/LibreLogin-Fork` GitHub releases API is used only when Modrinth fails through network, HTTP or malformed-response errors.
- The fallback never queries the official `kyngs/LibreLogin` repository and selects only the matching Paper or Velocity asset from stable fork releases.
- A successful Modrinth response does not trigger an unnecessary GitHub request, even when the installed version is already current.
- Console output identifies the source used and reports when fallback activation was necessary; if both services fail, neither downloads nor changes any file.
- Added regression tests for primary success, fallback activation, dual-source failure preservation and GitHub platform-asset selection.

## 0.24.9 — Modrinth update notifications

- Replaced the upstream `kyngs/LibreLogin` GitHub release check with the public Modrinth API for [`librelogin-fork`](https://modrinth.com/plugin/librelogin-fork).
- The checker considers stable releases only and selects the matching Paper or Velocity file when a newer semantic version is available.
- Console notices now include the installed/latest versions, recommended filename, direct Modrinth download URL and project page.
- Updates remain administrator-controlled: LibreLogin never downloads, replaces or executes a JAR automatically.
- Added an identifying Modrinth `User-Agent`, connection/read timeouts, fail-safe error handling and regression tests for version/platform selection.

## 0.24.8 — Security, Paper 26.2 and architecture refactor

### Authentication and security

- Refactored authentication into dedicated password, attempt-limiting and user-session services.
- New installations use Argon2id, five failed-attempt protection with a reconnect-resistant 60-second cooldown, an eight-character minimum password and a 120-second authentication deadline. Existing configuration values are preserved.
- Successful legacy SHA/BCrypt verification is upgraded transparently to the configured provider; legacy digests remain available only for verification and migration.
- Added constant-time hash comparisons, Argon2 parameter safety bounds, malformed-hash rejection and secure random salts.
- Fixed session IP validation, login nonce replay/continuation paths, unexpected Mojang session responses, malformed TOTP attempt accounting and sensitive command logging.
- Expanded Paper/AuthLimbo protection to cover chat, movement, commands, block/entity interaction, damage/projectiles, inventory actions, pickup/drop, hand swaps and consumption while unauthenticated.

### Performance, storage and platform support

- Cached the resolved user across packet, pre-login, spawn, join and command phases to avoid repeated database reads.
- Moved update/list downloads, session metadata writes and database work away from the Paper main thread.
- Closed SQL statements/results deterministically and replaced per-login IP record loading with native `COUNT(*)` queries.
- Updated compilation to JDK 25 and Paper API 26.2 while retaining Java 21 bytecode for shared artifacts.
- Maintained client/protocol handling from 1.13 through 26.2; older clients still require the network's protocol translation layer.
- Updated PacketEvents to 2.13.0, isolated current Paper compatibility bridges and removed dead listeners, helpers and an inactive CrazyLogin migrator.
- Added cryptography and sensitive-log regression tests and verified platform-filtered Paper, Velocity and AuthLimbo artifacts.

## 0.24.7 — Message formatting upgrade (AI-assisted)

This release was reviewed and updated with AI assistance (Freebuff assistant using GPT Luna 5.6) and applies to the LibreLogin fork.

### Message formatting (messages.yml)

- Every scalar message value in the generated `messages.yml` is now written between double quotes (`"..."`), including multiline values, list entries and single-quoted values that the YAML serializer previously emitted unquoted or with single quotes.
- Message values may be written as YAML lists; every list entry becomes one chat line:

  ```yaml
  prompt-login:
    - "Line one"
    - "[center]&e&lLine two"
  ```

- `\n` inside a value creates a line break (e.g. `"Line one\nLine two"`).
- `[center]` at the start of a line centers that line using pixel-based measurement, so centered titles and prompts look right in chat.
- MiniMessage and legacy `&` colour codes keep working inside the quoted values.
- Added a new header to the generated `messages.yml` documenting the new syntax, the fork origin and the AI-assisted review.
- Extended the YAML quoting engine so SnakeYAML-wrapped plain and single-quoted scalars, and `|-` block scalars, are all folded back into single-line double-quoted values, keeping the file valid and fully quoted.
- Added `MessageFormattingTest` covering list values joined into lines, literal `\n` handling, `[center]` padding and centered list entries, plus updated `ConfigDumpTest` assertions for the quoted output.

### Configuration and messages (continued)

- Configurable literal chat prefix from `messages.yml` (`prefix: "LibreLogin"`, empty to disable), excluded from titles, subtitles, action bars and emails.
- `/login <password> <2fa_code>` guidance for users with TOTP enabled.
- Premium/autologin accounts cannot enable 2FA until they switch back to cracked with `/cracked`.
- Throttled premium-validation messages use a quoted single-line scalar.

## 0.24.6 — Fork documentation and release update

### Major architecture and platform changes

- Added separate, platform-labelled artifacts:
  - `LibreLogin-Velocity-0.24.6.jar` for proxy-side authentication.
  - `LibreLogin-Paper-0.24.6.jar` for standalone Paper authentication.
  - `AuthLimbo-1.0.0.jar` for the Paper backend used as a Velocity limbo.
- Added a release ZIP with one installation folder, README and changelog per component.
- Removed the obsolete BungeeCord platform, metadata and dependencies from the active build.
- Removed NanoLimbo from the supported release architecture. A normal registered Paper backend running AuthLimbo now provides the limbo world and movement lock.
- Added AuthLimbo as a small independent Paper plugin that creates/uses `auth_void`, keeps unauthenticated players in the void limbo and blocks movement, teleport abuse, interaction, damage, item drops and inventory actions.
- Kept the Java 21 bytecode baseline and documented that newer JVMs do not automatically certify every newer Minecraft or proxy release.
- Retained the source and executable distribution obligations of the upstream MPL-2.0 project and added fork attribution throughout the release documentation.

### Authentication, routing and 2FA

- Fixed the Velocity authorization crash caused by Adventure API incompatibility by replacing removed `Title.Times.of(...)` usage with `Title.Times.times(...)`.
- Added `/login <password> <2fa_code>` guidance so users can submit password and TOTP code together.
- Added the 2FA placeholder to login prompts/titles where applicable.
- Added manual TOTP secret/provisioning-URI output when QR projection is unavailable, so users are not blocked by a missing image integration.
- Reused the validated Protocolize projector during proxy 2FA setup and isolated the optional Protocolize implementation under the Velocity integration package.
- Added checks so `/2fa` and `/2faconfirm` are unavailable while premium/autologin is active; users must use `/cracked` first.
- Updated PacketEvents to 2.13.0 for newer Paper version strings and protocol mappings. Velocity uses PacketEvents as a separately installed external plugin; the Paper artifact loads its runtime library through Libby.
- Preserved the safe premium validation policy: Mojang, PlayerDB and MineTools are tried in sequence, while a complete API outage fails closed instead of allowing unsafe offline impersonation.
- Prevented players from carrying vehicles into Paper limbo during login, addressing the horse-death reproduction from upstream issue #402 pending live-server confirmation.

### Configuration and messages

- Migrated active configuration and messages to readable block-style YAML.
- Added automatic HOCON-to-YAML conversion with `.conf.pre-yaml.bak` backups.
- Added per-key guide comments to generated `config.yml`, including the mail section and configuration revision.
- Preserved legacy values during migration and added atomic config writes with validation reloads.
- Added a configurable literal message prefix from `messages.yml`:

  ```yaml
  prefix: "LibreLogin"
  ```

  Set `prefix: ""` to disable it. Prefixes remain excluded from titles, subtitles, action bars and email templates.
- Corrected `kick-premium-error-throttled` to a quoted single-line YAML scalar.
- Documented the database field order as database name, host, port, user and password.
- Added official MySQL Connector/J alongside MariaDB Connector/J. The connector selects MariaDB for `jdbc:mariadb://` and MySQL for `jdbc:mysql://`.
- Preserved separate username/password configuration fields rather than embedding credentials in JDBC URLs.

### Build, dependency and release tooling

- Replaced the unavailable Libby Gradle plugin with a self-contained `generateLibbyJson` task that emits repositories, relocations and SHA-256 Base64 checksums.
- Kept runtime libraries compile-only where they are downloaded by Libby at startup.
- Updated MariaDB Connector/J, MySQL Connector/J, HikariCP, SQLite JDBC and PostgreSQL JDBC versions.
- Retained the required LGPL/native-resource dependency notices in `docs/dependency-licenses.md`.
- Replaced legacy license-header and Blossom tooling with native Gradle tasks and generated Velocity sources.
- Upgraded the Gradle wrapper to 9.6.1 and Shadow to 8.3.11.
- Added `platformJars` and `releaseArchive` tasks with platform filtering and reproducible release layout.
- Removed the obsolete `mcupload` publication plugin and its credentials from CI; external publication is now explicit and platform-aware.
- Updated CI artifact verification to inspect the separate Paper and Velocity JARs without retired PaperMC download endpoints.
- Added regression tests for YAML block style, guide comments, message-key integrity, HOCON migration and legacy-value preservation.

### Upstream baseline retained in this fork

The fork carries the upstream LibreLogin functionality and history, including premium autologin, password registration/login, sessions, case-sensitive name validation, database migrations, player-data migration, Floodgate/Geyser support, TOTP 2FA, API providers, Paper and Velocity integrations, and the public API module. The full upstream history remains available in Git.

### Compatibility and limitations

- Build and release artifacts target Java 21 bytecode.
- PacketEvents 2.13.0+ must be installed separately where QR projection is required.
- Protocolize remains optional and is subject to its own protocol ceiling and compatibility matrix.
- Paper/Velocity/Minecraft combinations, especially future 26.x combinations, require live-server smoke testing.
- This changelog records fork changes; it is not a guarantee that every client protocol or platform build is compatible.

## 0.24.0 — Upstream baseline

- Added support for Minecraft 1.21.4.
- Added support for Java 23 build environments.
- Fixed the Paper “logged in from another location” issue from upstream issue #296.

For earlier upstream history, see the original project: <https://github.com/kyngs/LibreLogin/blob/master/CHANGELOG.md>.
