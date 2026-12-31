/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package xyz.kyngs.librelogin.common.command.commands.tfa;

import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.Default;
import co.aikar.commands.annotation.Description;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import xyz.kyngs.librelogin.common.AuthenticLibreLogin;
import xyz.kyngs.librelogin.common.command.Command;
import xyz.kyngs.librelogin.common.command.InvalidCommandArgument;
import xyz.kyngs.librelogin.common.config.ConfigurationKeys;

import java.util.concurrent.CompletionStage;

@CommandAlias("2fa|2fauth|2fauthcode")
public class TwoFactorAuthCommand<P> extends Command<P> {
    public TwoFactorAuthCommand(AuthenticLibreLogin<P, ?> plugin) {
        super(plugin);
    }

    @Default
    @Description("Start two-factor authentication setup for your account.")
    public CompletionStage<Void> onTwoFactorAuth(Audience sender, P player) {
        return runAsync(() -> {
            checkAuthorized(player);
            var user = getUser(player);
            var auth = plugin.getAuthorizationProvider();

            if (user.autoLoginEnabled()) {
                throw new InvalidCommandArgument(getMessage("error-not-cracked"));
            }

            if (auth.isAwaiting2FA(player)) {
                throw new InvalidCommandArgument(getMessage("totp-show-info"));
            }

            var totpProvider = plugin.getTOTPProvider();

            if (totpProvider == null) {
                throw new InvalidCommandArgument(getMessage("error-unknown"));
            }

            // QR projection needs a platform image integration (Velocity/Bungee).
            // Without one, for example on Paper, 2FA still works with the manual
            // secret and provisioning URI sent below.
            var imageProjector = plugin.getImageProjector();
            var qrAvailable = plugin.getConfiguration().get(ConfigurationKeys.TOTP_QR_ENABLED)
                    && imageProjector != null && imageProjector.canProject(player);

            sender.sendMessage(getMessage("totp-generating"));

            var data = totpProvider.generate(user);

            auth.beginTwoFactorAuthAsync(user, player, data).whenComplete((failure, transferError) -> {
                var transferFailure = failure != null ? failure : transferError;
                if (transferFailure != null) {
                    // Report the failure instead of leaving the player stuck at
                    // "Generating 2FA code..." with no follow-up message.
                    plugin.getLogger().warn("2FA setup could not move "
                            + plugin.getPlatformHandle().getUsernameForPlayer(player)
                            + " to a limbo server", transferFailure);
                    sender.sendMessage(getMessage("error-unknown"));
                    return;
                }

                plugin.cancelOnExit(plugin.delay(() -> {
                    if (!auth.isAwaiting2FA(player)) return;

                    // Tell the backend the setup started so lobby-side plugins
                    // (e.g. WheilyAuthGuard) can move the player to spawn,
                    // where the QR map is placed. No-op without a listener.
                    plugin.getPlatformHandle().notifyTwoFactorSetupStarted(player);

                    // Deliver the manual route before any optional map packets.
                    sender.sendMessage(getMessage("totp-show-info"));
                    sender.sendMessage(clickableManualInfo(data.secret(), data.provisioningUri()));

                    if (qrAvailable) {
                        try {
                            var currentServer = plugin.getPlatformHandle().getPlayersServerName(player);
                            var onLimbo = currentServer != null
                                    && plugin.getConfiguration().get(ConfigurationKeys.LIMBO).contains(currentServer);
                            if (onLimbo) {
                                imageProjector.project(data.qr(), player);
                                plugin.getLogger().debug("2FA QR projected for "
                                        + plugin.getPlatformHandle().getUsernameForPlayer(player));
                            } else {
                                plugin.getLogger().debug("Skipping 2FA QR projection for "
                                        + plugin.getPlatformHandle().getUsernameForPlayer(player)
                                        + ": player is no longer on a limbo server (current=" + currentServer + ")");
                            }
                        } catch (Throwable throwable) {
                            // QR delivery must never tear down the player's login
                            // connection. The manual secret/URI remains usable.
                            plugin.getLogger().debug("2FA QR projection failed for "
                                    + plugin.getPlatformHandle().getUsernameForPlayer(player), throwable);
                        }
                    }
                }, plugin.getConfiguration().get(ConfigurationKeys.TOTP_DELAY)), player);
            });
        });
    }

    /**
     * Builds the manual setup message as compact copy buttons: the
     * {@code %secret%} and {@code %uri%} placeholders in the configured text
     * become {@code [COPY SECRET]} / {@code [COPY URI]} buttons that copy the
     * real values to the clipboard, with the full value shown on hover. This
     * keeps the chat tidy (long secrets and URIs no longer wrap) without
     * injecting values into the MiniMessage source, so the message stays
     * fully configurable. Replacement components inherit the style of the
     * text they replace.
     */
    private Component clickableManualInfo(String secret, String uri) {
        Component message = getMessage("totp-manual-info");
        message = message.replaceText(builder -> builder
                .matchLiteral("%secret%")
                .replacement(Component.text("[COPY SECRET]")
                        .clickEvent(ClickEvent.copyToClipboard(secret))
                        .hoverEvent(HoverEvent.showText(Component.text(secret + " — click to copy")))));
        var uriComponent = uri == null
                ? Component.text("unavailable")
                : Component.text("[COPY URI]")
                        .clickEvent(ClickEvent.copyToClipboard(uri))
                        .hoverEvent(HoverEvent.showText(Component.text(uri + " — click to copy")));
        return message.replaceText(builder -> builder
                .matchLiteral("%uri%")
                .replacement(uriComponent));
    }
}
