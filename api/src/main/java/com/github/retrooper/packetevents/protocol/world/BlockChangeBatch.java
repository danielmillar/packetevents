/*
 * This file is part of packetevents - https://github.com/retrooper/packetevents
 * Copyright (C) 2026 retrooper and contributors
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
package com.github.retrooper.packetevents.protocol.world;

import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.protocol.world.states.WrappedBlockState;
import com.github.retrooper.packetevents.protocol.world.states.type.StateType;
import com.github.retrooper.packetevents.util.Vector3i;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerBlockChange;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerMultiBlockChange;
import org.jspecify.annotations.NullMarked;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@NullMarked
public final class BlockChangeBatch {

    private final List<PacketWrapper<?>> packets;

    private BlockChangeBatch(List<PacketWrapper<?>> packets) {
        this.packets = packets;
    }

    public static Builder builder() {
        return new Builder();
    }

    public List<PacketWrapper<?>> getPackets() {
        return this.packets;
    }

    public boolean isEmpty() {
        return this.packets.isEmpty();
    }

    public void send(User user) {
        Objects.requireNonNull(user, "user");
        user.sendPacketBundle(this.packets);
    }

    public void sendSilently(User user) {
        Objects.requireNonNull(user, "user");
        user.sendPacketBundleSilently(this.packets);
    }

    public static final class Builder {

        private final Map<Vector3i, Map<Vector3i, WrappedBlockState>> sections = new LinkedHashMap<>();
        private int totalBlocks;

        private Builder() {
        }

        public Builder set(int x, int y, int z, StateType stateType) {
            Objects.requireNonNull(stateType, "stateType");
            return this.set(x, y, z, WrappedBlockState.getDefaultState(stateType));
        }

        public Builder set(Vector3i position, StateType stateType) {
            Objects.requireNonNull(position, "position");
            Objects.requireNonNull(stateType, "stateType");
            return this.set(position, WrappedBlockState.getDefaultState(stateType));
        }

        public Builder set(int x, int y, int z, WrappedBlockState state) {
            return this.set(new Vector3i(x, y, z), state);
        }

        public Builder set(Vector3i position, WrappedBlockState state) {
            Objects.requireNonNull(position, "position");
            Objects.requireNonNull(state, "state");
            Vector3i section = new Vector3i(position.x >> 4, position.y >> 4, position.z >> 4);
            Map<Vector3i, WrappedBlockState> sectionBlocks =
                    this.sections.computeIfAbsent(section, ignored -> new LinkedHashMap<>());
            if (sectionBlocks.put(position, state) == null) {
                this.totalBlocks++;
            }
            return this;
        }

        public Builder fill(Vector3i from, Vector3i to, StateType stateType) {
            Objects.requireNonNull(stateType, "stateType");
            return this.fill(from, to, WrappedBlockState.getDefaultState(stateType));
        }

        public Builder fill(Vector3i from, Vector3i to, WrappedBlockState state) {
            Objects.requireNonNull(from, "from");
            Objects.requireNonNull(to, "to");
            Objects.requireNonNull(state, "state");
            int minX = Math.min(from.x, to.x);
            int maxX = Math.max(from.x, to.x);
            int minY = Math.min(from.y, to.y);
            int maxY = Math.max(from.y, to.y);
            int minZ = Math.min(from.z, to.z);
            int maxZ = Math.max(from.z, to.z);
            for (int x = minX; x <= maxX; x++) {
                for (int y = minY; y <= maxY; y++) {
                    for (int z = minZ; z <= maxZ; z++) {
                        this.set(x, y, z, state);
                    }
                }
            }
            return this;
        }

        public boolean isEmpty() {
            return this.totalBlocks == 0;
        }

        public int size() {
            return this.totalBlocks;
        }

        public List<PacketWrapper<?>> buildPackets() {
            if (this.totalBlocks == 0) {
                return Collections.emptyList();
            }
            List<PacketWrapper<?>> result = new ArrayList<>(this.sections.size());
            for (Map.Entry<Vector3i, Map<Vector3i, WrappedBlockState>> entry : this.sections.entrySet()) {
                Vector3i sectionPos = entry.getKey();
                Map<Vector3i, WrappedBlockState> blocks = entry.getValue();
                if (blocks.size() == 1) {
                    Map.Entry<Vector3i, WrappedBlockState> single = blocks.entrySet().iterator().next();
                    result.add(new WrapperPlayServerBlockChange(single.getKey(), single.getValue()));
                } else {
                    WrapperPlayServerMultiBlockChange.EncodedBlock[] encoded =
                            new WrapperPlayServerMultiBlockChange.EncodedBlock[blocks.size()];
                    int i = 0;
                    for (Map.Entry<Vector3i, WrappedBlockState> block : blocks.entrySet()) {
                        Vector3i pos = block.getKey();
                        encoded[i++] = new WrapperPlayServerMultiBlockChange.EncodedBlock(
                                block.getValue(), pos.x, pos.y, pos.z
                        );
                    }
                    result.add(new WrapperPlayServerMultiBlockChange(sectionPos, null, encoded));
                }
            }
            return Collections.unmodifiableList(result);
        }

        public BlockChangeBatch build() {
            return new BlockChangeBatch(this.buildPackets());
        }

        public void send(User user) {
            this.build().send(user);
        }

        public void sendSilently(User user) {
            this.build().sendSilently(user);
        }
    }
}
