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
import com.github.retrooper.packetevents.protocol.world.BlockFace;
import org.jspecify.annotations.NullMarked;

import java.util.Objects;

@NullMarked
public final class ShulkerMetadata extends MobMetadataBuilder<ShulkerMetadata> {

    public static final byte NO_COLOR = 16;

    private ShulkerMetadata() {
    }

    private ShulkerMetadata(EntityMetadata base) {
        super(base);
    }

    public static ShulkerMetadata builder() {
        return new ShulkerMetadata();
    }

    public static ShulkerMetadata from(EntityMetadata base) {
        return new ShulkerMetadata(Objects.requireNonNull(base, "base"));
    }

    public ShulkerMetadata attachFace(BlockFace face) {
        return this.set(16, EntityDataTypes.BLOCK_FACE, Objects.requireNonNull(face, "face"));
    }

    public ShulkerMetadata peek(byte peek) {
        return this.set(17, EntityDataTypes.BYTE, peek);
    }

    public ShulkerMetadata color(byte dyeColorId) {
        return this.set(18, EntityDataTypes.BYTE, dyeColorId);
    }
}
