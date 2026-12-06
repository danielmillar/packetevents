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
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import org.jspecify.annotations.NullMarked;

import java.util.Objects;

@NullMarked
public final class ItemDisplayMetadata extends DisplayMetadataBuilder<ItemDisplayMetadata> {

    public enum DisplayTransform {
        NONE((byte) 0),
        THIRD_PERSON_LEFT_HAND((byte) 1),
        THIRD_PERSON_RIGHT_HAND((byte) 2),
        FIRST_PERSON_LEFT_HAND((byte) 3),
        FIRST_PERSON_RIGHT_HAND((byte) 4),
        HEAD((byte) 5),
        GUI((byte) 6),
        GROUND((byte) 7),
        FIXED((byte) 8);

        private final byte id;

        DisplayTransform(byte id) {
            this.id = id;
        }

        public byte getId() {
            return this.id;
        }
    }

    private ItemDisplayMetadata() {
    }

    private ItemDisplayMetadata(EntityMetadata base) {
        super(base);
    }

    public static ItemDisplayMetadata builder() {
        return new ItemDisplayMetadata();
    }

    public static ItemDisplayMetadata from(EntityMetadata base) {
        return new ItemDisplayMetadata(Objects.requireNonNull(base, "base"));
    }

    public ItemDisplayMetadata item(ItemStack item) {
        return this.set(23, EntityDataTypes.ITEMSTACK, Objects.requireNonNull(item, "item"));
    }

    public ItemDisplayMetadata displayTransform(DisplayTransform transform) {
        return this.set(24, EntityDataTypes.BYTE, Objects.requireNonNull(transform, "transform").getId());
    }
}
