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

package com.github.retrooper.packetevents.protocol.world.generation.predicate;

import com.github.retrooper.packetevents.protocol.nbt.NBTCompound;
import com.github.retrooper.packetevents.protocol.util.NbtCodecException;
import com.github.retrooper.packetevents.protocol.util.NbtCodecs;
import com.github.retrooper.packetevents.protocol.util.NbtMapCodec;
import com.github.retrooper.packetevents.protocol.world.generation.BlockPredicate;
import com.github.retrooper.packetevents.protocol.world.generation.BlockPredicateType;
import com.github.retrooper.packetevents.protocol.world.generation.BlockPredicateTypes;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

/**
 * @versions 26.4+
 */
@NullMarked
public final class BelowHeightmapPredicate implements BlockPredicate {

    public static final NbtMapCodec<BelowHeightmapPredicate> MAP_CODEC = new NbtMapCodec<BelowHeightmapPredicate>() {
        @Override
        public BelowHeightmapPredicate decode(NBTCompound tag, PacketWrapper<?> wrapper) throws NbtCodecException {
            String heightmap = tag.getOrThrow("heightmap", NbtCodecs.STRING, wrapper);
            return new BelowHeightmapPredicate(heightmap);
        }

        @Override
        public void encode(NBTCompound tag, PacketWrapper<?> wrapper, BelowHeightmapPredicate value) throws NbtCodecException {
            tag.set("heightmap", value.heightmap, NbtCodecs.STRING, wrapper);
        }
    };

    private final String heightmap;

    public BelowHeightmapPredicate(String heightmap) {
        this.heightmap = heightmap;
    }

    public String getHeightmap() {
        return this.heightmap;
    }

    @Override
    public BlockPredicateType<?> getType() {
        return BlockPredicateTypes.BELOW_HEIGHTMAP;
    }

    @Override
    public boolean equals(@Nullable Object obj) {
        if (this == obj) return true;
        if (obj == null || this.getClass() != obj.getClass()) return false;
        BelowHeightmapPredicate that = (BelowHeightmapPredicate) obj;
        return this.heightmap.equals(that.heightmap);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.heightmap);
    }
}
