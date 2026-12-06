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

import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataType;
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes;
import com.github.retrooper.packetevents.protocol.entity.pose.EntityPose;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityMetadata;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NullMarked;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@NullMarked
public abstract class AbstractEntityMetadataBuilder<B extends AbstractEntityMetadataBuilder<B>> {

    private static final byte FLAG_ON_FIRE = 0x01;
    private static final byte FLAG_SNEAKING = 0x02;
    private static final byte FLAG_SPRINTING = 0x08;
    private static final byte FLAG_SWIMMING = 0x10;
    private static final byte FLAG_INVISIBLE = 0x20;
    private static final byte FLAG_GLOWING = 0x40;
    private static final byte FLAG_FALL_FLYING = (byte) 0x80;

    protected final Map<Integer, EntityData<?>> entries = new LinkedHashMap<>();
    private byte sharedFlags;

    protected AbstractEntityMetadataBuilder() {
    }

    protected AbstractEntityMetadataBuilder(EntityMetadata base) {
        this.entries.putAll(base.asMap());
        EntityData<?> existingFlags = this.entries.get(0);
        if (existingFlags != null && existingFlags.getValue() instanceof Byte) {
            this.sharedFlags = (Byte) existingFlags.getValue();
        }
    }

    @SuppressWarnings("unchecked")
    protected final B self() {
        return (B) this;
    }

    protected final <T> B set(int index, EntityDataType<T> type, T value) {
        this.entries.put(index, new EntityData<>(index, type, value));
        return this.self();
    }

    protected final byte getByteFlag(int index) {
        EntityData<?> existing = this.entries.get(index);
        return existing != null && existing.getValue() instanceof Byte ? (Byte) existing.getValue() : 0;
    }

    protected final B setBitFlag(int index, byte mask, boolean enabled) {
        byte current = this.getByteFlag(index);
        byte updated = enabled ? (byte) (current | mask) : (byte) (current & ~mask);
        return this.set(index, EntityDataTypes.BYTE, updated);
    }

    private B setSharedFlag(byte mask, boolean enabled) {
        this.sharedFlags = enabled ? (byte) (this.sharedFlags | mask) : (byte) (this.sharedFlags & ~mask);
        return this.set(0, EntityDataTypes.BYTE, this.sharedFlags);
    }

    public B onFire(boolean onFire) {
        return this.setSharedFlag(FLAG_ON_FIRE, onFire);
    }

    public B sneaking(boolean sneaking) {
        return this.setSharedFlag(FLAG_SNEAKING, sneaking);
    }

    public B sprinting(boolean sprinting) {
        return this.setSharedFlag(FLAG_SPRINTING, sprinting);
    }

    public B swimming(boolean swimming) {
        return this.setSharedFlag(FLAG_SWIMMING, swimming);
    }

    public B invisible(boolean invisible) {
        return this.setSharedFlag(FLAG_INVISIBLE, invisible);
    }

    public B glowing(boolean glowing) {
        return this.setSharedFlag(FLAG_GLOWING, glowing);
    }

    public B fallFlying(boolean fallFlying) {
        return this.setSharedFlag(FLAG_FALL_FLYING, fallFlying);
    }

    public B airSupply(int ticks) {
        return this.set(1, EntityDataTypes.INT, ticks);
    }

    public B customName(@Nullable Component name) {
        return this.set(2, EntityDataTypes.OPTIONAL_ADV_COMPONENT, Optional.ofNullable(name));
    }

    public B customNameVisible(boolean visible) {
        return this.set(3, EntityDataTypes.BOOLEAN, visible);
    }

    public B silent(boolean silent) {
        return this.set(4, EntityDataTypes.BOOLEAN, silent);
    }

    public B noGravity(boolean noGravity) {
        return this.set(5, EntityDataTypes.BOOLEAN, noGravity);
    }

    public B pose(EntityPose pose) {
        return this.set(6, EntityDataTypes.ENTITY_POSE, Objects.requireNonNull(pose, "pose"));
    }

    public B ticksFrozen(int ticks) {
        return this.set(7, EntityDataTypes.INT, ticks);
    }

    public <T> B raw(int index, EntityDataType<T> type, T value) {
        return this.set(index, Objects.requireNonNull(type, "type"), value);
    }

    public EntityMetadata build() {
        return new EntityMetadata(this.entries);
    }

    public WrapperPlayServerEntityMetadata toPacket(int entityId) {
        return this.build().toPacket(entityId);
    }
}
