/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package xyz.kyngs.librelogin.velocity.integration.packetevents;

import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PacketEventsProtocolSupportTest {
    @Test
    void supportsTheRequestedProtocolRange() {
        assertTrue(PacketEventsProtocolSupport.supports(393)); // 1.13
        assertTrue(PacketEventsProtocolSupport.supports(768)); // 1.21.2/1.21.3
        assertTrue(PacketEventsProtocolSupport.supports(769)); // 1.21.4
        assertTrue(PacketEventsProtocolSupport.supports(777)); // 26.3
        assertTrue(PacketEventsProtocolSupport.supports(778)); // 26.4
    }

    @Test
    void rejectsProtocolsOutsideTheSupportedPacketEventsRange() {
        assertFalse(PacketEventsProtocolSupport.supports(392));
        assertFalse(PacketEventsProtocolSupport.supports(779));
    }

    @Test
    void upperBoundMatchesTheMinecraft264Protocol() {
        // The compile-time API here is 2.14.0, which predates 26.4; the bound
        // is the protocol number itself, verified against PacketEvents 2.15+.
        assertEquals(778, PacketEventsProtocolSupport.MAX_SUPPORTED_PROTOCOL);
    }

    @Test
    void libraryWithout264MappingsIsNotTreatedAsCompatible() {
        // This test runs against the pinned 2.14.0 API, whose latest known
        // client is 26.3. It must not advertise the 26.4 line as supported.
        assertEquals(777, ClientVersion.getLatest().getProtocolVersion());
        assertFalse(PacketEventsImageProjector.compatible());
    }

    @Test
    void olderPacketEventsCannotAdvertiseUnknownProtocolsAs264() {
        assertFalse(PacketEventsProtocolSupport.hasRequiredMappings(777));
        assertFalse(PacketEventsProtocolSupport.hasRequiredMappings(776));
        assertFalse(PacketEventsProtocolSupport.hasRequiredMappings(-1));
        assertTrue(PacketEventsProtocolSupport.hasRequiredMappings(778));
    }

    @Test
    void missingIntegrationNoticeExplainsManual2faAndTheNewMinimumVersion() {
        String notice = PacketEventsImageProjector.MISSING_INTEGRATION_NOTICE;
        assertTrue(notice.contains("Manual 2FA setup remains available"));
        assertTrue(notice.contains("2.15.0+"));
        assertTrue(notice.contains("1.13-26.4"));
        assertTrue(notice.contains("totp.qr-enabled=false"));
        assertFalse(notice.contains("2FA image support is disabled"));
    }
}
