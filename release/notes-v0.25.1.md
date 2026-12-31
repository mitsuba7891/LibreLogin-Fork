# LibreLogin-Fork 0.25.1

Quality-of-life release focused on the 2FA setup flow and the QR map delivery. Everything from 0.25.0 is included; this is a drop-in replacement for Velocity proxies and standalone Paper servers.

## 2FA setup UX

- The `/2fa` setup message is now a centered multi-line banner: the `otpauth://` URI is a clickable link and the secret/URI are compact click-to-copy buttons (`[COPY SECRET] | [COPY URI]`, full value on hover). Messages stay configurable via `%secret%`/`%uri%`; `FifthMessagesMigrator` rewrites the old layouts automatically.
- `/2fa` asks the backend to snap the player to the lobby spawn (where the QR map display is) through the `wheily:auth_guard` channel. On Paper backends running AquaSpawn, WheilyAuthGuard 1.4.7+ teleports to the AquaSpawn join spawn; otherwise to the world spawn.
- The QR map is delivered in the middle hotbar slot (slot 5) so it is in hand immediately.

## Login usage per account

- `Usage: /login ...` and the help menu now only mention `[2fa_code]` for accounts that actually have second factor enabled. `syntax.login` uses a dynamic `%2fa%` marker (same pattern as the login prompt); `SixthMessagesMigrator` migrates the old default automatically.
- Players who are already authenticated get the normal "already authorized" reply instead of a usage reminder.
- The usage line is rendered through ACF again, so its `<c2>`/`<c3>` colour tags work.

## QR maps / PacketEvents

- Optional QR maps now work with PacketEvents 2.15.x and Minecraft clients up to 26.4 (protocol 778); 26.4.1 clients are clamped to 26.4 by PacketEvents and also receive the map.
- Fixed a class-shadowing bug: the Velocity jar no longer downloads its own PacketEvents API copy through libby, which previously hid the installed PacketEvents plugin and disabled QR maps. The Paper jar keeps bundling it (it bootstraps PacketEvents itself).

## Dependencies

- Velocity API 4.4.1, Paper API 26.4.1.build.94-beta, PacketEvents 2.15.1.

## Install notes

- Velocity: drop the jar in `plugins/`. Optional: install PacketEvents 2.15.0+ for QR maps (without it, manual 2FA setup remains available).
- Paper: drop the jar in `plugins/`; PacketEvents libraries are downloaded on first start.
- `messages.yml` is migrated automatically through revision 6.
