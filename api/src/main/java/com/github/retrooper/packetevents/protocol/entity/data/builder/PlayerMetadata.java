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
import com.github.retrooper.packetevents.protocol.player.HumanoidArm;
import com.github.retrooper.packetevents.protocol.player.SkinSection;
import org.jspecify.annotations.NullMarked;

import java.util.Objects;
import java.util.Optional;

@NullMarked
public final class PlayerMetadata extends LivingEntityMetadataBuilder<PlayerMetadata> {

    private PlayerMetadata() {
    }

    private PlayerMetadata(EntityMetadata base) {
        super(base);
    }

    public static PlayerMetadata builder() {
        return new PlayerMetadata();
    }

    public static PlayerMetadata from(EntityMetadata base) {
        return new PlayerMetadata(Objects.requireNonNull(base, "base"));
    }

    public PlayerMetadata mainHand(HumanoidArm arm) {
        return this.set(15, EntityDataTypes.HUMANOID_ARM, Objects.requireNonNull(arm, "arm"));
    }

    public PlayerMetadata skinMask(byte mask) {
        return this.set(16, EntityDataTypes.BYTE, mask);
    }

    public PlayerMetadata skinSection(SkinSection section, boolean visible) {
        Objects.requireNonNull(section, "section");
        return this.setBitFlag(16, section.getMask(), visible);
    }

    public PlayerMetadata allSkinSections() {
        return this.skinMask(SkinSection.ALL.getMask());
    }

    public PlayerMetadata absorption(float absorption) {
        return this.set(17, EntityDataTypes.FLOAT, absorption);
    }

    public PlayerMetadata score(int score) {
        return this.set(18, EntityDataTypes.INT, score);
    }

    public PlayerMetadata leftShoulderParrotVariant(Integer variantId) {
        return this.set(19, EntityDataTypes.OPTIONAL_INT, Optional.ofNullable(variantId));
    }

    public PlayerMetadata rightShoulderParrotVariant(Integer variantId) {
        return this.set(20, EntityDataTypes.OPTIONAL_INT, Optional.ofNullable(variantId));
    }
}
