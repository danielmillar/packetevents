/*
 * This file is part of packetevents - https://github.com/retrooper/packetevents
 * Copyright (C) 2022 retrooper and contributors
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

package com.github.retrooper.packetevents.wrapper.play.server;

import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.entity.EntityPositionData;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.teleport.RelativeFlag;
import com.github.retrooper.packetevents.protocol.world.Location;
import com.github.retrooper.packetevents.util.Vector3d;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;

/**
 * This is not for teleporting players, but for teleporting other entities the player can see - such as mobs, animals, etc.
 * If you want to teleport a player, use {@link WrapperPlayServerPlayerPositionAndLook} instead.
 */
public class WrapperPlayServerEntityTeleport extends PacketWrapper<WrapperPlayServerEntityTeleport> {
    private int entityID;
    /**
     * Changed with 1.21.2
     * <p>
     * In versions before 1.21.2, the {@link EntityPositionData#getDeltaMovement()} will always be zero.
     */
    private EntityPositionData values;
    /**
     * Added with 1.21.2
     */
    private RelativeFlag relativeFlags;
    private boolean onGround;

    public WrapperPlayServerEntityTeleport(PacketSendEvent event) {
        super(event);
    }

    public WrapperPlayServerEntityTeleport(int entityID, Location location, boolean onGround) {
        this(entityID, location.getPosition(), location.getYaw(), location.getPitch(), onGround);
    }

    public WrapperPlayServerEntityTeleport(int entityID, Vector3d position, float yaw, float pitch, boolean onGround) {
        this(entityID, position, Vector3d.zero(), yaw, pitch, RelativeFlag.NONE, onGround);
    }

    public WrapperPlayServerEntityTeleport(
            int entityID, Vector3d position, Vector3d deltaMovement,
            float yaw, float pitch, RelativeFlag relativeFlags, boolean onGround
    ) {
        this(entityID, new EntityPositionData(position, deltaMovement, yaw, pitch), relativeFlags, onGround);
    }

    public WrapperPlayServerEntityTeleport(
            int entityID, EntityPositionData values, RelativeFlag relativeFlags, boolean onGround
    ) {
        super(PacketType.Play.Server.ENTITY_TELEPORT);
        this.entityID = entityID;
        this.values = values;
        this.relativeFlags = relativeFlags;
        this.onGround = onGround;
    }

    @Override
    public void read() {
        this.entityID = this.readVarInt();
        this.values = EntityPositionData.read(this);
        this.relativeFlags = new RelativeFlag(this.readInt());
        this.onGround = this.readBoolean();
    }

    @Override
    public void write() {
        this.writeVarInt(this.entityID);
        EntityPositionData.write(this, this.values);
        this.writeInt(this.relativeFlags.getFullMask());
        this.writeBoolean(this.onGround);
    }

    @Override
    public void copy(WrapperPlayServerEntityTeleport wrapper) {
        this.entityID = wrapper.entityID;
        this.values = wrapper.values;
        this.relativeFlags = wrapper.relativeFlags;
        this.onGround = wrapper.onGround;
    }

    public int getEntityId() {
        return this.entityID;
    }

    public void setEntityId(int entityID) {
        this.entityID = entityID;
    }

    public EntityPositionData getValues() {
        return this.values;
    }

    public void setValues(EntityPositionData values) {
        this.values = values;
    }

    public Vector3d getPosition() {
        return this.values.getPosition();
    }

    public void setPosition(Vector3d position) {
        this.values.setPosition(position);
    }

    public Vector3d getDeltaMovement() {
        return this.values.getDeltaMovement();
    }

    public void setDeltaMovement(Vector3d deltaMovement) {
        this.values.setDeltaMovement(deltaMovement);
    }

    public float getYaw() {
        return this.values.getYaw();
    }

    public void setYaw(float yaw) {
        this.values.setYaw(yaw);
    }

    public float getPitch() {
        return this.values.getPitch();
    }

    public void setPitch(float pitch) {
        this.values.setPitch(pitch);
    }

    public RelativeFlag getRelativeFlags() {
        return this.relativeFlags;
    }

    public void setRelativeFlags(RelativeFlag relativeFlags) {
        this.relativeFlags = relativeFlags;
    }

    public boolean isOnGround() {
        return this.onGround;
    }

    public void setOnGround(boolean onGround) {
        this.onGround = onGround;
    }

    public static Builder builder(int entityId) {
        return new Builder(entityId);
    }

    public static final class Builder {
        private final int entityId;
        private Vector3d position = Vector3d.zero();
        private Vector3d deltaMovement = Vector3d.zero();
        private float yaw;
        private float pitch;
        private RelativeFlag relativeFlags = RelativeFlag.NONE;
        private boolean onGround;

        private Builder(int entityId) {
            this.entityId = entityId;
        }

        public Builder location(Location location) {
            this.position = location.getPosition();
            this.yaw = location.getYaw();
            this.pitch = location.getPitch();
            return this;
        }

        public Builder position(Vector3d position) {
            this.position = position;
            return this;
        }

        public Builder position(double x, double y, double z) {
            this.position = new Vector3d(x, y, z);
            return this;
        }

        public Builder deltaMovement(Vector3d deltaMovement) {
            this.deltaMovement = deltaMovement;
            return this;
        }

        public Builder deltaMovement(double x, double y, double z) {
            this.deltaMovement = new Vector3d(x, y, z);
            return this;
        }

        public Builder yaw(float yaw) {
            this.yaw = yaw;
            return this;
        }

        public Builder pitch(float pitch) {
            this.pitch = pitch;
            return this;
        }

        public Builder rotation(float yaw, float pitch) {
            this.yaw = yaw;
            this.pitch = pitch;
            return this;
        }

        public Builder values(EntityPositionData values) {
            this.position = values.getPosition();
            this.deltaMovement = values.getDeltaMovement();
            this.yaw = values.getYaw();
            this.pitch = values.getPitch();
            return this;
        }

        public Builder relativeFlags(RelativeFlag relativeFlags) {
            this.relativeFlags = relativeFlags;
            return this;
        }

        public Builder relative(RelativeFlag flag, boolean relative) {
            this.relativeFlags = this.relativeFlags.set(flag, relative);
            return this;
        }

        public Builder onGround(boolean onGround) {
            this.onGround = onGround;
            return this;
        }

        public WrapperPlayServerEntityTeleport build() {
            return new WrapperPlayServerEntityTeleport(
                    entityId, new EntityPositionData(position, deltaMovement, yaw, pitch),
                    relativeFlags, onGround
            );
        }
    }
}
