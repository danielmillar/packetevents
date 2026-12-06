/*
 * This file is part of packetevents - https://github.com/retrooper/packetevents
 * Copyright (C) 2025 retrooper and contributors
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
import com.github.retrooper.packetevents.protocol.world.states.WrappedBlockState;
import com.github.retrooper.packetevents.protocol.world.states.type.StateType;
import com.github.retrooper.packetevents.util.Vector3i;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import org.jetbrains.annotations.Nullable;

/**
 * Mojang name: ClientboundLevelEventPacket
 */
public class WrapperPlayServerEffect extends PacketWrapper<WrapperPlayServerEffect> {

    private int type;
    private Vector3i position;
    private int data;
    private @Nullable WrappedBlockState blockState;
    private boolean globalEvent;

    public WrapperPlayServerEffect(PacketSendEvent type) {
        super(type);
    }

    public WrapperPlayServerEffect(int type, Vector3i position, int data, boolean globalEvent) {
        super(PacketType.Play.Server.EFFECT);
        this.type = type;
        this.position = position;
        this.data = data;
        this.globalEvent = globalEvent;
    }

    @Override
    public void read() {
        this.type = this.readInt();
        this.position = this.readBlockPosition();
        this.data = this.readInt();
        this.blockState = null;
        this.globalEvent = this.readBoolean();
    }

    @Override
    public void write() {
        this.writeInt(this.type);
        this.writeBlockPosition(this.position);
        int dataToWrite = this.data;
        if (this.blockState != null) {
            int resolved = this.blockState.getGlobalId(this.serverVersion.toClientVersion());
            if (resolved != -1) {
                dataToWrite = resolved;
            }
        }
        this.writeInt(dataToWrite);
        this.writeBoolean(this.globalEvent);
    }

    @Override
    public void copy(WrapperPlayServerEffect wrapper) {
        this.type = wrapper.type;
        this.position = wrapper.position;
        this.data = wrapper.data;
        this.blockState = wrapper.blockState;
        this.globalEvent = wrapper.globalEvent;
    }

    public int getType() {
        return this.type;
    }

    public void setType(int type) {
        this.type = type;
    }

    public Vector3i getPosition() {
        return this.position;
    }

    public void setPosition(Vector3i position) {
        this.position = position;
    }

    public int getData() {
        return this.data;
    }

    public void setData(int data) {
        this.data = data;
        this.blockState = null;
    }

    public boolean isGlobalEvent() {
        return this.globalEvent;
    }

    public void setGlobalEvent(boolean globalEvent) {
        this.globalEvent = globalEvent;
    }

    public static WrapperPlayServerEffect blockBreak(Vector3i position, StateType stateType) {
        return blockBreak(position, WrappedBlockState.getDefaultState(stateType));
    }

    public static WrapperPlayServerEffect blockBreak(Vector3i position, WrappedBlockState state) {
        WrapperPlayServerEffect packet = new WrapperPlayServerEffect(
                LevelEvent.PARTICLES_AND_SOUND_DESTROY_BLOCK, position, state.getGlobalId(), false
        );
        packet.blockState = state;
        return packet;
    }

    public static WrapperPlayServerEffect boneMeal(Vector3i position, int particleCount) {
        return new WrapperPlayServerEffect(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, position, particleCount, false);
    }

    public static final class LevelEvent {
        public static final int COMPOSTER_FILL = 1500;
        public static final int LAVA_FIZZ = 1501;
        public static final int REDSTONE_TORCH_BURNOUT = 1502;
        public static final int END_PORTAL_FRAME_FILL = 1503;
        public static final int DRIPSTONE_DRIP = 1504;
        public static final int PARTICLES_AND_SOUND_PLANT_GROWTH = 1505;
        public static final int PARTICLES_SHOOT_SMOKE = 2000;
        public static final int PARTICLES_AND_SOUND_DESTROY_BLOCK = 2001;
        public static final int PARTICLES_SPELL_POTION_SPLASH = 2002;
        public static final int PARTICLES_EYE_OF_ENDER_DEATH = 2003;
        public static final int PARTICLES_MOBBLOCK_SPAWN = 2004;
        public static final int PARTICLES_DRAGON_FIREBALL_SPLASH = 2006;
        public static final int PARTICLES_INSTANT_POTION_SPLASH = 2007;
        public static final int PARTICLES_DRAGON_BLOCK_BREAK = 2008;
        public static final int PARTICLES_WATER_EVAPORATING = 2009;
        public static final int PARTICLES_SHOOT_WHITE_SMOKE = 2010;
        public static final int PARTICLES_BEE_GROWTH = 2011;
        public static final int PARTICLES_TURTLE_EGG_PLACEMENT = 2012;
        public static final int PARTICLES_SMASH_ATTACK = 2013;
        /** @versions 26.2+ */
        public static final int PARTICLES_DESTROY_BLOCK = 2014;
        /** @versions 26.2+ */
        public static final int PARTICLES_DRAGON_EGG_TELEPORT = 2015;
        /** @versions 26.2+ */
        public static final int PARTICLES_SHULKER_TELEPORT = 2016;
        /** @versions 26.2+ */
        public static final int PARTICLES_CONSUME_EFFECT_TELEPORT = 2017;
        /** @versions 26.2+ */
        public static final int PARTICLES_ENDERMAN_TELEPORT = 2018;
        /** @versions 26.2+ */
        public static final int PARTICLES_DESTROY_PROGRESS = 2019;
        /** @versions 26.2+ */
        public static final int PARTICLES_AND_SOUND_DESTROY_PROGRESS = 2020;
        public static final int ANIMATION_END_GATEWAY_SPAWN = 3000;
        public static final int ANIMATION_DRAGON_SUMMON_ROAR = 3001;
        public static final int PARTICLES_ELECTRIC_SPARK = 3002;
        public static final int PARTICLES_WAX_ON = 3003;
        public static final int PARTICLES_WAX_OFF = 3004;
        public static final int PARTICLES_SCRAPE = 3005;
        public static final int PARTICLES_SCULK_CHARGE = 3006;
        public static final int PARTICLES_SCULK_SHRIEK = 3007;
        public static final int PARTICLES_AND_SOUND_BRUSH_BLOCK_COMPLETE = 3008;
        public static final int PARTICLES_EGG_CRACK = 3009;
        public static final int PARTICLES_TRIAL_SPAWNER_SPAWN = 3011;
        public static final int PARTICLES_TRIAL_SPAWNER_SPAWN_MOB_AT = 3012;
        public static final int PARTICLES_TRIAL_SPAWNER_DETECT_PLAYER = 3013;
        public static final int ANIMATION_TRIAL_SPAWNER_EJECT_ITEM = 3014;
        public static final int ANIMATION_VAULT_ACTIVATE = 3015;
        public static final int ANIMATION_VAULT_DEACTIVATE = 3016;
        public static final int ANIMATION_VAULT_EJECT_ITEM = 3017;
        public static final int ANIMATION_SPAWN_COBWEB = 3018;
        public static final int PARTICLES_TRIAL_SPAWNER_DETECT_PLAYER_OMINOUS = 3019;
        public static final int PARTICLES_TRIAL_SPAWNER_BECOME_OMINOUS = 3020;
        public static final int PARTICLES_TRIAL_SPAWNER_SPAWN_ITEM = 3021;

        private LevelEvent() {
        }
    }
}
