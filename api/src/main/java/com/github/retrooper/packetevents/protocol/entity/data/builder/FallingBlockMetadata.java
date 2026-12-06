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
import com.github.retrooper.packetevents.util.Vector3i;
import org.jspecify.annotations.NullMarked;

import java.util.Objects;

@NullMarked
public final class FallingBlockMetadata extends AbstractEntityMetadataBuilder<FallingBlockMetadata> {

    private FallingBlockMetadata() {
    }

    private FallingBlockMetadata(EntityMetadata base) {
        super(base);
    }

    public static FallingBlockMetadata builder() {
        return new FallingBlockMetadata();
    }

    public static FallingBlockMetadata from(EntityMetadata base) {
        return new FallingBlockMetadata(Objects.requireNonNull(base, "base"));
    }

    public FallingBlockMetadata startPosition(Vector3i position) {
        return this.set(8, EntityDataTypes.BLOCK_POSITION, Objects.requireNonNull(position, "position"));
    }

    public FallingBlockMetadata startPosition(int x, int y, int z) {
        return this.startPosition(new Vector3i(x, y, z));
    }
}
