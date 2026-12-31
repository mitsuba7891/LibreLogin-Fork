# LibreLogin-Velocity changelog

This fork artifact was reviewed and updated with AI assistance (Freebuff assistant using GPT Luna 5.6).

## 0.25.1

- QR maps now work with PacketEvents 2.15.x and Minecraft clients up to 26.4; 26.4.1 clients are clamped to 26.4 by PacketEvents and also receive the map. The Velocity JAR no longer downloads its own PacketEvents API copy through Libby, which previously shadowed the installed PacketEvents plugin and disabled QR maps.
- `/2fa` setup banner with clickable `otpauth://` URI and click-to-copy `[COPY SECRET]`/`[COPY URI]` buttons; the QR map lands in the middle hotbar slot; the backend is asked to snap the player to the lobby spawn via the `wheily:auth_guard` channel (AquaSpawn-aware with WheilyAuthGuard 1.4.7+).
- `/login` usage and help only show `[2fa_code]` for accounts that have second factor enabled (dynamic `%2fa%` marker in `syntax.login`, migrated automatically); already-authenticated players get the "already authorized" reply; usage colours render through ACF again.
- Compiled against Velocity API 4.4.1.

## 0.25.0

- Added complete paginated help with permission filtering, aliases, visible descriptions and safe command suggestions.
- Renamed the plugin ID to `librelogin-fork`, reusing legacy data directories and preserving commands/permission nodes.
- Added Minecraft 26.3 / protocol 777 support through PacketEvents 2.14.0, with runtime mapping checks and a clear manual-2FA fallback.
- Missing optional QR integrations and first-time setup now use informational notices rather than misleading warnings/fatal-error announcements.

## 0.25.0-beta.5

- Added interactive `/librelogin` help with runtime status and clickable command suggestions.

## 0.25.0-beta.4

- Dependency/documentation update for the shared SQLite connector warning fix; Velocity behavior is otherwise unchanged.

## 0.25.0-beta.3

- Shuts down the proxy after generating first-run configuration so a supervisor can restart it only after the files are filled in.
- Updated English installation guidance and release notes.

## 0.25.0-beta.2

- Restricted unauthenticated and pending-2FA players to configured limbo backends, including effective redirected destinations.
- Preserved backend connection failure reasons and handled missing connection results.
- Added optional QR delivery and text-only 2FA setup; disabled providers no longer bypass account factors.
- Hardened registered-account IP sessions and made `/log` optional.
- Updated user guides and bundled the verified MIT notice for TOTP; retains the beta.1 hardening.

## 0.24.10

- Added a Velocity-asset-aware fallback to the fork's GitHub releases when the primary Modrinth update check fails.
- The checker remains notification-only and never contacts the official LibreLogin release feed.

## 0.24.9

- Update notices now query `librelogin-fork` on Modrinth instead of the official LibreLogin GitHub repository.
- The checker recommends the Velocity-specific stable file and never downloads or replaces the installed JAR.

## 0.24.8

- Added shared session/password/attempt services, legacy-hash upgrades and account cooldowns that survive reconnects.
- Replaced deprecated event ordering and moved signed-chat blocking to the required AuthLimbo backend to avoid modern client kicks.
- Hardened premium/session validation and removed sensitive authentication data from logs.
- Maintained client/protocol handling from 1.13 through 26.2; protocol translation remains the network's responsibility.

## 0.24.7

- Every message value in the generated `messages.yml` is written between double quotes; messages may use `\n` line breaks, `[center]` centering and YAML list syntax for multi-line messages.

## 0.24.6

- Proxy-side authentication artifact separated from the Paper artifact.
- Fixed the Adventure `Title.Times.of(...)` runtime crash by using the compatible `Title.Times.times(...)` API.
- Added combined `/login <password> <2fa_code>` guidance and 2FA title/subtitle improvements.
- Added manual TOTP provisioning output when QR projection is unavailable.
- Added premium/autologin protection: `/2fa` requires `/cracked` first.
- Updated PacketEvents integration to 2.13.0 for newer Paper/Minecraft protocol handling. Install PacketEvents separately; it is not bundled.
- Kept Protocolize optional and isolated under the Velocity integration package.
- Added readable YAML migration, guide comments, configurable prefix and quoted premium throttling message.
- Added MySQL/MariaDB URL driver selection and updated runtime database libraries.
- Removed NanoLimbo and BungeeCord integration paths from the supported architecture.

See the root [`CHANGELOG.md`](../CHANGELOG.md) for the complete fork history and [`README.md`](README.md) for installation.
