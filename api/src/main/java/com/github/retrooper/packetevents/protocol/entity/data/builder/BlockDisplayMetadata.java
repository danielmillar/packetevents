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
package com.github.retrooper.packetevents.protocol.entity.data.builder;

import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes;
import com.github.retrooper.packetevents.protocol.world.states.WrappedBlockState;
import com.github.retrooper.packetevents.protocol.world.states.type.StateType;
import org.jspecify.annotations.NullMarked;

import java.util.Objects;

@NullMarked
public final class BlockDisplayMetadata extends DisplayMetadataBuilder<BlockDisplayMetadata> {

    private BlockDisplayMetadata() {
    }

    private BlockDisplayMetadata(EntityMetadata base) {
        super(base);
    }

    public static BlockDisplayMetadata builder() {
        return new BlockDisplayMetadata();
    }

    public static BlockDisplayMetadata from(EntityMetadata base) {
        return new BlockDisplayMetadata(Objects.requireNonNull(base, "base"));
    }

    public BlockDisplayMetadata blockState(StateType stateType) {
        return this.blockState(WrappedBlockState.getDefaultState(Objects.requireNonNull(stateType, "stateType")));
    }

    public BlockDisplayMetadata blockState(WrappedBlockState state) {
        return this.set(23, EntityDataTypes.TYPED_BLOCK_STATE, Objects.requireNonNull(state, "state"));
    }
}
