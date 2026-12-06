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
import net.kyori.adventure.text.Component;
import org.jspecify.annotations.NullMarked;

import java.util.Objects;

@NullMarked
public final class TextDisplayMetadata extends DisplayMetadataBuilder<TextDisplayMetadata> {

    private static final byte FLAG_SHADOW = 0x01;
    private static final byte FLAG_SEE_THROUGH = 0x02;
    private static final byte FLAG_DEFAULT_BACKGROUND = 0x04;
    private static final byte FLAG_ALIGN_LEFT = 0x08;
    private static final byte FLAG_ALIGN_RIGHT = 0x10;

    public enum Alignment {
        CENTER,
        LEFT,
        RIGHT
    }

    private TextDisplayMetadata() {
    }

    private TextDisplayMetadata(EntityMetadata base) {
        super(base);
    }

    public static TextDisplayMetadata builder() {
        return new TextDisplayMetadata();
    }

    public static TextDisplayMetadata from(EntityMetadata base) {
        return new TextDisplayMetadata(Objects.requireNonNull(base, "base"));
    }

    public TextDisplayMetadata text(Component text) {
        return this.set(23, EntityDataTypes.ADV_COMPONENT, Objects.requireNonNull(text, "text"));
    }

    public TextDisplayMetadata lineWidth(int lineWidth) {
        return this.set(24, EntityDataTypes.INT, lineWidth);
    }

    public TextDisplayMetadata backgroundColor(int argb) {
        return this.set(25, EntityDataTypes.INT, argb);
    }

    public TextDisplayMetadata textOpacity(byte opacity) {
        return this.set(26, EntityDataTypes.BYTE, opacity);
    }

    public TextDisplayMetadata shadow(boolean shadow) {
        return this.setBitFlag(27, FLAG_SHADOW, shadow);
    }

    public TextDisplayMetadata seeThrough(boolean seeThrough) {
        return this.setBitFlag(27, FLAG_SEE_THROUGH, seeThrough);
    }

    public TextDisplayMetadata defaultBackground(boolean defaultBackground) {
        return this.setBitFlag(27, FLAG_DEFAULT_BACKGROUND, defaultBackground);
    }

    public TextDisplayMetadata alignment(Alignment alignment) {
        Objects.requireNonNull(alignment, "alignment");
        byte current = this.getByteFlag(27);
        byte cleared = (byte) (current & ~(FLAG_ALIGN_LEFT | FLAG_ALIGN_RIGHT));
        byte updated;
        if (alignment == Alignment.LEFT) {
            updated = (byte) (cleared | FLAG_ALIGN_LEFT);
        } else if (alignment == Alignment.RIGHT) {
            updated = (byte) (cleared | FLAG_ALIGN_RIGHT);
        } else {
            updated = cleared;
        }
        return this.set(27, EntityDataTypes.BYTE, updated);
    }
}
