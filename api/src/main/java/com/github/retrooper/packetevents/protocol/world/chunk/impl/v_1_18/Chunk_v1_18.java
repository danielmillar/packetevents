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

package com.github.retrooper.packetevents.protocol.world.chunk.impl.v_1_18;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.stream.NetStreamInput;
import com.github.retrooper.packetevents.protocol.stream.NetStreamOutput;
import com.github.retrooper.packetevents.protocol.stream.NetStreamOutputWrapper;
import com.github.retrooper.packetevents.protocol.world.chunk.BaseChunk;
import com.github.retrooper.packetevents.protocol.world.chunk.palette.DataPalette;
import com.github.retrooper.packetevents.protocol.world.chunk.palette.PaletteType;
import com.github.retrooper.packetevents.protocol.world.chunk.palette.SingletonPalette;
import com.github.retrooper.packetevents.protocol.world.states.WrappedBlockState;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.NullMarked;

@NullMarked
public class Chunk_v1_18 implements BaseChunk {

    private final ClientVersion version;

    private int blockCount;
    /**
     * @versions 26.1+
     */
    private int fluidCount;
    private final DataPalette chunkData;
    private final DataPalette biomeData;

    @Deprecated
    public Chunk_v1_18() {
        this(PacketEvents.getAPI().getServerManager().getVersion().toClientVersion());
    }

    public Chunk_v1_18(ClientVersion version) {
        this.version = version;
        this.chunkData = PaletteType.CHUNK.create();
        this.biomeData = PaletteType.getBiomePaletteType(version).create();
    }

    /**
     * @versions -1.21.11
     */
    @ApiStatus.Obsolete
    @Deprecated
    public Chunk_v1_18(int blockCount, DataPalette chunkData, DataPalette biomeData) {
        this(PacketEvents.getAPI().getServerManager().getVersion().toClientVersion(), blockCount, 0, chunkData, biomeData);
    }

    /**
     * @versions 26.1+
     */
    @Deprecated
    public Chunk_v1_18(
            int blockCount, int fluidCount,
            DataPalette chunkData, DataPalette biomeData
    ) {
        this(PacketEvents.getAPI().getServerManager().getVersion().toClientVersion(), blockCount, fluidCount, chunkData, biomeData);
    }

    /**
     * @versions -1.21.11
     */
    @ApiStatus.Obsolete
    public Chunk_v1_18(ClientVersion version, int blockCount, DataPalette chunkData, DataPalette biomeData) {
        this(version, blockCount, 0, chunkData, biomeData);
    }

    /**
     * @versions 26.1+
     */
    public Chunk_v1_18(
            ClientVersion version, int blockCount, int fluidCount,
            DataPalette chunkData, DataPalette biomeData
    ) {
        this.version = version;
        this.blockCount = blockCount;
        this.fluidCount = fluidCount;
        this.chunkData = chunkData;
        this.biomeData = biomeData;
    }

    public static Chunk_v1_18 read(PacketWrapper<?> wrapper) {
        ClientVersion version = wrapper.getServerVersion().toClientVersion();
        int blockCount = wrapper.readShort();
        int fluidCount = version.isNewerThanOrEquals(ClientVersion.V_26_1) ? wrapper.readShort() : 0;
        DataPalette chunkPalette = DataPalette.read(wrapper, PaletteType.CHUNK);
        DataPalette biomePalette = DataPalette.read(wrapper, PaletteType.getBiomePaletteType(version));
        return new Chunk_v1_18(version, blockCount, fluidCount, chunkPalette, biomePalette);
    }

    /**
     * @deprecated use {@link #read(PacketWrapper)} instead
     */
    @Deprecated
    public static Chunk_v1_18 read(NetStreamInput in) {
        return read(in, true);
    }

    /**
     * @deprecated use {@link #read(PacketWrapper)} instead
     */
    @Deprecated
    public static Chunk_v1_18 read(NetStreamInput in, boolean paletteLengthPrefix) {
        return read(in, paletteLengthPrefix, false);
    }

    /**
     * @deprecated use {@link #read(PacketWrapper)} instead
     */
    @Deprecated
    public static Chunk_v1_18 read(NetStreamInput in, boolean paletteLengthPrefix, boolean hasFluidCount) {
        return read(PacketEvents.getAPI().getServerManager().getVersion().toClientVersion(), in, paletteLengthPrefix, hasFluidCount);
    }

    /**
     * @deprecated use {@link #read(PacketWrapper)} instead
     */
    @Deprecated
    public static Chunk_v1_18 read(ClientVersion version, NetStreamInput in, boolean paletteLengthPrefix, boolean hasFluidCount) {
        int blockCount = in.readShort();
        int fluidCount = hasFluidCount ? in.readShort() : 0;
        DataPalette chunkPalette = DataPalette.read(in, PaletteType.CHUNK,
                true, paletteLengthPrefix);
        DataPalette biomePalette = DataPalette.read(in, PaletteType.getBiomePaletteType(version),
                true, paletteLengthPrefix);
        return new Chunk_v1_18(version, blockCount, fluidCount, chunkPalette, biomePalette);
    }

    public static void write(PacketWrapper<?> wrapper, Chunk_v1_18 section) {
        ClientVersion wireVersion = wrapper.getServerVersion().toClientVersion();
        boolean hasFluidCount = wrapper.getServerVersion().isNewerThanOrEquals(ServerVersion.V_26_1);
        PaletteType targetBiomeType = PaletteType.getBiomePaletteType(wireVersion);
        DataPalette biomeData = remapBiomePalette(section.biomeData, targetBiomeType);
        Chunk_v1_18 toWrite = section;
        if (section.version != wireVersion && section.blockCount > 0) {
            Chunk_v1_18 remapped = new Chunk_v1_18(wireVersion, 0, 0, DataPalette.createForChunk(), biomeData);
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        int oldId = section.chunkData.get(x, y, z);
                        if (oldId != 0) {
                            WrappedBlockState state = WrappedBlockState.getByGlobalId(section.version, oldId, false);
                            remapped.set(x, y, z, state);
                        }
                    }
                }
            }
            toWrite = remapped;
        } else if (biomeData != section.biomeData) {
            toWrite = new Chunk_v1_18(wireVersion, section.blockCount, section.fluidCount, section.chunkData, biomeData);
        }
        write(new NetStreamOutputWrapper(wrapper), toWrite, false, hasFluidCount);
    }

    private static DataPalette remapBiomePalette(DataPalette source, PaletteType targetType) {
        if (source.paletteType == targetType) {
            return source;
        }
        if (source.palette instanceof SingletonPalette) {
            return new DataPalette(new SingletonPalette(source.palette.idToState(0)), null, targetType);
        }
        DataPalette target = targetType.create();
        int targetDim = 1 << targetType.getBitShift();
        int shift = targetType.getBitShift() - source.paletteType.getBitShift();
        for (int y = 0; y < targetDim; y++) {
            for (int z = 0; z < targetDim; z++) {
                for (int x = 0; x < targetDim; x++) {
                    int sx = shift >= 0 ? (x >> shift) : (x << -shift);
                    int sy = shift >= 0 ? (y >> shift) : (y << -shift);
                    int sz = shift >= 0 ? (z >> shift) : (z << -shift);
                    target.set(x, y, z, source.get(sx, sy, sz));
                }
            }
        }
        return target;
    }

    /**
     * @deprecated use {@link #write(PacketWrapper, Chunk_v1_18)} instead
     */
    @Deprecated
    public static void write(NetStreamOutput out, Chunk_v1_18 section) {
        write(out, section, true);
    }

    /**
     * @deprecated use {@link #write(PacketWrapper, Chunk_v1_18)} instead
     */
    @Deprecated
    public static void write(NetStreamOutput out, Chunk_v1_18 section, boolean paletteLengthPrefix) {
        write(out, section, paletteLengthPrefix, false);
    }

    /**
     * @deprecated use {@link #write(PacketWrapper, Chunk_v1_18)} instead
     */
    @Deprecated
    public static void write(NetStreamOutput out, Chunk_v1_18 section, boolean paletteLengthPrefix, boolean hasFluidCount) {
        out.writeShort(section.blockCount);
        if (hasFluidCount) {
            out.writeShort(section.fluidCount);
        }
        DataPalette.write(out, section.chunkData, paletteLengthPrefix);
        DataPalette.write(out, section.biomeData, paletteLengthPrefix);
    }

    @Override
    public int getBlockId(int x, int y, int z) {
        return this.chunkData.get(x, y, z);
    }

    @Override
    public void set(int x, int y, int z, WrappedBlockState state) {
        int targetId = state.getGlobalId(this.version);
        if (targetId == -1) {
            targetId = state.getGlobalId();
        }
        int curr = this.chunkData.getAndSet(x, y, z, targetId);
        WrappedBlockState currState = WrappedBlockState.getByGlobalId(this.version, curr, false);

        if (currState.getType().isAir()) {
            if (!state.getType().isAir()) {
                this.blockCount++;
            }
        } else if (state.getType().isAir()) {
            this.blockCount--;
        }
        if (!currState.isFluid()) {
            if (state.isFluid()) {
                this.fluidCount++;
            }
        } else if (!state.isFluid()) {
            this.fluidCount--;
        }
    }

    @Override
    public void set(int x, int y, int z, int combinedID) {
        this.set(x, y, z, WrappedBlockState.getByGlobalId(this.version, combinedID, false));
    }

    @Override
    public void set(ClientVersion version, int x, int y, int z, int combinedID) {
        this.set(x, y, z, WrappedBlockState.getByGlobalId(version, combinedID, false));
    }

    @Override
    public boolean isEmpty() {
        return this.blockCount == 0;
    }

    public int getBlockCount() {
        return blockCount;
    }

    public void setBlockCount(int blockCount) {
        this.blockCount = blockCount;
    }

    /**
     * @versions 26.1+
     */
    public int getFluidCount() {
        return this.fluidCount;
    }

    /**
     * @versions 26.1+
     */
    public void setFluidCount(int fluidCount) {
        this.fluidCount = fluidCount;
    }

    public DataPalette getChunkData() {
        return chunkData;
    }

    public DataPalette getBiomeData() {
        return biomeData;
    }
}
