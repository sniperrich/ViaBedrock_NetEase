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

final class TeleportAcknowledgement {

    private int pendingId;
    private Position3f pendingPosition;
    private boolean pendingOnGround;
    private Object lastCorrectionBatch;
    private Object correctionBatch;
    private long correctionTick;
    private Position3f correctionVelocity;
    private Object motionBatch;
    private long motionTick;
    private Position3f batchVelocity;
    private ClientPlayerEntity.AuthInputMovement acknowledged;

    void expect(final int id, final Position3f position, final boolean onGround) {
        this.pendingId = id;
        this.pendingPosition = position;
        this.pendingOnGround = onGround;
        this.correctionBatch = null;
        this.correctionVelocity = null;
        this.acknowledged = null;
    }

    Position3f peekBatchMotion(final Object batch, final long tick) {
        if (batch == null || batch == this.lastCorrectionBatch) {
            return null;
        }
        return batch == this.motionBatch && tick == this.motionTick ? this.batchVelocity : null;
    }

    Position3f expectCorrectionMotion(final Object batch, final long tick) {
        // 同一批次内如果有多次修正，单条 SetEntityMotion 不能重复配对给多次传送。
        if (batch == null || batch == this.lastCorrectionBatch) {
            return null;
        }
        this.lastCorrectionBatch = batch;
        this.correctionBatch = batch;
        this.correctionTick = tick;
        this.correctionVelocity = batch == this.motionBatch && tick == this.motionTick ? this.batchVelocity : null;
        return this.correctionVelocity;
    }

    void recordMotion(final Object batch, final long tick, final Position3f velocity) {
        if (batch == null) {
            return;
        }
        // 同一批次内多条 SetEntityMotion 语义存在歧义，不强行配对。
        this.batchVelocity = this.motionBatch == batch ? null : velocity;
        this.motionBatch = batch;
        this.motionTick = tick;
        if (this.correctionBatch == batch) {
            this.correctionVelocity = this.correctionTick == tick ? this.batchVelocity : null;
        }
    }

    boolean confirm(final int id) {
        if (this.pendingPosition == null || id != this.pendingId) {
            return false;
        }
        this.acknowledged = new ClientPlayerEntity.AuthInputMovement(
                this.pendingPosition,
                this.correctionVelocity,
                this.pendingOnGround);
        this.pendingPosition = null;
        return true;
    }

    ClientPlayerEntity.AuthInputMovement take() {
        final ClientPlayerEntity.AuthInputMovement movement = this.acknowledged;
        this.acknowledged = null;
        return movement;
    }

    void clear() {
        this.pendingPosition = null;
        this.pendingOnGround = false;
        this.lastCorrectionBatch = null;
        this.correctionBatch = null;
        this.correctionVelocity = null;
        this.motionBatch = null;
        this.batchVelocity = null;
        this.acknowledged = null;
    }

}
