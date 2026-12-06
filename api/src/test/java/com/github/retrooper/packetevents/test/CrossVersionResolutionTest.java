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
package com.github.retrooper.packetevents.test;

import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes;
import com.github.retrooper.packetevents.protocol.entity.data.EntityMetadataProvider;
import com.github.retrooper.packetevents.protocol.nbt.NBTCompound;
import com.github.retrooper.packetevents.protocol.particle.data.ParticleBlockStateData;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.world.blockentity.BlockEntityTypes;
import com.github.retrooper.packetevents.protocol.world.chunk.BaseChunk;
import com.github.retrooper.packetevents.protocol.world.chunk.TileEntity;
import com.github.retrooper.packetevents.protocol.world.chunk.impl.v_1_18.Chunk_v1_18;
import com.github.retrooper.packetevents.protocol.world.states.WrappedBlockState;
import com.github.retrooper.packetevents.protocol.world.states.type.StateTypes;
import com.github.retrooper.packetevents.test.base.BaseDummyAPITest;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityMetadata;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class CrossVersionResolutionTest extends BaseDummyAPITest {

    @Test
    @DisplayName("ParticleBlockStateData.write resolves block global ID for target wire version")
    public void testParticleBlockStateDataCrossVersion() {
        WrappedBlockState target = WrappedBlockState.getDefaultState(StateTypes.COPPER_BULB);
        ParticleBlockStateData data = new ParticleBlockStateData(target);

        assertEquals(target.getGlobalId(ClientVersion.V_1_21_11), writeAndReadVarInt(ServerVersion.V_1_21_11, w -> ParticleBlockStateData.write(w, data)));
        assertEquals(target.getGlobalId(ClientVersion.V_26_3), writeAndReadVarInt(ServerVersion.V_26_3, w -> ParticleBlockStateData.write(w, data)));
    }

    @Test
    @DisplayName("WrapperPlayServerEntityMetadata resolves EntityMetadataProvider and TYPED_BLOCK_STATE at write() time")
    public void testEntityMetadataProviderAndTypedBlockState() {
        WrappedBlockState target = WrappedBlockState.getDefaultState(StateTypes.COPPER_BULB);
        EntityMetadataProvider provider = version -> List.of(
                new EntityData<>(23, EntityDataTypes.TYPED_BLOCK_STATE, target),
                new EntityData<>(24, EntityDataTypes.TYPED_OPTIONAL_BLOCK_STATE, Optional.of(target)),
                new EntityData<>(25, EntityDataTypes.TYPED_OPTIONAL_BLOCK_STATE, Optional.empty())
        );

        WrapperPlayServerEntityMetadata packet = new WrapperPlayServerEntityMetadata(42, provider);

        List<EntityData<?>> decoded12111 = roundTripMetadata(packet, ServerVersion.V_1_21_11);
        assertEquals(target.getGlobalId(ClientVersion.V_1_21_11), decoded12111.get(0).getValue());
        assertEquals(target.getGlobalId(ClientVersion.V_1_21_11), decoded12111.get(1).getValue());
        assertEquals(0, decoded12111.get(2).getValue());

        List<EntityData<?>> decoded263 = roundTripMetadata(packet, ServerVersion.V_26_3);
        assertEquals(target.getGlobalId(ClientVersion.V_26_3), decoded263.get(0).getValue());
        assertEquals(target.getGlobalId(ClientVersion.V_26_3), decoded263.get(1).getValue());
        assertEquals(0, decoded263.get(2).getValue());
    }

    @Test
    @DisplayName("Chunk_v1_18 tracks fluidCount and remaps block palette IDs across 1.21.11 and 26.3")
    public void testChunkSectionCrossVersionRemappingAndFluidCount() {
        Chunk_v1_18 section = (Chunk_v1_18) BaseChunk.create(ClientVersion.V_1_21_11);
        WrappedBlockState bulb = WrappedBlockState.getDefaultState(StateTypes.COPPER_BULB);
        WrappedBlockState water = WrappedBlockState.getDefaultState(StateTypes.WATER);
        section.set(1, 2, 3, bulb);
        section.set(4, 5, 6, water);

        assertEquals(0, section.getBlockId(0, 0, 0));
        assertEquals(bulb.getGlobalId(ClientVersion.V_1_21_11), section.getBlockId(1, 2, 3));
        assertEquals(2, section.getBlockCount());
        assertEquals(1, section.getFluidCount());

        ByteBuf buf = Unpooled.buffer();
        try {
            PacketWrapper<?> writer = PacketWrapper.createUniversalPacketWrapper(buf);
            writer.setServerVersion(ServerVersion.V_26_3);
            Chunk_v1_18.write(writer, section);

            PacketWrapper<?> reader = PacketWrapper.createUniversalPacketWrapper(buf);
            reader.setServerVersion(ServerVersion.V_26_3);
            Chunk_v1_18 decoded = Chunk_v1_18.read(reader);
            assertEquals(0, decoded.getBlockId(0, 0, 0));
            assertEquals(bulb.getGlobalId(ClientVersion.V_26_3), decoded.getBlockId(1, 2, 3));
            assertEquals(water.getGlobalId(ClientVersion.V_26_3), decoded.getBlockId(4, 5, 6));
            assertEquals(2, decoded.getBlockCount());
            assertEquals(1, decoded.getFluidCount());
        } finally {
            buf.release();
        }
    }

    @Test
    @DisplayName("TileEntity resolves BlockEntityType ID for target ClientVersion")
    public void testTileEntityCrossVersionTypeId() {
        TileEntity tile = new TileEntity((byte) 0, (short) 64, BlockEntityTypes.CHEST, new NBTCompound());
        assertEquals(BlockEntityTypes.CHEST.getId(ClientVersion.V_1_21_11), tile.getType(ClientVersion.V_1_21_11));
        assertEquals(BlockEntityTypes.CHEST.getId(ClientVersion.V_26_3), tile.getType(ClientVersion.V_26_3));
    }

    private static int writeAndReadVarInt(ServerVersion version, java.util.function.Consumer<PacketWrapper<?>> writerFn) {
        ByteBuf buf = Unpooled.buffer();
        try {
            PacketWrapper<?> writer = PacketWrapper.createUniversalPacketWrapper(buf);
            writer.setServerVersion(version);
            writerFn.accept(writer);
            PacketWrapper<?> reader = PacketWrapper.createUniversalPacketWrapper(buf);
            reader.setServerVersion(version);
            return reader.readVarInt();
        } finally {
            buf.release();
        }
    }

    private static List<EntityData<?>> roundTripMetadata(WrapperPlayServerEntityMetadata packet, ServerVersion version) {
        ByteBuf buf = Unpooled.buffer();
        try {
            packet.setBuffer(buf);
            packet.setServerVersion(version);
            packet.write();

            WrapperPlayServerEntityMetadata reader = new WrapperPlayServerEntityMetadata(0, List.of());
            reader.setBuffer(buf);
            reader.setServerVersion(version);
            reader.read();
            return reader.getEntityMetadata();
        } finally {
            buf.release();
        }
    }
}
