/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package xyz.kyngs.librelogin.velocity;

import com.velocitypowered.api.proxy.ConnectionRequestBuilder;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VelocityPlatformHandleTransferTest {

    private static ConnectionRequestBuilder.Result resultOf(ConnectionRequestBuilder.Status status,
                                                            Component reason) {
        return new ConnectionRequestBuilder.Result() {
            @Override
            public ConnectionRequestBuilder.Status getStatus() {
                return status;
            }

            @Override
            public Optional<Component> getReasonComponent() {
                return Optional.ofNullable(reason);
            }

            @Override
            public RegisteredServer getAttemptedConnection() {
                return null;
            }
        };
    }

    @Test
    void successHasNoFailure() {
        assertNull(VelocityPlatformHandle.transferFailure(
                resultOf(ConnectionRequestBuilder.Status.SUCCESS, null)));
    }

    @Test
    void alreadyConnectedIsNotAFailedMove() {
        // Shared limbo/lobby backends: the 2FA transfer targets the server the
        // player already stands on. Velocity reports ALREADY_CONNECTED, which
        // isSuccessful() alone would wrongly report as a failure.
        assertNull(VelocityPlatformHandle.transferFailure(
                resultOf(ConnectionRequestBuilder.Status.ALREADY_CONNECTED, null)));
    }

    @Test
    void genuineFailuresStillReport() {
        var failure = VelocityPlatformHandle.transferFailure(
                resultOf(ConnectionRequestBuilder.Status.SERVER_DISCONNECTED, Component.text("server full")));
        assertNotNull(failure);
        assertTrue(failure.getMessage().contains("server full"));

        var reasonless = VelocityPlatformHandle.transferFailure(
                resultOf(ConnectionRequestBuilder.Status.CONNECTION_CANCELLED, null));
        assertNotNull(reasonless);
    }
}
