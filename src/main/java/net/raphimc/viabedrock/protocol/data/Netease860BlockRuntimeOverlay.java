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
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package net.raphimc.viabedrock.protocol.data;

import com.viaversion.nbt.tag.CompoundTag;
import com.viaversion.viaversion.libs.fastutil.ints.Int2IntMap;
import com.viaversion.viaversion.libs.fastutil.ints.Int2IntOpenHashMap;
import com.viaversion.viaversion.libs.gson.JsonArray;
import com.viaversion.viaversion.libs.gson.JsonElement;
import com.viaversion.viaversion.libs.gson.JsonObject;
import net.raphimc.viabedrock.api.model.BedrockBlockState;
import net.raphimc.viabedrock.api.util.HashedPaletteComparator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * MOT {@code runtime_block_states_netease_860.dat} 的覆盖层。
 * <p>
 * 哈希型 {@code network_id} 与 ViaBedrock 的国际版调色板一致（对小端 {@code {name, states}} 做 FNV-1a）。
 * 顺序型 {@code runtimeId} 则不一致：MOT 在转储中给出它们，而 ViaBedrock 的顺序路径使用
 * 按名称哈希的顺序。{@code minecraft:micro_block} 只存在于 MOT 的转储中。
 */
public final class Netease860BlockRuntimeOverlay {

    /**
     * 旧网易协议使用固定顺序表，自定义状态从表尾追加。
     */
    public static boolean applies(final boolean emulateNetEase, final int protocol, final boolean hashedRuntimeBlockIds) {
        return !hashedRuntimeBlockIds
                && NetEaseWire.applies(emulateNetEase, protocol, NetEaseDeviation.SEQUENTIAL_BLOCK_PALETTE_OVERLAY);
    }

    public static boolean usesInsertedCustomStates(final boolean emulateNetEase, final int protocol,
                                                 final boolean hashedRuntimeBlockIds) {
        return emulateNetEase && protocol == NetEaseProtocolProfile.V1_21_130.protocolVersion() && !hashedRuntimeBlockIds;
    }

    public record ExtraState(String name, int networkId, int runtimeId) {
        public CompoundTag toBlockStateTag() {
            final CompoundTag tag = new CompoundTag();
            tag.putString("name", this.name);
            tag.put("states", new CompoundTag());
            tag.putInt("network_id", this.networkId);
            tag.putInt("version", 18168865);
            return tag;
        }

        public BedrockBlockState toBedrockBlockState() {
            return BedrockBlockState.fromNbt(this.toBlockStateTag());
        }
    }

    private final Int2IntMap hashedToSequential;
    private final List<ExtraState> extraStates;
    private final List<NameRun> vanillaNameOrder;

    private Netease860BlockRuntimeOverlay(final Int2IntMap hashedToSequential, final List<ExtraState> extraStates,
                                         final List<NameRun> vanillaNameOrder) {
        this.hashedToSequential = hashedToSequential;
        this.extraStates = extraStates;
        this.vanillaNameOrder = vanillaNameOrder;
    }

    public static Netease860BlockRuntimeOverlay empty() {
        final Int2IntMap map = new Int2IntOpenHashMap();
        map.defaultReturnValue(-1);
        return new Netease860BlockRuntimeOverlay(map, List.of(), List.of());
    }

    public static Netease860BlockRuntimeOverlay parse(final JsonObject json) {
        if (json == null) {
            return empty();
        }
        final Int2IntMap map = new Int2IntOpenHashMap();
        map.defaultReturnValue(-1);
        final JsonArray pairs = json.getAsJsonArray("hashedToSequential");
        if (pairs != null) {
            for (JsonElement entry : pairs) {
                final JsonArray pair = entry.getAsJsonArray();
                map.put(pair.get(0).getAsInt(), pair.get(1).getAsInt());
            }
        }
        final List<ExtraState> extras = new ArrayList<>();
        final JsonArray extraJson = json.getAsJsonArray("extraStates");
        if (extraJson != null) {
            for (JsonElement entry : extraJson) {
                final JsonObject object = entry.getAsJsonObject();
                extras.add(new ExtraState(
                        object.get("name").getAsString(),
                        object.get("network_id").getAsInt(),
                        object.get("runtimeId").getAsInt()
                ));
            }
        }
        final List<NameRun> nameOrder = new ArrayList<>();
        final JsonArray runs = json.getAsJsonArray("vanillaNameOrder");
        if (runs != null) {
            for (JsonElement entry : runs) {
                final JsonArray run = entry.getAsJsonArray();
                nameOrder.add(new NameRun(run.get(0).getAsString(), run.get(1).getAsInt()));
            }
        }
        return new Netease860BlockRuntimeOverlay(map, List.copyOf(extras), List.copyOf(nameOrder));
    }

    public Int2IntMap hashedToSequential() {
        return this.hashedToSequential;
    }

    public List<ExtraState> extraStates() {
        return this.extraStates;
    }

    public boolean isEmpty() {
        return this.hashedToSequential.isEmpty() && this.extraStates.isEmpty();
    }

    public int sequentialRuntimeId(final int hashedNetworkId) {
        return this.hashedToSequential.get(hashedNetworkId);
    }

    public int nextCustomSequentialId() {
        int next = 0;
        for (int value : this.hashedToSequential.values()) {
            if (value >= next) {
                next = value + 1;
            }
        }
        for (ExtraState extra : this.extraStates) {
            if (extra.runtimeId() >= next) {
                next = extra.runtimeId() + 1;
            }
        }
        return next;
    }

    public DynamicRuntimeIds withInsertedCustomStates(final List<BedrockBlockState> orderedCustomStates) {
        if (this.vanillaNameOrder.isEmpty()) {
            throw new IllegalStateException("Missing NetEase sequential block identifier order");
        }

        final int vanillaCount = this.nextCustomSequentialId();
        final int[] insertions = new int[vanillaCount + 1];
        final Map<BedrockBlockState, Integer> customIds = new HashMap<>();
        for (BedrockBlockState state : orderedCustomStates) {
            final int slot = this.findCustomInsertionPoint(state.namespacedIdentifier(), vanillaCount);
            customIds.put(state, slot + customIds.size());
            insertions[slot]++;
        }

        final int[] vanillaIds = new int[vanillaCount];
        int inserted = 0;
        for (int ordinal = 0; ordinal < vanillaCount; ordinal++) {
            inserted += insertions[ordinal];
            vanillaIds[ordinal] = ordinal + inserted;
        }
        return new DynamicRuntimeIds(vanillaIds, customIds);
    }

    private int findCustomInsertionPoint(final String name, final int vanillaCount) {
        int low = 0;
        int high = this.vanillaNameOrder.size();
        while (low < high) {
            final int mid = (low + high) >>> 1;
            if (HashedPaletteComparator.INSTANCE.compare(this.vanillaNameOrder.get(mid).identifier(), name) <= 0) {
                low = mid + 1;
            } else {
                high = mid;
            }
        }
        return low < this.vanillaNameOrder.size() ? this.vanillaNameOrder.get(low).firstRuntimeId() : vanillaCount;
    }

    private record NameRun(String identifier, int firstRuntimeId) {
    }

    public final class DynamicRuntimeIds {

        private final int[] vanillaIds;
        private final Map<BedrockBlockState, Integer> customIds;

        private DynamicRuntimeIds(final int[] vanillaIds, final Map<BedrockBlockState, Integer> customIds) {
            this.vanillaIds = vanillaIds;
            this.customIds = customIds;
        }

        public int runtimeId(final BedrockBlockState state) {
            final Integer customId = this.customIds.get(state);
            if (customId != null) {
                return customId;
            }
            final var networkId = state.blockStateTag().getIntTag("network_id");
            if (networkId == null) {
                return -1;
            }
            final int baseId = Netease860BlockRuntimeOverlay.this.sequentialRuntimeId(networkId.asInt());
            return baseId >= 0 ? this.vanillaIds[baseId] : -1;
        }
    }
}
