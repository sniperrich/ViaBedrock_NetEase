/*
 * This file is part of ViaBedrock - https://github.com/RaphiMC/ViaBedrock
 * Copyright (C) 2023-2026 RK_01/RaphiMC and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package net.raphimc.viabedrock.protocol.packet;

import net.raphimc.viabedrock.protocol.data.ProtocolConstants;
import net.raphimc.viabedrock.protocol.model.Position3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClientPlayerPacketsAuthInputVelocityTest {

    @Test
    void matchesBoarGroundAndAirFinalizeMovementWithoutExtraHorizontalDrag() {
        // Knockback off ground (prevOnGround=true -> 0.6 * 0.91 = 0.546; y -> (dy - 0.08) * 0.98)
        final Position3f offGround = ClientPlayerPackets.authInputVelocity(
                new Position3f(-0.1546F, 0.3958F, -0.2088F),
                false, false, false, true, null, false, ProtocolConstants.PLAYER_GRAVITY);
        assertEquals(-0.0844F, offGround.x(), 1.0E-4F);
        assertEquals(0.3095F, offGround.y(), 1.0E-4F);
        assertEquals(-0.1140F, offGround.z(), 1.0E-4F);

        // Midair tick (prevOnGround=false -> 1.0 * 0.91 = 0.91, NO extra * 0.98 on X/Z)
        final Position3f midair = ClientPlayerPackets.authInputVelocity(
                new Position3f(-0.8143F, 0.2467F, 0.3558F),
                false, false, false, false, null, false, ProtocolConstants.PLAYER_GRAVITY);
        assertEquals(-0.8143F * 0.91F, midair.x(), 1.0E-5F);
        assertEquals((0.2467F - 0.08F) * 0.98F, midair.y(), 1.0E-5F);
        assertEquals(0.3558F * 0.91F, midair.z(), 1.0E-5F);
    }

    @Test
    void matchesBoarLevitationSlowFallingFlyingAndNoAi() {
        final Position3f levitation = ClientPlayerPackets.authInputVelocity(
                new Position3f(0F, 0.1F, 0F),
                false, false, false, false, 1, false, ProtocolConstants.PLAYER_GRAVITY);
        // (0.1 + (0.05 * 2 - 0.1) * 0.2) * 0.98 = 0.098
        assertEquals(0.098F, levitation.y(), 1.0E-5F);

        final Position3f slowFall = ClientPlayerPackets.authInputVelocity(
                new Position3f(0F, -0.05F, 0F),
                false, false, false, false, null, true, ProtocolConstants.PLAYER_GRAVITY);
        assertEquals((-0.05F - 0.01F) * 0.98F, slowFall.y(), 1.0E-5F);

        final Position3f flying = ClientPlayerPackets.authInputVelocity(
                new Position3f(0.2F, -0.2409F, -0.1F),
                false, false, true, false, null, false, ProtocolConstants.PLAYER_GRAVITY);
        assertEquals(0.2F * 0.91F, flying.x(), 1.0E-5F);
        assertEquals(-0.2409F * 0.6F, flying.y(), 1.0E-5F);
        assertEquals(-0.1F * 0.91F, flying.z(), 1.0E-5F);

        final Position3f immobile = ClientPlayerPackets.authInputVelocity(
                new Position3f(1F, 1F, 1F),
                true, false, false, true, null, false, ProtocolConstants.PLAYER_GRAVITY);
        assertEquals(Position3f.ZERO, immobile);
    }

}
