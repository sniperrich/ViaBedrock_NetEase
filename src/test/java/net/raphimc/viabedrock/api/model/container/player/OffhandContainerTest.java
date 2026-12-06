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
package net.raphimc.viabedrock.api.model.container.player;

import net.raphimc.viabedrock.protocol.model.BedrockItem;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OffhandContainerTest {

    @Test
    void skipsRedundantOffhandEquipmentUpdatesForUnchangedOrEmptySlots() {
        final BedrockItem apple1 = new BedrockItem(260, (short) 0, (byte) 1);
        final BedrockItem apple1Copy = new BedrockItem(260, (short) 0, (byte) 1);
        final BedrockItem apple2 = new BedrockItem(260, (short) 0, (byte) 2);
        final BedrockItem shield = new BedrockItem(355, (short) 0, (byte) 1);

        assertFalse(OffhandContainer.shouldSendOffhandEquipmentUpdate(BedrockItem.empty(), BedrockItem.empty()));
        assertFalse(OffhandContainer.shouldSendOffhandEquipmentUpdate(null, BedrockItem.empty()));
        assertFalse(OffhandContainer.shouldSendOffhandEquipmentUpdate(apple1, apple1Copy));

        assertTrue(OffhandContainer.shouldSendOffhandEquipmentUpdate(BedrockItem.empty(), apple1));
        assertTrue(OffhandContainer.shouldSendOffhandEquipmentUpdate(apple1, BedrockItem.empty()));
        assertTrue(OffhandContainer.shouldSendOffhandEquipmentUpdate(apple1, apple2));
        assertTrue(OffhandContainer.shouldSendOffhandEquipmentUpdate(apple1, shield));
    }

}
