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
import com.github.retrooper.packetevents.util.Quaternion4f;
import com.github.retrooper.packetevents.util.Vector3f;
import org.jspecify.annotations.NullMarked;

import java.util.Objects;

@NullMarked
public abstract class DisplayMetadataBuilder<B extends DisplayMetadataBuilder<B>>
        extends AbstractEntityMetadataBuilder<B> {

    public enum Billboard {
        FIXED((byte) 0),
        VERTICAL((byte) 1),
        HORIZONTAL((byte) 2),
        CENTER((byte) 3);

        private final byte id;

        Billboard(byte id) {
            this.id = id;
        }

        public byte getId() {
            return this.id;
        }
    }

    protected DisplayMetadataBuilder() {
    }

    protected DisplayMetadataBuilder(EntityMetadata base) {
        super(base);
    }

    public B interpolationDelay(int ticks) {
        return this.set(8, EntityDataTypes.INT, ticks);
    }

    public B transformationInterpolationDuration(int ticks) {
        return this.set(9, EntityDataTypes.INT, ticks);
    }

    public B teleportDuration(int ticks) {
        return this.set(10, EntityDataTypes.INT, ticks);
    }

    public B translation(Vector3f translation) {
        return this.set(11, EntityDataTypes.VECTOR3F, Objects.requireNonNull(translation, "translation"));
    }

    public B translation(float x, float y, float z) {
        return this.translation(new Vector3f(x, y, z));
    }

    public B scale(Vector3f scale) {
        return this.set(12, EntityDataTypes.VECTOR3F, Objects.requireNonNull(scale, "scale"));
    }

    public B scale(float uniform) {
        return this.scale(new Vector3f(uniform, uniform, uniform));
    }

    public B scale(float x, float y, float z) {
        return this.scale(new Vector3f(x, y, z));
    }

    public B leftRotation(Quaternion4f rotation) {
        return this.set(13, EntityDataTypes.QUATERNION, Objects.requireNonNull(rotation, "rotation"));
    }

    public B rightRotation(Quaternion4f rotation) {
        return this.set(14, EntityDataTypes.QUATERNION, Objects.requireNonNull(rotation, "rotation"));
    }

    public B billboard(Billboard billboard) {
        return this.set(15, EntityDataTypes.BYTE, Objects.requireNonNull(billboard, "billboard").getId());
    }

    public B brightnessOverride(int packed) {
        return this.set(16, EntityDataTypes.INT, packed);
    }

    public B brightness(int blockLight, int skyLight) {
        return this.brightnessOverride(((blockLight & 0xF) << 4) | ((skyLight & 0xF) << 20));
    }

    public B clearBrightnessOverride() {
        return this.brightnessOverride(-1);
    }

    public B viewRange(float viewRange) {
        return this.set(17, EntityDataTypes.FLOAT, viewRange);
    }

    public B shadowRadius(float radius) {
        return this.set(18, EntityDataTypes.FLOAT, radius);
    }

    public B shadowStrength(float strength) {
        return this.set(19, EntityDataTypes.FLOAT, strength);
    }

    public B width(float width) {
        return this.set(20, EntityDataTypes.FLOAT, width);
    }

    public B height(float height) {
        return this.set(21, EntityDataTypes.FLOAT, height);
    }

    public B glowColorOverride(int argb) {
        return this.set(22, EntityDataTypes.INT, argb);
    }

    public B clearGlowColorOverride() {
        return this.glowColorOverride(-1);
    }
}
