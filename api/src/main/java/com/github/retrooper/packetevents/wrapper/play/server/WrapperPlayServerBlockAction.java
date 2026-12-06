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

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.world.BlockFace;
import com.github.retrooper.packetevents.protocol.world.states.WrappedBlockState;
import com.github.retrooper.packetevents.protocol.world.states.type.StateType;
import com.github.retrooper.packetevents.protocol.world.states.type.StateTypes;
import com.github.retrooper.packetevents.util.Vector3i;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import org.jetbrains.annotations.Nullable;

/**
 * Mojang name: ClientboundBlockEventPacket
 */
public class WrapperPlayServerBlockAction extends PacketWrapper<WrapperPlayServerBlockAction> {
    private Vector3i blockPosition;
    private int actionID;
    private int actionData;
    private int blockTypeID;
    private @Nullable StateType stateType;

    public WrapperPlayServerBlockAction(PacketSendEvent event) {
        super(event);
    }

    public WrapperPlayServerBlockAction(Vector3i blockPosition, int actionID, int actionParam, int blockTypeID) {
        super(PacketType.Play.Server.BLOCK_ACTION);
        this.blockPosition = blockPosition;
        this.actionID = actionID;
        this.actionData = actionParam;
        this.blockTypeID = blockTypeID;
    }

    @Override
    public void read() {
        this.blockPosition = readBlockPosition();
        this.actionID = readUnsignedByte();
        this.actionData = readUnsignedByte();
        this.blockTypeID = readVarInt();
        this.stateType = null;
    }

    @Override
    public void write() {
        writeBlockPosition(blockPosition);
        writeByte(actionID);
        writeByte(actionData);
        int idToWrite = blockTypeID;
        if (this.stateType != null) {
            int resolved = this.stateType.getMapped().getId(this.serverVersion.toClientVersion());
            if (resolved != -1) {
                idToWrite = resolved;
            }
        }
        writeVarInt(idToWrite);
    }

    @Override
    public void copy(WrapperPlayServerBlockAction wrapper) {
        this.blockPosition = wrapper.blockPosition;
        this.actionID = wrapper.actionID;
        this.actionData = wrapper.actionData;
        this.blockTypeID = wrapper.blockTypeID;
        this.stateType = wrapper.stateType;
    }

    public Vector3i getBlockPosition() {
        return blockPosition;
    }

    public void setBlockPosition(Vector3i blockPosition) {
        this.blockPosition = blockPosition;
    }

    public int getActionId() {
        return actionID;
    }

    public void setActionId(int actionID) {
        this.actionID = actionID;
    }

    public int getActionData() {
        return actionData;
    }

    public void setActionData(int actionData) {
        this.actionData = actionData;
    }

    public int getBlockTypeId() {
        return blockTypeID;
    }

    public void setBlockTypeId(int blockTypeID) {
        this.blockTypeID = blockTypeID;
        this.stateType = null;
    }

    public StateType getStateType() {
        return this.stateType != null
                ? this.stateType
                : StateTypes.getById(this.serverVersion.toClientVersion(), this.blockTypeID);
    }

    public void setStateType(StateType stateType) {
        this.stateType = stateType;
        this.blockTypeID = stateType.getMapped().getId(this.serverVersion.toClientVersion());
    }

    public static WrapperPlayServerBlockAction of(Vector3i position, int actionId, int actionData, StateType blockType) {
        int id = blockType.getMapped().getId(PacketEvents.getAPI().getServerManager().getVersion().toClientVersion());
        WrapperPlayServerBlockAction packet = new WrapperPlayServerBlockAction(position, actionId, actionData, id);
        packet.stateType = blockType;
        return packet;
    }

    public static WrapperPlayServerBlockAction chestOpenCount(Vector3i position, StateType chestType, int viewerCount) {
        return of(position, 1, viewerCount, chestType);
    }

    public static WrapperPlayServerBlockAction noteBlockPlay(Vector3i position) {
        return of(position, 0, 0, StateTypes.NOTE_BLOCK);
    }

    public static WrapperPlayServerBlockAction pistonMove(Vector3i position, StateType pistonType, boolean extend, BlockFace direction) {
        return of(position, extend ? 0 : 1, direction.getFaceValue(), pistonType);
    }

    public static WrapperPlayServerBlockAction bellRing(Vector3i position, BlockFace direction) {
        return of(position, 1, direction.getFaceValue(), StateTypes.BELL);
    }

    @Deprecated
    public WrappedBlockState getBlockType() {
        return this.getStateType().createBlockState(this.serverVersion.toClientVersion());
    }

    @Deprecated
    public void setBlockType(WrappedBlockState blockType) {
        this.setStateType(blockType.getType());
    }
}
