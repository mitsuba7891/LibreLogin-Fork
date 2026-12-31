/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package xyz.kyngs.librelogin.common.command;

import co.aikar.commands.BaseCommand;
import co.aikar.commands.CommandIssuer;
import co.aikar.commands.MessageKeys;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.TextComponent;
import xyz.kyngs.librelogin.api.Logger;
import xyz.kyngs.librelogin.api.configuration.Messages;
import xyz.kyngs.librelogin.api.database.ReadWriteDatabaseProvider;
import xyz.kyngs.librelogin.api.database.User;
import xyz.kyngs.librelogin.api.event.events.WrongPasswordEvent.AuthenticationSource;
import xyz.kyngs.librelogin.common.AuthenticLibreLogin;
import xyz.kyngs.librelogin.common.authorization.AuthenticAuthorizationProvider;
import xyz.kyngs.librelogin.common.event.events.AuthenticWrongPasswordEvent;
import xyz.kyngs.librelogin.common.security.PasswordService;
import xyz.kyngs.librelogin.common.util.GeneralUtil;

import java.util.concurrent.CompletionStage;

public class Command<P> extends BaseCommand {

    protected final AuthenticLibreLogin<P, ?> plugin;

    public Command(AuthenticLibreLogin<P, ?> plugin) {
        this.plugin = plugin;
    }

    protected ReadWriteDatabaseProvider getDatabaseProvider() {
        return plugin.getDatabaseProvider();
    }

    protected Logger getLogger() {
        return plugin.getLogger();
    }

    protected Messages getMessages() {
        return plugin.getMessages();
    }

    protected TextComponent getMessage(String key, String... replacements) {
        return getMessages().getMessage(key, replacements);
    }

    /**
     * Text appended in place of the {@code %2fa%} syntax marker when the
     * account has two factor enabled (see {@link #hasTwoFactorEnabled}).
     */
    public static final String TWO_FACTOR_SYNTAX_HINT = " [2fa_code]";

    /**
     * Whether the player behind {@code issuer} currently has a TOTP secret.
     * Used to hide the {@code [2fa_code]} usage hints from accounts without
     * two factor, so they are not told to pass a code they never set up.
     * Console senders and unknown players simply get {@code false}; the user
     * session is already loaded by the time commands run, so this does not
     * hit the database.
     */
    public static <P> boolean hasTwoFactorEnabled(AuthenticLibreLogin<P, ?> plugin, CommandIssuer issuer) {
        var player = plugin.getPlayerFromIssuer(issuer);
        if (player == null) return false;

        var uuid = plugin.getPlatformHandle().getUUIDForPlayer(player);
        var user = plugin.getUserSessionService().findActiveOrLoad(uuid);
        return user != null && user.getSecret() != null;
    }

    protected AuthenticAuthorizationProvider<P, ?> getAuthorizationProvider() {
        return plugin.getAuthorizationProvider();
    }

    protected void checkAuthorized(P player) {
        if (!getAuthorizationProvider().isAuthorized(player)) {
            throw new InvalidCommandArgument(getMessage("error-not-authorized"));
        }
    }

    public CompletionStage<Void> runAsync(Runnable runnable) {
        return GeneralUtil.runAsync(runnable);
    }

    protected User getUser(P player) {
        if (player == null)
            throw new co.aikar.commands.InvalidCommandArgument(MessageKeys.NOT_ALLOWED_ON_CONSOLE, false);

        var uuid = plugin.getPlatformHandle().getUUIDForPlayer(player);

        if (plugin.fromFloodgate(uuid)) throw new InvalidCommandArgument(getMessage("error-from-floodgate"));

        return plugin.getUserSessionService().findActiveOrLoad(uuid);
    }

    protected void setPassword(Audience sender, User user, String password, String messageKey) {
        if (!plugin.validPassword(password))
            throw new InvalidCommandArgument(getMessage("error-forbidden-password"));

        sender.sendMessage(getMessage(messageKey));

        var hash = plugin.getPasswordService().createHash(password);

        if (hash == null) {
            throw new InvalidCommandArgument(getMessage("error-password-too-long"));
        }

        user.setHashedPassword(hash);
    }

    protected PasswordService.VerificationResult requirePassword(User user, P player, String candidate, AuthenticationSource source) {
        var result = plugin.getPasswordService().verify(user, candidate);
        if (result == PasswordService.VerificationResult.CORRUPTED) {
            throw new InvalidCommandArgument(getMessage("error-password-corrupted"));
        }
        if (result.isValid()) {
            return result;
        }

        plugin.getEventProvider().unsafeFire(
                plugin.getEventTypes().wrongPassword,
                new AuthenticWrongPasswordEvent<>(user, player, plugin, source)
        );
        throw new InvalidCommandArgument(getMessage("error-password-wrong"));
    }

}
