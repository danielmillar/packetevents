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
import com.github.retrooper.packetevents.util.Vector3f;
import org.jspecify.annotations.NullMarked;

import java.util.Objects;

@NullMarked
public final class ArmorStandMetadata extends LivingEntityMetadataBuilder<ArmorStandMetadata> {

    private static final byte FLAG_SMALL = 0x01;
    private static final byte FLAG_SHOW_ARMS = 0x04;
    private static final byte FLAG_NO_BASE_PLATE = 0x08;
    private static final byte FLAG_MARKER = 0x10;

    private ArmorStandMetadata() {
    }

    private ArmorStandMetadata(EntityMetadata base) {
        super(base);
    }

    public static ArmorStandMetadata builder() {
        return new ArmorStandMetadata();
    }

    public static ArmorStandMetadata from(EntityMetadata base) {
        return new ArmorStandMetadata(Objects.requireNonNull(base, "base"));
    }

    public ArmorStandMetadata small(boolean small) {
        return this.setBitFlag(15, FLAG_SMALL, small);
    }

    public ArmorStandMetadata showArms(boolean showArms) {
        return this.setBitFlag(15, FLAG_SHOW_ARMS, showArms);
    }

    public ArmorStandMetadata noBasePlate(boolean noBasePlate) {
        return this.setBitFlag(15, FLAG_NO_BASE_PLATE, noBasePlate);
    }

    public ArmorStandMetadata marker(boolean marker) {
        return this.setBitFlag(15, FLAG_MARKER, marker);
    }

    public ArmorStandMetadata headPose(Vector3f pose) {
        return this.set(16, EntityDataTypes.ROTATION, Objects.requireNonNull(pose, "pose"));
    }

    public ArmorStandMetadata bodyPose(Vector3f pose) {
        return this.set(17, EntityDataTypes.ROTATION, Objects.requireNonNull(pose, "pose"));
    }

    public ArmorStandMetadata leftArmPose(Vector3f pose) {
        return this.set(18, EntityDataTypes.ROTATION, Objects.requireNonNull(pose, "pose"));
    }

    public ArmorStandMetadata rightArmPose(Vector3f pose) {
        return this.set(19, EntityDataTypes.ROTATION, Objects.requireNonNull(pose, "pose"));
    }

    public ArmorStandMetadata leftLegPose(Vector3f pose) {
        return this.set(20, EntityDataTypes.ROTATION, Objects.requireNonNull(pose, "pose"));
    }

    public ArmorStandMetadata rightLegPose(Vector3f pose) {
        return this.set(21, EntityDataTypes.ROTATION, Objects.requireNonNull(pose, "pose"));
    }
}
