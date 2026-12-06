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

package com.github.retrooper.packetevents.wrapper.play.client;

import com.github.retrooper.packetevents.event.PacketReceiveEvent;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.player.InteractionHand;
import com.github.retrooper.packetevents.protocol.world.BlockFace;
import com.github.retrooper.packetevents.util.Vector3f;
import com.github.retrooper.packetevents.util.Vector3i;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Mojang name: ServerboundUseItemOnPacket
 */
public class WrapperPlayClientPlayerBlockPlacement extends PacketWrapper<WrapperPlayClientPlayerBlockPlacement> {

    private InteractionHand interactionHand;
    private Vector3i blockPosition;
    private int faceId;
    private BlockFace face;
    private Vector3f cursorPosition;
    private Optional<ItemStack> itemStack;
    private Optional<Boolean> insideBlock;
    private Optional<Boolean> worldBorderHit;
    private int sequence;

    public WrapperPlayClientPlayerBlockPlacement(PacketReceiveEvent event) {
        super(event);
    }

    public WrapperPlayClientPlayerBlockPlacement(
            InteractionHand interactionHand, Vector3i blockPosition, BlockFace face, Vector3f cursorPosition,
            ItemStack itemStack, Boolean insideBlock, int sequence
    ) {
        this(interactionHand, blockPosition, face, cursorPosition, itemStack, insideBlock, null, sequence);
    }

    public WrapperPlayClientPlayerBlockPlacement(
            InteractionHand interactionHand, Vector3i blockPosition, BlockFace face, Vector3f cursorPosition,
            ItemStack itemStack, Boolean insideBlock, Boolean worldBorderHit, int sequence
    ) {
        super(PacketType.Play.Client.PLAYER_BLOCK_PLACEMENT);
        this.interactionHand = interactionHand;
        this.blockPosition = blockPosition;
        this.face = face;
        this.faceId = face.getFaceValue();
        this.cursorPosition = cursorPosition;
        this.itemStack = Optional.ofNullable(itemStack);
        this.insideBlock = Optional.ofNullable(insideBlock);
        this.worldBorderHit = Optional.ofNullable(worldBorderHit);
        this.sequence = sequence;
    }

    @Override
    public void read() {
        itemStack = Optional.empty();
        interactionHand = InteractionHand.getById(readVarInt());
        blockPosition = readBlockPosition();
        faceId = readVarInt();
        face = BlockFace.getBlockFaceByValue(faceId);
        cursorPosition = new Vector3f(readFloat(), readFloat(), readFloat());
        insideBlock = Optional.of(readBoolean());
        this.worldBorderHit = Optional.of(this.readBoolean());
        sequence = readVarInt();
    }

    @Override
    public void write() {
        writeVarInt(interactionHand.getId());
        writeBlockPosition(blockPosition);
        writeVarInt(faceId);
        writeFloat(cursorPosition.x);
        writeFloat(cursorPosition.y);
        writeFloat(cursorPosition.z);
        writeBoolean(insideBlock.orElse(false));
        this.writeBoolean(this.worldBorderHit.orElse(false));
        writeVarInt(sequence);
    }

    @Override
    public void copy(WrapperPlayClientPlayerBlockPlacement wrapper) {
        interactionHand = wrapper.interactionHand;
        blockPosition = wrapper.blockPosition;
        face = wrapper.face;
        faceId = wrapper.faceId;
        cursorPosition = wrapper.cursorPosition;
        itemStack = wrapper.itemStack;
        insideBlock = wrapper.insideBlock;
        worldBorderHit = wrapper.worldBorderHit;
        sequence = wrapper.sequence;
    }

    public InteractionHand getHand() {
        return interactionHand;
    }

    public void setHand(InteractionHand interactionHand) {
        this.interactionHand = interactionHand;
    }

    public Vector3i getBlockPosition() {
        return blockPosition;
    }

    public void setBlockPosition(Vector3i blockPosition) {
        this.blockPosition = blockPosition;
    }

    public int getFaceId() {
        return faceId;
    }

    public void setFaceId(int faceId) {
        this.faceId = faceId;
        this.face = BlockFace.getBlockFaceByValue(faceId);
    }

    public BlockFace getFace() {
        return face;
    }

    public void setFace(BlockFace face) {
        this.face = face;
        this.faceId = face.getFaceValue();
    }

    public Vector3f getCursorPosition() {
        return cursorPosition;
    }

    public void setCursorPosition(Vector3f cursorPosition) {
        this.cursorPosition = cursorPosition;
    }

    public Optional<ItemStack> getItemStack() {
        return itemStack;
    }

    public void setItemStack(Optional<ItemStack> itemStack) {
        this.itemStack = itemStack;
    }

    public Optional<Boolean> getInsideBlock() {
        return this.insideBlock != null ? this.insideBlock : Optional.empty();
    }

    public void setInsideBlock(Optional<Boolean> insideBlock) {
        this.insideBlock = insideBlock;
    }

    public Optional<Boolean> getWorldBorderHit() {
        return this.worldBorderHit != null ? this.worldBorderHit : Optional.empty();
    }

    public void setWorldBorderHit(Optional<Boolean> worldBorderHit) {
        this.worldBorderHit = worldBorderHit;
    }

    public int getSequence() {
        return sequence;
    }

    public void setSequence(int sequence) {
        this.sequence = sequence;
    }

    public static Builder builder(Vector3i blockPosition) {
        return new Builder(blockPosition);
    }

    public static Builder builder(int x, int y, int z) {
        return new Builder(new Vector3i(x, y, z));
    }

    public static final class Builder {
        private final Vector3i blockPosition;
        private InteractionHand hand = InteractionHand.MAIN_HAND;
        private BlockFace face = BlockFace.UP;
        private @Nullable Integer faceId;
        private Vector3f cursorPosition = Vector3f.zero();
        private @Nullable ItemStack itemStack;
        private @Nullable Boolean insideBlock = false;
        private @Nullable Boolean worldBorderHit = false;
        private int sequence;

        private Builder(Vector3i blockPosition) {
            this.blockPosition = blockPosition;
        }

        public Builder hand(InteractionHand hand) {
            this.hand = hand;
            return this;
        }

        public Builder face(BlockFace face) {
            this.face = face;
            this.faceId = null;
            return this;
        }

        public Builder faceId(int faceId) {
            this.faceId = faceId;
            this.face = BlockFace.getBlockFaceByValue(faceId);
            return this;
        }

        public Builder cursorPosition(Vector3f cursorPosition) {
            this.cursorPosition = cursorPosition;
            return this;
        }

        public Builder cursorPosition(float x, float y, float z) {
            this.cursorPosition = new Vector3f(x, y, z);
            return this;
        }

        public Builder itemStack(@Nullable ItemStack itemStack) {
            this.itemStack = itemStack;
            return this;
        }

        public Builder insideBlock(@Nullable Boolean insideBlock) {
            this.insideBlock = insideBlock;
            return this;
        }

        public Builder worldBorderHit(@Nullable Boolean worldBorderHit) {
            this.worldBorderHit = worldBorderHit;
            return this;
        }

        public Builder sequence(int sequence) {
            this.sequence = sequence;
            return this;
        }

        public WrapperPlayClientPlayerBlockPlacement build() {
            WrapperPlayClientPlayerBlockPlacement packet = new WrapperPlayClientPlayerBlockPlacement(
                    hand, blockPosition, face, cursorPosition, itemStack, insideBlock, worldBorderHit, sequence
            );
            if (faceId != null) {
                packet.setFaceId(faceId);
            }
            return packet;
        }
    }
}
