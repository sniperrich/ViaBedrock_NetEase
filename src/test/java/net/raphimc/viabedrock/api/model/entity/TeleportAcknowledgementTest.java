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
package net.raphimc.viabedrock.api.model.entity;

import net.raphimc.viabedrock.protocol.model.Position3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TeleportAcknowledgementTest {

    @Test
    void unpairedTeleportConfirmsExactTargetWithNullVelocity() {
        final TeleportAcknowledgement ack = new TeleportAcknowledgement();
        final Position3f target = new Position3f(1.731F, 71.016F, 2.642F);

        ack.expect(7, target, false);
        assertFalse(ack.confirm(8));
        assertTrue(ack.confirm(7));

        final ClientPlayerEntity.AuthInputMovement confirmed = ack.take();
        assertNotNull(confirmed);
        assertEquals(target, confirmed.position());
        assertNull(confirmed.velocity());
        assertFalse(confirmed.onGround());
        assertNull(ack.take());
    }

    @Test
    void pairsSetEntityMotionArrivingAfterMovePlayerInSameBatch() {
        final TeleportAcknowledgement ack = new TeleportAcknowledgement();
        final Object batch = new Object();
        final Position3f target = new Position3f(1.731F, 71.016F, 2.642F);
        final Position3f velocity = new Position3f(-0.0844F, 0.3095F, -0.1140F);

        ack.expect(11, target, false);
        assertNull(ack.expectCorrectionMotion(batch, 0L));
        ack.recordMotion(batch, 0L, velocity);
        assertTrue(ack.confirm(11));

        final ClientPlayerEntity.AuthInputMovement confirmed = ack.take();
        assertNotNull(confirmed);
        assertEquals(target, confirmed.position());
        assertEquals(velocity, confirmed.velocity());
    }

    @Test
    void pairsSetEntityMotionArrivingBeforeMovePlayerInSameBatch() {
        final TeleportAcknowledgement ack = new TeleportAcknowledgement();
        final Object batch = new Object();
        final Position3f target = new Position3f(1.731F, 71.016F, 2.642F);
        final Position3f velocity = new Position3f(-0.0844F, 0.3095F, -0.1140F);

        ack.recordMotion(batch, 42L, velocity);
        assertEquals(velocity, ack.peekBatchMotion(batch, 42L));
        ack.expect(12, target, true);
        assertEquals(velocity, ack.expectCorrectionMotion(batch, 42L));
        assertTrue(ack.confirm(12));

        final ClientPlayerEntity.AuthInputMovement confirmed = ack.take();
        assertNotNull(confirmed);
        assertEquals(target, confirmed.position());
        assertEquals(velocity, confirmed.velocity());
        assertTrue(confirmed.onGround());
    }

    @Test
    void ignoresAmbiguousOrDifferentBatchMotionsAndClearsState() {
        final TeleportAcknowledgement ack = new TeleportAcknowledgement();
        final Object batchA = new Object();
        final Object batchB = new Object();
        final Position3f target = new Position3f(1F, 2F, 3F);

        ack.expect(13, target, false);
        ack.expectCorrectionMotion(batchA, 0L);
        ack.recordMotion(batchB, 0L, new Position3f(1F, 1F, 1F));
        assertTrue(ack.confirm(13));
        assertNull(ack.take().velocity());

        ack.expect(14, target, false);
        ack.expectCorrectionMotion(batchB, 0L);
        ack.recordMotion(batchB, 0L, new Position3f(1F, 1F, 1F));
        ack.recordMotion(batchB, 0L, new Position3f(2F, 2F, 2F));
        assertTrue(ack.confirm(14));
        assertNull(ack.take().velocity());

        ack.expect(15, target, false);
        ack.clear();
        assertFalse(ack.confirm(15));
        assertNull(ack.take());
    }

}
