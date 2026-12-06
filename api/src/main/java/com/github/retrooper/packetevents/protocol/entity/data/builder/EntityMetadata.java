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
import com.github.retrooper.packetevents.protocol.entity.data.EntityMetadataProvider;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityMetadata;
import org.jspecify.annotations.NullMarked;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@NullMarked
public final class EntityMetadata implements EntityMetadataProvider {

    private final Map<Integer, EntityData<?>> entries;

    EntityMetadata(Map<Integer, EntityData<?>> entries) {
        this.entries = Collections.unmodifiableMap(new LinkedHashMap<>(entries));
    }

    public static EntityMetadata empty() {
        return new EntityMetadata(Collections.emptyMap());
    }

    @Override
    public List<EntityData<?>> entityData(ClientVersion version) {
        return new ArrayList<>(this.entries.values());
    }

    public Map<Integer, EntityData<?>> asMap() {
        return this.entries;
    }

    public boolean isEmpty() {
        return this.entries.isEmpty();
    }

    public int size() {
        return this.entries.size();
    }

    public EntityMetadata diff(EntityMetadata previous) {
        Objects.requireNonNull(previous, "previous");
        Map<Integer, EntityData<?>> changed = new LinkedHashMap<>();
        for (Map.Entry<Integer, EntityData<?>> entry : this.entries.entrySet()) {
            EntityData<?> old = previous.entries.get(entry.getKey());
            if (old == null || !Objects.equals(old.getValue(), entry.getValue().getValue())) {
                changed.put(entry.getKey(), entry.getValue());
            }
        }
        return new EntityMetadata(changed);
    }

    public WrapperPlayServerEntityMetadata toPacket(int entityId) {
        return new WrapperPlayServerEntityMetadata(entityId, this);
    }
}
