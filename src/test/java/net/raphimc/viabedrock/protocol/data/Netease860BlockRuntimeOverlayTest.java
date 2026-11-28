/*
 * This file is part of ViaBedrock - https://github.com/RaphiMC/ViaBedrock
 * Copyright (C) 2023-2026 RK_01/RaphiMC and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package net.raphimc.viabedrock.protocol.data;

import com.viaversion.nbt.tag.CompoundTag;
import com.viaversion.viaversion.libs.gson.JsonParser;
import net.raphimc.viabedrock.api.model.BedrockBlockState;
import net.raphimc.viabedrock.api.util.BlockStateHasher;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Netease860BlockRuntimeOverlayTest {

    @Test
    void overlayOnlyAppliesToThe860SequentialPalette() {
        assertTrue(Netease860BlockRuntimeOverlay.applies(true, 860, false));
        assertFalse(Netease860BlockRuntimeOverlay.applies(true, 860, true));
        assertFalse(Netease860BlockRuntimeOverlay.applies(false, 860, false));
        assertFalse(Netease860BlockRuntimeOverlay.applies(true, 898, false));
        assertFalse(Netease860BlockRuntimeOverlay.applies(true, 0, false));
    }

    @Test
    void bundledMot860OverlayMapsHashedIdsAndAddsMicroBlock() throws Exception {
        final Netease860BlockRuntimeOverlay overlay = readOverlay();
        assertFalse(overlay.isEmpty());
        assertEquals(15829, overlay.hashedToSequential().size());
        assertEquals(1, overlay.extraStates().size());
        assertEquals("minecraft:micro_block", overlay.extraStates().getFirst().name());
        assertEquals(3211, overlay.extraStates().getFirst().runtimeId());
        assertEquals(3211, overlay.sequentialRuntimeId(overlay.extraStates().getFirst().networkId()));
        assertTrue(overlay.nextCustomSequentialId() > 3211);
        assertEquals(-1, overlay.sequentialRuntimeId(0x7fffffff));
    }

    @Test
    void sequential898JoinMatchesTheLegacyRelayWithBothAnnouncedCustomBlocks() throws Exception {
        assertTrue(Netease860BlockRuntimeOverlay.usesInsertedCustomStates(true, 898, false));
        assertFalse(Netease860BlockRuntimeOverlay.usesInsertedCustomStates(true, 898, true));
        assertFalse(Netease860BlockRuntimeOverlay.usesInsertedCustomStates(true, 860, false));
        assertFalse(Netease860BlockRuntimeOverlay.usesInsertedCustomStates(false, 898, false));

        final BedrockBlockState roadlamp = state("heypixel:roadlamp_on", new CompoundTag());
        final BedrockBlockState streetlight = state("heypixel:streetlight_on", new CompoundTag());
        final Netease860BlockRuntimeOverlay.DynamicRuntimeIds ids = readOverlay().withInsertedCustomStates(List.of(roadlamp, streetlight));
        final CompoundTag water = new CompoundTag();
        water.putInt("liquid_depth", 0);

        assertEquals(12516, ids.runtimeId(state("minecraft:air", new CompoundTag())));
        assertEquals(9254, ids.runtimeId(state("minecraft:water", water)));
        assertEquals(2532, ids.runtimeId(state("minecraft:stone", new CompoundTag())));
        assertEquals(11048, ids.runtimeId(state("minecraft:grass_block", new CompoundTag())));
        assertEquals(15765, ids.runtimeId(state("minecraft:iron_block", new CompoundTag())));
        assertEquals(6711, ids.runtimeId(roadlamp));
        assertEquals(14981, ids.runtimeId(streetlight));
        assertEquals(-1, ids.runtimeId(state("minecraft:cinnabar", new CompoundTag())));
    }

    private static BedrockBlockState state(final String name, final CompoundTag states) {
        final CompoundTag tag = new CompoundTag();
        tag.putString("name", name);
        tag.put("states", states);
        tag.putInt("network_id", BlockStateHasher.hash(tag));
        return BedrockBlockState.fromNbt(tag);
    }

    private Netease860BlockRuntimeOverlay readOverlay() throws Exception {
        try (InputStreamReader reader = new InputStreamReader(
                Objects.requireNonNull(getClass().getClassLoader().getResourceAsStream(
                        "assets/viabedrock/data/bedrock/netease_860_block_runtime_ids.json")),
                StandardCharsets.UTF_8)) {
            return Netease860BlockRuntimeOverlay.parse(JsonParser.parseReader(reader).getAsJsonObject());
        }
    }
}
