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

import org.jspecify.annotations.NullMarked;

@NullMarked
public abstract class MobMetadataBuilder<B extends MobMetadataBuilder<B>>
        extends LivingEntityMetadataBuilder<B> {

    private static final byte FLAG_NO_AI = 0x01;
    private static final byte FLAG_LEFT_HANDED = 0x02;
    private static final byte FLAG_AGGRESSIVE = 0x04;

    protected MobMetadataBuilder() {
    }

    protected MobMetadataBuilder(EntityMetadata base) {
        super(base);
    }

    public B noAi(boolean noAi) {
        return this.setBitFlag(15, FLAG_NO_AI, noAi);
    }

    public B leftHanded(boolean leftHanded) {
        return this.setBitFlag(15, FLAG_LEFT_HANDED, leftHanded);
    }

    public B aggressive(boolean aggressive) {
        return this.setBitFlag(15, FLAG_AGGRESSIVE, aggressive);
    }
}
