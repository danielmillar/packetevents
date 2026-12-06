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
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;

public class WrapperPlayServerEntityStatus extends PacketWrapper<WrapperPlayServerEntityStatus> {
    private int entityID;
    private int status;

    public WrapperPlayServerEntityStatus(PacketSendEvent event) {
        super(event);
    }

    public WrapperPlayServerEntityStatus(int entityID, int status) {
        super(PacketType.Play.Server.ENTITY_STATUS);
        this.entityID = entityID;
        this.status = status;
    }

    @Override
    public void read() {
        entityID = readInt();
        status = readByte();
    }

    @Override
    public void write() {
        writeInt(entityID);
        writeByte(status);
    }

    @Override
    public void copy(WrapperPlayServerEntityStatus wrapper) {
        entityID = wrapper.entityID;
        status = wrapper.status;
    }

    public int getEntityId() {
        return entityID;
    }

    public void setEntityId(int entityID) {
        this.entityID = entityID;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public static WrapperPlayServerEntityStatus of(int entityId, int status) {
        return new WrapperPlayServerEntityStatus(entityId, status);
    }

    public static final class Status {
        public static final int JUMP = 1;
        public static final int KINETIC_HIT = 2;
        public static final int DEATH = 3;
        public static final int START_ATTACKING = 4;
        public static final int STOP_ATTACKING = 5;
        public static final int TAMING_FAILED = 6;
        public static final int TAMING_SUCCEEDED = 7;
        public static final int SHAKE_WETNESS = 8;
        public static final int USE_ITEM_COMPLETE = 9;
        public static final int EAT_GRASS = 10;
        public static final int OFFER_FLOWER = 11;
        public static final int LOVE_HEARTS = 12;
        public static final int VILLAGER_ANGRY = 13;
        public static final int VILLAGER_HAPPY = 14;
        public static final int WITCH_HAT_MAGIC = 15;
        public static final int ZOMBIE_CONVERTING = 16;
        public static final int FIREWORKS_EXPLODE = 17;
        public static final int IN_LOVE_HEARTS = 18;
        public static final int SQUID_ANIM_SYNCH = 19;
        public static final int SILVERFISH_MERGE_ANIM = 20;
        public static final int GUARDIAN_ATTACK_SOUND = 21;
        public static final int REDUCED_DEBUG_INFO = 22;
        public static final int FULL_DEBUG_INFO = 23;
        public static final int PERMISSION_LEVEL_ALL = 24;
        public static final int PERMISSION_LEVEL_MODERATORS = 25;
        public static final int PERMISSION_LEVEL_GAMEMASTERS = 26;
        public static final int PERMISSION_LEVEL_ADMINS = 27;
        public static final int PERMISSION_LEVEL_OWNERS = 28;
        public static final int FISHING_ROD_REEL_IN = 31;
        public static final int ARMORSTAND_WOBBLE = 32;
        public static final int STOP_OFFER_FLOWER = 34;
        public static final int PROTECTED_FROM_DEATH = 35;
        public static final int DOLPHIN_LOOKING_FOR_TREASURE = 38;
        public static final int RAVAGER_STUNNED = 39;
        public static final int TRUSTING_FAILED = 40;
        public static final int TRUSTING_SUCCEEDED = 41;
        public static final int VILLAGER_SWEAT = 42;
        public static final int FOX_EAT = 45;
        public static final int TELEPORT = 46;
        public static final int MAINHAND_BREAK = 47;
        public static final int OFFHAND_BREAK = 48;
        public static final int HEAD_BREAK = 49;
        public static final int CHEST_BREAK = 50;
        public static final int LEGS_BREAK = 51;
        public static final int FEET_BREAK = 52;
        public static final int HONEY_SLIDE = 53;
        public static final int HONEY_JUMP = 54;
        public static final int SWAP_HANDS = 55;
        public static final int CANCEL_SHAKE_WETNESS = 56;
        public static final int START_RAM = 58;
        public static final int END_RAM = 59;
        public static final int POOF = 60;
        public static final int TENDRILS_SHIVER = 61;
        public static final int SONIC_CHARGE = 62;
        public static final int SNIFFER_DIGGING_SOUND = 63;
        public static final int ARMADILLO_PEEK = 64;
        public static final int BODY_BREAK = 65;
        public static final int SHAKE = 66;
        public static final int DROWN_PARTICLES = 67;
        public static final int SADDLE_BREAK = 68;
        public static final int RAVAGER_ROARED = 69;
        /** @versions 26.2+ */
        public static final int TNT_PRIME = 70;
        /** @versions 26.2+ */
        public static final int BOAT_SINK = 71;
        /** @versions 26.2+ */
        public static final int BOAT_LAUNCH = 72;

        private Status() {
        }
    }
}
