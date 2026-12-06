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
import org.jspecify.annotations.NullMarked;

import java.util.Objects;

@NullMarked
public final class InteractionMetadata extends AbstractEntityMetadataBuilder<InteractionMetadata> {

    private InteractionMetadata() {
    }

    private InteractionMetadata(EntityMetadata base) {
        super(base);
    }

    public static InteractionMetadata builder() {
        return new InteractionMetadata();
    }

    public static InteractionMetadata from(EntityMetadata base) {
        return new InteractionMetadata(Objects.requireNonNull(base, "base"));
    }

    public InteractionMetadata width(float width) {
        return this.set(8, EntityDataTypes.FLOAT, width);
    }

    public InteractionMetadata height(float height) {
        return this.set(9, EntityDataTypes.FLOAT, height);
    }

    public InteractionMetadata responsive(boolean responsive) {
        return this.set(10, EntityDataTypes.BOOLEAN, responsive);
    }
}
