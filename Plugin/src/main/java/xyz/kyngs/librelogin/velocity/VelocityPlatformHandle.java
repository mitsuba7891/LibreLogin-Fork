/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package xyz.kyngs.librelogin.velocity;

import com.google.common.base.MoreObjects;
import com.velocitypowered.api.proxy.ConnectionRequestBuilder;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import xyz.kyngs.librelogin.api.PlatformHandle;
import xyz.kyngs.librelogin.api.server.ServerPing;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

public class VelocityPlatformHandle implements PlatformHandle<Player, RegisteredServer> {
    private final VelocityLibreLogin plugin;

    public VelocityPlatformHandle(VelocityLibreLogin plugin) {
        this.plugin = plugin;
    }

    @Override
    public Audience getAudienceForPlayer(Player player) {
        return player;
    }

    @Override
    public UUID getUUIDForPlayer(Player player) {
        return player.getUniqueId();
    }

    @Override
    public CompletableFuture<Throwable> movePlayer(Player player, RegisteredServer to) {
        return player.createConnectionRequest(to).connect().thenApply(VelocityPlatformHandle::transferFailure);
    }

    private static final MinecraftChannelIdentifier GUARD_CHANNEL =
            MinecraftChannelIdentifier.create("wheily", "auth_guard");
    private static final byte[] SPAWN_HINT = "tosp".getBytes(StandardCharsets.US_ASCII);

    /**
     * Tells the backend the player is on that a 2FA setup started, so plugins
     * like WheilyAuthGuard's LobbyGuard can teleport the player to the lobby
     * spawn (where the QR map is). The hint is a 4-byte payload on the guard
     * channel; backends without the listener simply drop it. Channel
     * registration is idempotent, so it is safe to do lazily here.
     */
    @Override
    public void notifyTwoFactorSetupStarted(Player player) {
        try {
            plugin.getServer().getChannelRegistrar().register(GUARD_CHANNEL);
            player.getCurrentServer().ifPresent(connection ->
                    connection.sendPluginMessage(GUARD_CHANNEL, SPAWN_HINT));
        } catch (Throwable throwable) {
            plugin.getLogger().debug("Could not send the 2FA spawn hint to the backend", throwable);
        }
    }

    /**
     * Converts a connection result into a failure, if there was one.
     * Velocity reports {@code ALREADY_CONNECTED}, not {@code SUCCESS}, when the
     * player is already on the requested backend, which is a normal outcome for
     * shared limbo/lobby configurations (for example a 2FA setup that moves the
     * player to the limbo they are standing in). The player is where they were
     * asked to be, so that result must not be treated as a failed move.
     */
    static Throwable transferFailure(ConnectionRequestBuilder.Result result) {
        if (result.isSuccessful() || result.getStatus() == ConnectionRequestBuilder.Status.ALREADY_CONNECTED) {
            return null;
        }
        var reason = result.getReasonComponent();
        return reason.map(component -> new RuntimeException(
                // content() alone only returns the root component's own text and
                // drops children; serialize the full component tree instead.
                "Failed to move player: " + PlainTextComponentSerializer.plainText().serialize(component)
        )).orElseGet(() -> new RuntimeException("Failed to move player"));
    }

    @Override
    public void kick(Player player, Component reason) {
        player.disconnect(reason);
    }

    @Override
    public RegisteredServer getServer(String name, boolean limbo) {
        Optional<RegisteredServer> serverOptional = plugin.getServer().getServer(name);
        if (serverOptional.isPresent())
            return serverOptional.get();
        // Limbo entries are regular proxy backends. No limbo server is created
        // dynamically: a Paper server must be registered in the
        // proxy configuration and listed under `limbo`.
        return null;
    }

    @Override
    public Class<RegisteredServer> getServerClass() {
        return RegisteredServer.class;
    }

    @Override
    public Class<Player> getPlayerClass() {
        return Player.class;
    }

    @Override
    public String getIP(Player player) {
        return player.getRemoteAddress().getAddress().getHostAddress();
    }

    @Override
    public ServerPing ping(RegisteredServer server) {
        try {
            var players = server.ping().get().getPlayers();

            return players.map(value -> new ServerPing(value.getMax() == -1 ? Integer.MAX_VALUE : value.getMax())).orElse(null);

        } catch (InterruptedException | ExecutionException e) {
            plugin.getLogger().debug("Failed to ping server " + e.getMessage());
            return null;
        }
    }

    @Override
    public Collection<RegisteredServer> getServers() {
        return plugin.getServer().getAllServers();
    }

    @Override
    public String getServerName(RegisteredServer server) {
        return server.getServerInfo().getName();
    }

    @Override
    public int getConnectedPlayers(RegisteredServer server) {
        return server.getPlayersConnected().size();
    }

    @Override
    public String getPlayersServerName(Player player) {
        var server = player.getCurrentServer();

        return server.map(serverConnection -> serverConnection.getServerInfo().getName()).orElse(null);
    }

    @Override
    public String getPlayersVirtualHost(Player player) {
        var virt = player.getVirtualHost().orElse(null);

        return virt == null ? null : virt.getHostName();
    }

    @Override
    public String getUsernameForPlayer(Player player) {
        return player.getUsername();
    }

    @Override
    public String getPlatformIdentifier() {
        return "velocity";
    }

    @Override
    public ProxyData getProxyData() {
        return new ProxyData(
                plugin.getServer().getVersion().toString(),
                getServers().stream().map(Object::toString).toList(),
                plugin.getServer().getPluginManager().getPlugins().stream().map(plugin ->
                        MoreObjects.toStringHelper(plugin.getInstance().orElse(null))
                                .add("desc", plugin.getDescription().toString())
                                .toString()
                ).toList(),
                plugin.getServerHandler().getLimboServers().stream().map(Object::toString).toList(),
                plugin.getServerHandler().getLobbyServers().values().stream().map(Object::toString).toList()
        );
    }
}
