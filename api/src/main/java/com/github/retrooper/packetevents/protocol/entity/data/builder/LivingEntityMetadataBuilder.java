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
import com.github.retrooper.packetevents.protocol.particle.Particle;
import com.github.retrooper.packetevents.util.Vector3i;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NullMarked;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@NullMarked
public abstract class LivingEntityMetadataBuilder<B extends LivingEntityMetadataBuilder<B>>
        extends AbstractEntityMetadataBuilder<B> {

    private static final byte FLAG_USING_ITEM = 0x01;
    private static final byte FLAG_OFF_HAND = 0x02;
    private static final byte FLAG_SPIN_ATTACK = 0x04;

    protected LivingEntityMetadataBuilder() {
    }

    protected LivingEntityMetadataBuilder(EntityMetadata base) {
        super(base);
    }

    public B usingItem(boolean usingItem) {
        return this.setBitFlag(8, FLAG_USING_ITEM, usingItem);
    }

    public B activeOffHand(boolean offHand) {
        return this.setBitFlag(8, FLAG_OFF_HAND, offHand);
    }

    public B spinAttack(boolean spinAttack) {
        return this.setBitFlag(8, FLAG_SPIN_ATTACK, spinAttack);
    }

    public B health(float health) {
        return this.set(9, EntityDataTypes.FLOAT, health);
    }

    public B effectParticles(List<Particle<?>> particles) {
        return this.set(10, EntityDataTypes.PARTICLES, Objects.requireNonNull(particles, "particles"));
    }

    public B effectAmbience(boolean ambient) {
        return this.set(11, EntityDataTypes.BOOLEAN, ambient);
    }

    public B arrowCount(int count) {
        return this.set(12, EntityDataTypes.INT, count);
    }

    public B stingerCount(int count) {
        return this.set(13, EntityDataTypes.INT, count);
    }

    public B sleepingPosition(@Nullable Vector3i position) {
        return this.set(14, EntityDataTypes.OPTIONAL_BLOCK_POSITION, Optional.ofNullable(position));
    }
}
