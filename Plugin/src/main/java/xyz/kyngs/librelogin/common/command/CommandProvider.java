/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package xyz.kyngs.librelogin.common.command;

import co.aikar.commands.CommandIssuer;
import co.aikar.commands.CommandManager;
import co.aikar.commands.MessageKeys;
import co.aikar.commands.RegisteredCommand;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import xyz.kyngs.librelogin.api.database.User;
import xyz.kyngs.librelogin.common.AuthenticHandler;
import xyz.kyngs.librelogin.common.AuthenticLibreLogin;
import xyz.kyngs.librelogin.common.command.commands.ChangePasswordCommand;
import xyz.kyngs.librelogin.common.command.commands.authorization.LoginCommand;
import xyz.kyngs.librelogin.common.command.commands.authorization.RegisterCommand;
import xyz.kyngs.librelogin.common.command.commands.mail.ConfirmPasswordReset;
import xyz.kyngs.librelogin.common.command.commands.mail.ResetPasswordViaEMailCommand;
import xyz.kyngs.librelogin.common.command.commands.mail.SetEMailCommand;
import xyz.kyngs.librelogin.common.command.commands.mail.VerifyEMailCommand;
import xyz.kyngs.librelogin.common.command.commands.premium.PremiumConfirmCommand;
import xyz.kyngs.librelogin.common.command.commands.premium.PremiumDisableCommand;
import xyz.kyngs.librelogin.common.command.commands.premium.PremiumEnableCommand;
import xyz.kyngs.librelogin.common.command.commands.staff.LibreLoginCommand;
import xyz.kyngs.librelogin.common.command.commands.tfa.TwoFactorAuthCommand;
import xyz.kyngs.librelogin.common.command.commands.tfa.TwoFactorConfirmCommand;
import xyz.kyngs.librelogin.common.config.ConfigurationKeys;
import xyz.kyngs.librelogin.common.util.CommandLineUtil;
import xyz.kyngs.librelogin.common.util.RateLimiter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

public class CommandProvider<P, S> extends AuthenticHandler<P, S> {

    public static final LegacyComponentSerializer ACF_SERIALIZER = LegacyComponentSerializer.legacySection();

    /**
     * Name of the ACF replacement used by {@code @CommandAlias("%login-aliases")}.
     */
    private static final String LOGIN_ALIASES_REPLACEMENT = "login-aliases";

    private final CommandManager<?, ?, ?, ?, ?, ?> manager;
    private final RateLimiter<UUID> limiter;
    private final Cache<UUID, Object> confirmCache;

    public CommandProvider(AuthenticLibreLogin<P, S> plugin) {
        super(plugin);

        limiter = new RateLimiter<>(1, TimeUnit.SECONDS);

        manager = plugin.provideManager();

        injectMessages();

        var contexts = manager.getCommandContexts();

        contexts.registerIssuerAwareContext(Audience.class, context -> {
            if (limiter.tryAndLimit(context.getIssuer().getUniqueId()))
                throw new xyz.kyngs.librelogin.common.command.InvalidCommandArgument(plugin.getMessages().getMessage("error-throttle"));
            return plugin.getAudienceFromIssuer(context.getIssuer());
        });

        // Thanks type erasure
        contexts.registerIssuerAwareContext(Object.class, context -> {
            var player = plugin.getPlayerFromIssuer(context.getIssuer());

            if (player == null)
                throw new co.aikar.commands.InvalidCommandArgument(MessageKeys.NOT_ALLOWED_ON_CONSOLE, false);

            return player;
        });

        contexts.registerIssuerAwareContext(UUID.class, context -> {
            var player = plugin.getPlayerFromIssuer(context.getIssuer());

            if (player == null)
                throw new co.aikar.commands.InvalidCommandArgument(MessageKeys.NOT_ALLOWED_ON_CONSOLE, false);

            return plugin.getPlatformHandle().getUUIDForPlayer(player);
        });

        manager.setDefaultExceptionHandler((command, registeredCommand, sender, args, t) -> {
            if (!(t instanceof xyz.kyngs.librelogin.common.command.InvalidCommandArgument ourEx)) {
                var logger = plugin.getLogger();

                logger.error("An unexpected exception occurred while performing command", t);

                return false;
            }

            plugin.getAudienceFromIssuer(sender).sendMessage(ourEx.getUserFuckUp());

            return true;
        }, false);

        confirmCache = Caffeine.newBuilder()
                .expireAfterWrite(5, TimeUnit.MINUTES)
                .build();

        // /log is an optional alias of /login. Some servers run another plugin or
        // mod that also owns /log, so let owners turn the alias off. ACF resolves
        // the alias from this replacement while registering the command below.
        manager.getCommandReplacements().addReplacement(
                LOGIN_ALIASES_REPLACEMENT,
                CommandLineUtil.loginAliases(plugin.getConfiguration().get(ConfigurationKeys.LOGIN_LOG_ALIAS))
        );

        manager.getCommandCompletions().registerCompletion("librelogin-help-pages", context ->
                IntStream.rangeClosed(1, CommandHelpMenu.pageCount(getHelpEntries(context.getIssuer()).size()))
                        .mapToObj(Integer::toString).toList());

        manager.registerCommand(new LoginCommand<>(plugin));
        manager.registerCommand(new RegisterCommand<>(plugin));
        manager.registerCommand(new PremiumEnableCommand<>(plugin));
        manager.registerCommand(new PremiumConfirmCommand<>(plugin));
        manager.registerCommand(new PremiumDisableCommand<>(plugin));
        manager.registerCommand(new ChangePasswordCommand<>(plugin));
        manager.registerCommand(new LibreLoginCommand<>(plugin));

        if (plugin.getTOTPProvider() != null) {
            manager.registerCommand(new TwoFactorAuthCommand<>(plugin));
            manager.registerCommand(new TwoFactorConfirmCommand<>(plugin));
        }

        if (plugin.getEmailHandler() != null) {
            manager.registerCommand(new SetEMailCommand<>(plugin));
            manager.registerCommand(new VerifyEMailCommand<>(plugin));
            manager.registerCommand(new ResetPasswordViaEMailCommand<>(plugin));
            manager.registerCommand(new ConfirmPasswordReset<>(plugin));
        }

    }

    public List<CommandHelpMenu.Entry> getHelpEntries(CommandIssuer issuer) {
        var roots = manager.getRegisteredRootCommands();
        var commands = new TreeMap<String, RegisteredCommand<?>>();
        for (var root : roots) {
            for (RegisteredCommand<?> command : root.getSubCommands().values()) {
                String name = command.getCommand().trim();
                // The default help handler is also registered as "librelogin help".
                if (!command.isPrivate() && !name.equals("librelogin")) {
                    commands.putIfAbsent(name, command);
                }
            }
        }

        var entries = new ArrayList<CommandHelpMenu.Entry>();
        commands.forEach((name, command) -> {
            String path = "/" + name;
            String suffix = command.getPrefSubCommand().isBlank() ? "" : " " + command.getPrefSubCommand();
            var aliases = new ArrayList<>(roots.stream()
                    .filter(root -> root.getSubCommands().containsValue(command))
                    .map(root -> "/" + root.getCommandName() + suffix)
                    .filter(alias -> !alias.equals(path))
                    .distinct().sorted().toList());
            if (name.equals("librelogin help")) aliases.add("/librelogin");
            entries.add(new CommandHelpMenu.Entry(path,
                    twoFactorHint(issuer, manager.getLocales().replaceI18NStrings(command.getSyntaxText(issuer))),
                    manager.getLocales().replaceI18NStrings(command.getHelpText()),
                    aliases, command.getRequiredPermissions()));
        });
        return CommandHelpMenu.visibleEntries(entries, permission -> manager.hasPermission(issuer, permission));
    }

    /**
     * Expands the {@code %2fa%} marker in command syntax strings (see
     * {@link Command#hasTwoFactorEnabled}) so the help menu does not advertise
     * {@code [2fa_code]} to accounts without two factor.
     */
    private String twoFactorHint(CommandIssuer issuer, String syntax) {
        if (!syntax.contains("%2fa%")) return syntax;
        return syntax.replace("%2fa%", Command.hasTwoFactorEnabled(plugin, issuer) ? Command.TWO_FACTOR_SYNTAX_HINT : "");
    }

    public void registerConfirm(UUID uuid) {
        confirmCache.put(uuid, new Object());
    }

    public void onConfirm(P player, Audience audience, User user) {
        if (confirmCache.asMap().remove(user.getUuid()) == null)
            throw new InvalidCommandArgument(plugin.getMessages().getMessage("error-no-confirm"));

        audience.sendMessage(plugin.getMessages().getMessage("info-enabling"));

        LibreLoginCommand.enablePremium(player, user, plugin, true);

        plugin.getDatabaseProvider().updateUser(user);

        platformHandle.kick(player, plugin.getMessages().getMessage("kick-premium-info-enabled"));

    }

    public TextComponent getMessage(String key) {
        return plugin.getMessages().getMessage(key);
    }

    private String getMessageAsString(String key) {
        return ACF_SERIALIZER.serialize(getMessage(key));
    }

    public RateLimiter<UUID> getLimiter() {
        return limiter;
    }

    public void injectMessages() {
        var locales = manager.getLocales();
        var localeMap = new HashMap<String, String>();

        localeMap.put("acf-core.permission_denied", getMessageAsString("error-no-permission"));
        localeMap.put("acf-core.permission_denied_parameter", getMessageAsString("error-no-permission"));
        localeMap.put("acf-core.invalid_syntax", getMessageAsString("error-invalid-syntax"));
        localeMap.put("acf-core.unknown_command", getMessageAsString("error-unknown-command"));

        plugin.getMessages().getMessages().forEach((key, value) -> {
            if (key.startsWith("syntax")) {
                localeMap.put(key, ACF_SERIALIZER.serialize(value));
            } else if (key.startsWith("autocomplete")) {
                var serialized = ACF_SERIALIZER.serialize(value);
                manager.getCommandReplacements().addReplacement(key, serialized.isBlank() ? serialized : serialized + " @nothing");
            }
        });

        locales.addMessageStrings(locales.getDefaultLocale(), localeMap);
    }

}
