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
package io.github.retrooper.packetevents.util;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.protocol.world.BlockChangeBatch;
import com.github.retrooper.packetevents.protocol.world.states.WrappedBlockState;
import com.github.retrooper.packetevents.util.Vector3i;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NullMarked;

import java.util.List;
import java.util.Objects;

@NullMarked
public final class PaperBlockChanges {

    private PaperBlockChanges() {
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {

        private final BlockChangeBatch.Builder delegate = BlockChangeBatch.builder();

        private Builder() {
        }

        public Builder set(int x, int y, int z, Material material) {
            Objects.requireNonNull(material, "material");
            return this.set(x, y, z, material.createBlockData());
        }

        public Builder set(int x, int y, int z, BlockData blockData) {
            Objects.requireNonNull(blockData, "blockData");
            WrappedBlockState state = SpigotConversionUtil.fromBukkitBlockData(blockData);
            this.delegate.set(x, y, z, state);
            return this;
        }

        public Builder set(Location location, Material material) {
            Objects.requireNonNull(location, "location");
            return this.set(location.getBlockX(), location.getBlockY(), location.getBlockZ(), material);
        }

        public Builder set(Location location, BlockData blockData) {
            Objects.requireNonNull(location, "location");
            return this.set(location.getBlockX(), location.getBlockY(), location.getBlockZ(), blockData);
        }

        public Builder fill(Location from, Location to, Material material) {
            Objects.requireNonNull(material, "material");
            return this.fill(from, to, material.createBlockData());
        }

        public Builder fill(Location from, Location to, BlockData blockData) {
            Objects.requireNonNull(from, "from");
            Objects.requireNonNull(to, "to");
            Objects.requireNonNull(blockData, "blockData");
            WrappedBlockState state = SpigotConversionUtil.fromBukkitBlockData(blockData);
            this.delegate.fill(
                    new Vector3i(from.getBlockX(), from.getBlockY(), from.getBlockZ()),
                    new Vector3i(to.getBlockX(), to.getBlockY(), to.getBlockZ()),
                    state
            );
            return this;
        }

        public boolean isEmpty() {
            return this.delegate.isEmpty();
        }

        public int size() {
            return this.delegate.size();
        }

        public List<PacketWrapper<?>> buildPackets() {
            return this.delegate.buildPackets();
        }

        public BlockChangeBatch build() {
            return this.delegate.build();
        }

        public void send(Player player) {
            Objects.requireNonNull(player, "player");
            User user = PacketEvents.getAPI().getPlayerManager().getUser(player);
            if (user != null) {
                this.delegate.send(user);
            }
        }

        public void sendSilently(Player player) {
            Objects.requireNonNull(player, "player");
            User user = PacketEvents.getAPI().getPlayerManager().getUser(player);
            if (user != null) {
                this.delegate.sendSilently(user);
            }
        }
    }
}
