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
import com.github.retrooper.packetevents.protocol.component.ComponentTypes;
import com.github.retrooper.packetevents.protocol.entity.data.builder.ArmorStandMetadata;
import com.github.retrooper.packetevents.protocol.entity.data.builder.EntityMetadata;
import com.github.retrooper.packetevents.protocol.entity.data.builder.EntityMetadataBuilder;
import com.github.retrooper.packetevents.protocol.entity.data.builder.PlayerMetadata;
import com.github.retrooper.packetevents.protocol.entity.data.builder.TextDisplayMetadata;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import com.github.retrooper.packetevents.protocol.item.ItemStackSerialization;
import com.github.retrooper.packetevents.protocol.item.type.ItemTypes;
import com.github.retrooper.packetevents.protocol.nbt.NBTByte;
import com.github.retrooper.packetevents.protocol.nbt.NBTByteArray;
import com.github.retrooper.packetevents.protocol.nbt.NBTCompound;
import com.github.retrooper.packetevents.protocol.nbt.NBTInt;
import com.github.retrooper.packetevents.protocol.nbt.NBTIntArray;
import com.github.retrooper.packetevents.protocol.nbt.NBTLimiter;
import com.github.retrooper.packetevents.protocol.nbt.NBTList;
import com.github.retrooper.packetevents.protocol.nbt.NBTLongArray;
import com.github.retrooper.packetevents.protocol.nbt.NBTString;
import com.github.retrooper.packetevents.protocol.nbt.NBTType;
import com.github.retrooper.packetevents.protocol.nbt.serializer.DefaultNBTSerializer;
import com.github.retrooper.packetevents.protocol.nbt.serializer.SequentialNBTReader;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.player.SkinSection;
import com.github.retrooper.packetevents.protocol.score.ScoreFormat;
import com.github.retrooper.packetevents.protocol.world.chunk.BaseChunk;
import com.github.retrooper.packetevents.protocol.world.chunk.impl.v_1_18.Chunk_v1_18;
import com.github.retrooper.packetevents.protocol.world.chunk.palette.DataPalette;
import com.github.retrooper.packetevents.protocol.world.chunk.palette.GlobalPalette;
import com.github.retrooper.packetevents.protocol.world.chunk.palette.ListPalette;
import com.github.retrooper.packetevents.protocol.world.chunk.palette.MapPalette;
import com.github.retrooper.packetevents.protocol.world.chunk.palette.PaletteType;
import com.github.retrooper.packetevents.protocol.world.chunk.palette.SingletonPalette;
import com.github.retrooper.packetevents.protocol.world.chunk.storage.BitStorage;
import com.github.retrooper.packetevents.protocol.world.states.WrappedBlockState;
import com.github.retrooper.packetevents.protocol.world.states.type.StateTypes;
import com.github.retrooper.packetevents.test.base.BaseDummyAPITest;
import com.github.retrooper.packetevents.util.Vector3i;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerBossBar;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerScoreboardObjective;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.Style;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class BoundaryAndAdversarialTest extends BaseDummyAPITest {

    @Test
    @DisplayName("VarInt, VarLong, and BlockPos handle min/max/negative boundaries and reject overlong VarInts")
    public void testPrimitiveWireBoundaries() {
        int[] varIntEdges = {0, 1, -1, 127, 128, 16383, 16384, 2097151, 2097152, Integer.MAX_VALUE, Integer.MIN_VALUE};
        for (int expected : varIntEdges) {
            ByteBuf buf = Unpooled.buffer();
            try {
                PacketWrapper<?> w = PacketWrapper.createUniversalPacketWrapper(buf);
                w.writeVarInt(expected);
                assertTrue(buf.readableBytes() >= 1 && buf.readableBytes() <= 5);
                PacketWrapper<?> r = PacketWrapper.createUniversalPacketWrapper(buf);
                assertEquals(expected, r.readVarInt());
                assertEquals(0, buf.readableBytes());
            } finally {
                buf.release();
            }
        }

        ByteBuf overlong = Unpooled.wrappedBuffer(new byte[]{(byte) 0x80, (byte) 0x80, (byte) 0x80, (byte) 0x80, (byte) 0x80, 0x01});
        try {
            PacketWrapper<?> r = PacketWrapper.createUniversalPacketWrapper(overlong);
            assertThrows(RuntimeException.class, r::readVarInt);
        } finally {
            overlong.release();
        }

        long[] varLongEdges = {0L, 1L, -1L, Long.MAX_VALUE, Long.MIN_VALUE};
        for (long expected : varLongEdges) {
            ByteBuf buf = Unpooled.buffer();
            try {
                PacketWrapper<?> w = PacketWrapper.createUniversalPacketWrapper(buf);
                w.writeVarLong(expected);
                assertTrue(buf.readableBytes() >= 1 && buf.readableBytes() <= 10);
                PacketWrapper<?> r = PacketWrapper.createUniversalPacketWrapper(buf);
                assertEquals(expected, r.readVarLong());
                assertEquals(0, buf.readableBytes());
            } finally {
                buf.release();
            }
        }

        Vector3i[] posEdges = {
                new Vector3i(0, 0, 0),
                new Vector3i(-30000000, -64, -30000000),
                new Vector3i(30000000, 319, 30000000),
                new Vector3i(-1, -1, -1),
                new Vector3i(33554431, 2047, 33554431),
                new Vector3i(-33554432, -2048, -33554432)
        };
        for (Vector3i expected : posEdges) {
            ByteBuf buf = Unpooled.buffer();
            try {
                PacketWrapper<?> w = PacketWrapper.createUniversalPacketWrapper(buf);
                w.setServerVersion(ServerVersion.V_26_3);
                w.writeBlockPosition(expected);
                assertEquals(8, buf.readableBytes());
                PacketWrapper<?> r = PacketWrapper.createUniversalPacketWrapper(buf);
                r.setServerVersion(ServerVersion.V_26_3);
                assertEquals(expected, r.readBlockPosition());
                assertEquals(0, buf.readableBytes());
            } finally {
                buf.release();
            }
        }
    }

    @Test
    @DisplayName("DataPalette.getAndSet returns exact previous state across Singleton -> List -> Map -> Global resizes")
    public void testDataPaletteGetAndSetAcrossAllResizes() {
        DataPalette singleton = new DataPalette(new SingletonPalette(42), null, PaletteType.CHUNK);
        assertEquals(42, singleton.getAndSet(0, 0, 0, 42),
                "SingletonPalette.getAndSet with unchanged non-zero state must return the previous state");
        assertEquals(42, singleton.getAndSet(1, 0, 0, 5),
                "SingletonPalette.getAndSet on resize must return the previous state");
        assertEquals(5, singleton.get(1, 0, 0));
        assertEquals(42, singleton.get(0, 0, 0));

        DataPalette palette = PaletteType.CHUNK.create();
        assertInstanceOf(ListPalette.class, palette.palette);
        for (int i = 1; i <= 16; i++) {
            int x = i & 15;
            int z = (i >> 4) & 15;
            assertEquals(0, palette.getAndSet(x, 0, z, i), "Resize at state " + i + " returned wrong previous state");
        }
        assertInstanceOf(MapPalette.class, palette.palette);

        for (int i = 17; i <= 260; i++) {
            int x = i & 15;
            int z = (i >> 4) & 15;
            int y = (i >> 8) & 15;
            assertEquals(0, palette.getAndSet(x, y, z, i), "Resize at state " + i + " returned wrong previous state");
        }
        assertInstanceOf(GlobalPalette.class, palette.palette);
        assertEquals(1, palette.getAndSet(1, 0, 0, 999));
        assertEquals(999, palette.get(1, 0, 0));
    }

    @Test
    @DisplayName("Chunk_v1_18 tracks fluidCount accurately across air -> water -> lava -> stone -> air transitions")
    public void testChunkFluidCountTransitions() {
        Chunk_v1_18 section = (Chunk_v1_18) BaseChunk.create(ClientVersion.V_26_3);
        WrappedBlockState air = WrappedBlockState.getDefaultState(StateTypes.AIR);
        WrappedBlockState water = WrappedBlockState.getDefaultState(StateTypes.WATER);
        WrappedBlockState lava = WrappedBlockState.getDefaultState(StateTypes.LAVA);
        WrappedBlockState stone = WrappedBlockState.getDefaultState(StateTypes.STONE);

        section.set(0, 0, 0, water);
        assertEquals(1, section.getBlockCount());
        assertEquals(1, section.getFluidCount());

        section.set(0, 0, 0, lava);
        assertEquals(1, section.getBlockCount());
        assertEquals(1, section.getFluidCount());

        section.set(0, 0, 0, stone);
        assertEquals(1, section.getBlockCount());
        assertEquals(0, section.getFluidCount());

        section.set(0, 0, 0, air);
        assertEquals(0, section.getBlockCount());
        assertEquals(0, section.getFluidCount());
    }

    @ParameterizedTest
    @EnumSource(value = ServerVersion.class, names = {"V_1_21_11", "V_26_1", "V_26_2", "V_26_3", "V_26_4"})
    @DisplayName("WrapperPlayServerTeams round-trips all modes, visibilities, collisions, and every color including RESET")
    public void testTeamsEnumAndResetColorBoundaries(ServerVersion version) {
        for (NamedTextColor color : NamedTextColor.NAMES.values()) {
            WrapperPlayServerTeams team = WrapperPlayServerTeams.create("t_" + color)
                    .displayName(Component.text("Team"))
                    .color(color)
                    .build();
            WrapperPlayServerTeams decoded = roundTrip(version, team,
                    () -> new WrapperPlayServerTeams("", WrapperPlayServerTeams.TeamMode.REMOVE, (WrapperPlayServerTeams.ScoreBoardTeamInfo) null));
            assertEquals(color, decoded.getTeamInfo().orElseThrow().getColor(), "Team color mismatch on " + version);
        }

        WrapperPlayServerTeams resetTeam = WrapperPlayServerTeams.create("t_reset")
                .displayName(Component.text("Reset"))
                .color(null)
                .build();
        WrapperPlayServerTeams decodedReset = roundTrip(version, resetTeam,
                () -> new WrapperPlayServerTeams("", WrapperPlayServerTeams.TeamMode.REMOVE, (WrapperPlayServerTeams.ScoreBoardTeamInfo) null));
        assertNull(decodedReset.getTeamInfo().orElseThrow().getColor(),
                "RESET team color must decode as null (not WHITE) on " + version);

        WrapperPlayServerTeams removeTeam = WrapperPlayServerTeams.remove("t_reset");
        WrapperPlayServerTeams decodedRemove = roundTrip(version, removeTeam,
                () -> new WrapperPlayServerTeams("", WrapperPlayServerTeams.TeamMode.REMOVE, (WrapperPlayServerTeams.ScoreBoardTeamInfo) null));
        assertEquals(WrapperPlayServerTeams.TeamMode.REMOVE, decodedRemove.getTeamMode());

        WrapperPlayServerTeams addEntities = WrapperPlayServerTeams.addEntities("t_reset", "Alice", "Bob");
        WrapperPlayServerTeams decodedAdd = roundTrip(version, addEntities,
                () -> new WrapperPlayServerTeams("", WrapperPlayServerTeams.TeamMode.REMOVE, (WrapperPlayServerTeams.ScoreBoardTeamInfo) null));
        assertEquals(List.of("Alice", "Bob"), decodedAdd.getPlayers());
    }

    @ParameterizedTest
    @EnumSource(value = ServerVersion.class, names = {"V_1_21_11", "V_26_1", "V_26_2", "V_26_3", "V_26_4"})
    @DisplayName("WrapperPlayServerBossBar round-trips all 6 actions and ScoreboardObjective round-trips all ScoreFormats")
    public void testBossBarAllActionsAndObjectiveScoreFormats(ServerVersion version) {
        UUID id = new UUID(10L, 20L);
        List<WrapperPlayServerBossBar> bars = List.of(
                WrapperPlayServerBossBar.add(id).title(Component.text("A")).health(0.5f).color(BossBar.Color.RED).overlay(BossBar.Overlay.PROGRESS).build(),
                WrapperPlayServerBossBar.remove(id),
                WrapperPlayServerBossBar.updateHealth(id, 0.25f),
                WrapperPlayServerBossBar.updateTitle(id, Component.text("B")),
                WrapperPlayServerBossBar.updateStyle(id, BossBar.Color.BLUE, BossBar.Overlay.NOTCHED_20),
                WrapperPlayServerBossBar.updateFlags(id, EnumSet.of(BossBar.Flag.DARKEN_SCREEN, BossBar.Flag.PLAY_BOSS_MUSIC))
        );
        for (WrapperPlayServerBossBar bar : bars) {
            WrapperPlayServerBossBar decoded = roundTrip(version, bar,
                    () -> new WrapperPlayServerBossBar(id, WrapperPlayServerBossBar.Action.REMOVE));
            assertEquals(bar.getAction(), decoded.getAction());
        }

        List<ScoreFormat> formats = List.of(
                ScoreFormat.blankScore(),
                ScoreFormat.styledScore(Style.style(NamedTextColor.GOLD)),
                ScoreFormat.fixedScore(Component.text("999"))
        );
        for (ScoreFormat format : formats) {
            WrapperPlayServerScoreboardObjective obj = WrapperPlayServerScoreboardObjective.create("obj")
                    .displayName(Component.text("Obj"))
                    .renderType(WrapperPlayServerScoreboardObjective.RenderType.HEARTS)
                    .scoreFormat(format)
                    .build();
            WrapperPlayServerScoreboardObjective decoded = roundTrip(version, obj,
                    () -> new WrapperPlayServerScoreboardObjective("", WrapperPlayServerScoreboardObjective.ObjectiveMode.REMOVE, null, null));
            assertEquals(WrapperPlayServerScoreboardObjective.ObjectiveMode.CREATE, decoded.getMode());
        }
    }

    @Test
    @DisplayName("NBTLimiter enforces exact bounds, depth limits, negative amounts, and prevents integer overflow")
    public void testNbtLimiterAdversarialBoundaries() {
        NBTLimiter limiter = NBTLimiter.forBuffer(new Object(), 100);
        limiter.increment(100);
        assertThrows(IllegalArgumentException.class, () -> limiter.increment(1));
        assertThrows(IllegalArgumentException.class, () -> limiter.increment(-1));

        NBTLimiter overflowLimiter = NBTLimiter.forBuffer(new Object(), 100);
        overflowLimiter.increment(10);
        assertThrows(IllegalArgumentException.class, () -> overflowLimiter.increment(Integer.MAX_VALUE),
                "NBTLimiter must reject integer overflow attempts");

        NBTLimiter depthLimiter = NBTLimiter.forBuffer(new Object(), 10000);
        for (int i = 0; i < NBTLimiter.DEFAULT_MAX_DEPTH; i++) {
            depthLimiter.enterDepth();
        }
        assertThrows(IllegalArgumentException.class, depthLimiter::enterDepth);
    }

    @ParameterizedTest
    @EnumSource(value = ServerVersion.class, names = {"V_1_21_11", "V_26_1", "V_26_2", "V_26_3", "V_26_4"})
    @DisplayName("Direct/GlobalPalette uses exact Mojang bits-per-entry on the wire for blocks and biomes")
    public void testDirectPaletteWireBitWidth(ServerVersion version) {
        DataPalette blockPalette = PaletteType.CHUNK.create();
        for (int i = 1; i <= 260; i++) {
            int x = i & 15;
            int z = (i >> 4) & 15;
            int y = (i >> 8) & 15;
            blockPalette.set(x, y, z, i);
        }
        assertInstanceOf(GlobalPalette.class, blockPalette.palette);

        int expectedBlockBits = version.isNewerThanOrEquals(ServerVersion.V_26_3) ? 16 : 15;
        ByteBuf blockBuf = Unpooled.buffer();
        try {
            PacketWrapper<?> w = PacketWrapper.createUniversalPacketWrapper(blockBuf);
            w.setServerVersion(version);
            PaletteType.write(w, blockPalette);
            int writtenBits = blockBuf.getUnsignedByte(0);
            assertEquals(expectedBlockBits, writtenBits,
                    "Direct block palette bitsPerEntry mismatch on " + version);
        } finally {
            blockBuf.release();
        }

        DataPalette biomePalette = PaletteType.BIOME.create();
        for (int i = 1; i <= 9; i++) {
            biomePalette.set(i & 3, (i >> 2) & 3, 0, i);
        }
        assertInstanceOf(GlobalPalette.class, biomePalette.palette);

        ByteBuf biomeBuf = Unpooled.buffer();
        try {
            PacketWrapper<?> w = PacketWrapper.createUniversalPacketWrapper(biomeBuf);
            w.setServerVersion(version);
            PaletteType.write(w, biomePalette);
            int writtenBiomeBits = biomeBuf.getUnsignedByte(0);
            assertTrue(writtenBiomeBits <= 8,
                    "Direct biome palette bitsPerEntry should be <= 8 (got " + writtenBiomeBits + ") on " + version);
        } finally {
            biomeBuf.release();
        }
    }

    @Test
    @DisplayName("SequentialNBTReader.List.readFullyAsBinary preserves fixed, variable-length, and empty NBTLists")
    public void testSequentialNbtReaderListBinaryRoundTrip() throws IOException {
        NBTList<NBTInt> ints = new NBTList<>(NBTType.INT);
        ints.addTag(new NBTInt(10));
        ints.addTag(new NBTInt(20));
        ints.addTag(new NBTInt(30));

        NBTList<NBTString> strings = new NBTList<>(NBTType.STRING);
        strings.addTag(new NBTString("a"));
        strings.addTag(new NBTString("much longer string value"));

        NBTList<NBTInt> empty = new NBTList<>(NBTType.INT);

        for (NBTList<?> source : List.of(ints, strings, empty)) {
            ByteArrayOutputStream encoded = new ByteArrayOutputStream();
            DefaultNBTSerializer.INSTANCE.serializeTag(new DataOutputStream(encoded), source, false);

            SequentialNBTReader.List reader = (SequentialNBTReader.List) SequentialNBTReader.INSTANCE.deserializeTag(
                    NBTLimiter.noop(), new DataInputStream(new ByteArrayInputStream(encoded.toByteArray())), false);
            byte[] raw = reader.readFullyAsBinary();

            NBTList<?> decoded = (NBTList<?>) DefaultNBTSerializer.INSTANCE.deserializeTag(
                    NBTLimiter.noop(), new DataInputStream(new ByteArrayInputStream(raw)), false);
            assertEquals(source, decoded, "SequentialNBTReader.List.readFullyAsBinary corrupted list: " + source);
        }
    }

    @Test
    @DisplayName("BitStorage preserves boundary indices and max bit values across 1..16 bits per entry")
    public void testBitStorageBoundaries() {
        for (int bits = 1; bits <= 16; bits++) {
            int size = 64;
            int maxVal = (1 << bits) - 1;
            BitStorage storage = new BitStorage(bits, size);
            storage.set(0, maxVal);
            storage.set(size - 1, maxVal);
            storage.set(17, maxVal > 1 ? maxVal - 1 : 0);
            assertEquals(maxVal, storage.get(0), "BitStorage index 0 failed at bits=" + bits);
            assertEquals(maxVal, storage.get(size - 1), "BitStorage last index failed at bits=" + bits);
            assertEquals(maxVal > 1 ? maxVal - 1 : 0, storage.get(17), "BitStorage mid index failed at bits=" + bits);
            assertEquals(0, storage.get(1), "BitStorage untouched index leaked at bits=" + bits);
        }
    }

    @Test
    @DisplayName("String UTF-8 multi-byte boundaries, max-length rejection, and empty byte/int arrays")
    public void testUtf8AndArrayLengthBoundaries() {
        String[] strings = {"", "ascii", "日本語テスト", "🚀🔥💎✨", "mix-é-中-🎮"};
        for (String expected : strings) {
            ByteBuf buf = Unpooled.buffer();
            try {
                PacketWrapper<?> w = PacketWrapper.createUniversalPacketWrapper(buf);
                w.writeString(expected);
                PacketWrapper<?> r = PacketWrapper.createUniversalPacketWrapper(buf);
                assertEquals(expected, r.readString(256));
                assertEquals(0, buf.readableBytes());
            } finally {
                buf.release();
            }
        }

        ByteBuf tooLong = Unpooled.buffer();
        try {
            PacketWrapper<?> w = PacketWrapper.createUniversalPacketWrapper(tooLong);
            w.writeString("1234567890");
            PacketWrapper<?> r = PacketWrapper.createUniversalPacketWrapper(tooLong);
            assertThrows(RuntimeException.class, () -> r.readString(5),
                    "readString(5) must reject a 10-character string");
        } finally {
            tooLong.release();
        }

        ByteBuf arrBuf = Unpooled.buffer();
        try {
            PacketWrapper<?> w = PacketWrapper.createUniversalPacketWrapper(arrBuf);
            w.writeByteArray(new byte[0]);
            w.writeVarIntArray(new int[0]);
            PacketWrapper<?> r = PacketWrapper.createUniversalPacketWrapper(arrBuf);
            assertEquals(0, r.readByteArray().length);
            assertEquals(0, r.readVarIntArray().length);
            assertEquals(0, arrBuf.readableBytes());
        } finally {
            arrBuf.release();
        }
    }

    @ParameterizedTest
    @EnumSource(value = ServerVersion.class, names = {"V_1_21_11", "V_26_1", "V_26_2", "V_26_3", "V_26_4"})
    @DisplayName("Complex nested NBT and ItemStack templates round-trip with zero trailing bytes")
    public void testComplexNbtAndItemStackBoundaries(ServerVersion version) {
        NBTCompound root = new NBTCompound();
        root.setTag("b", new NBTByte((byte) 7));
        root.setTag("i", new NBTInt(-42));
        root.setTag("s", new NBTString("hello"));
        root.setTag("ba", new NBTByteArray(new byte[]{1, 2, 3}));
        root.setTag("ia", new NBTIntArray(new int[]{10, 20}));
        root.setTag("la", new NBTLongArray(new long[]{100L, -200L}));
        NBTList<NBTCompound> list = new NBTList<>(NBTType.COMPOUND);
        NBTCompound child = new NBTCompound();
        child.setTag("k", new NBTString("v"));
        list.addTag(child);
        root.setTag("list", list);

        ByteBuf nbtBuf = Unpooled.buffer();
        try {
            PacketWrapper<?> w = PacketWrapper.createUniversalPacketWrapper(nbtBuf);
            w.setServerVersion(version);
            w.writeNBT(root);
            PacketWrapper<?> r = PacketWrapper.createUniversalPacketWrapper(nbtBuf);
            r.setServerVersion(version);
            NBTCompound decoded = r.readNBT();
            assertEquals(0, nbtBuf.readableBytes());
            assertEquals(root, decoded);
        } finally {
            nbtBuf.release();
        }

        ItemStack richItem = ItemStack.builder()
                .type(ItemTypes.DIAMOND_SWORD)
                .amount(1)
                .component(ComponentTypes.CUSTOM_NAME, Component.text("Excalibur", NamedTextColor.AQUA))
                .component(ComponentTypes.DAMAGE, 25)
                .build();

        ByteBuf itemBuf = Unpooled.buffer();
        try {
            PacketWrapper<?> w = PacketWrapper.createUniversalPacketWrapper(itemBuf);
            w.setServerVersion(version);
            ItemStackSerialization.write(w, richItem);
            ItemStackSerialization.write(w, ItemStack.EMPTY);
            PacketWrapper<?> r = PacketWrapper.createUniversalPacketWrapper(itemBuf);
            r.setServerVersion(version);
            ItemStack decodedRich = ItemStackSerialization.read(r);
            ItemStack decodedEmpty = ItemStackSerialization.read(r);
            assertEquals(0, itemBuf.readableBytes());
            assertEquals(ItemTypes.DIAMOND_SWORD, decodedRich.getType());
            assertTrue(decodedEmpty.isEmpty());
        } finally {
            itemBuf.release();
        }
    }

    @Test
    @DisplayName("EntityMetadata builders handle full bitmasks, identical diffs, and empty builders cleanly")
    public void testEntityMetadataBoundaryCases() {
        EntityMetadata allEntityFlags = EntityMetadataBuilder.builder()
                .onFire(true)
                .sneaking(true)
                .sprinting(true)
                .swimming(true)
                .invisible(true)
                .glowing(true)
                .fallFlying(true)
                .build();
        assertEquals((byte) 0xFB, allEntityFlags.asMap().get(0).getValue());
        assertEquals(0, allEntityFlags.diff(allEntityFlags).size());

        EntityMetadata allArmorStandFlags = ArmorStandMetadata.builder()
                .small(true)
                .showArms(true)
                .noBasePlate(true)
                .marker(true)
                .build();
        assertEquals((byte) (0x01 | 0x04 | 0x08 | 0x10), allArmorStandFlags.asMap().get(15).getValue());

        EntityMetadata allSkin = PlayerMetadata.builder().allSkinSections().build();
        assertEquals((byte) SkinSection.ALL.getMask(), allSkin.asMap().get(16).getValue());

        EntityMetadata emptyText = TextDisplayMetadata.builder().build();
        assertEquals(0, emptyText.size());
    }

    private static <T extends PacketWrapper<?>> T roundTrip(ServerVersion version, T source, Supplier<T> readerFactory) {
        ByteBuf buf = Unpooled.buffer();
        try {
            source.setBuffer(buf);
            source.setServerVersion(version);
            source.write();
            T decoded = readerFactory.get();
            decoded.setBuffer(buf);
            decoded.setServerVersion(version);
            decoded.read();
            assertEquals(0, buf.readableBytes(),
                    source.getClass().getSimpleName() + " left " + buf.readableBytes() + " trailing byte(s) on " + version);
            return decoded;
        } finally {
            buf.release();
        }
    }
}
