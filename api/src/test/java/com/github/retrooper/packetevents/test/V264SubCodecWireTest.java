package com.github.retrooper.packetevents.test;

import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.netty.buffer.ByteBufHelper;
import com.github.retrooper.packetevents.netty.buffer.UnpooledByteBufAllocationHelper;
import com.github.retrooper.packetevents.protocol.chat.Node;
import com.github.retrooper.packetevents.protocol.chat.Parsers;
import com.github.retrooper.packetevents.protocol.chat.SuggestionTypes;
import com.github.retrooper.packetevents.protocol.component.ComponentTypes;
import com.github.retrooper.packetevents.protocol.component.builtin.item.ItemConsumable;
import com.github.retrooper.packetevents.protocol.component.builtin.item.ItemEquippable;
import com.github.retrooper.packetevents.protocol.component.builtin.item.ItemTooltipDisplay;
import com.github.retrooper.packetevents.protocol.debug.path.DebugPath;
import com.github.retrooper.packetevents.protocol.debug.struct.DebugPathInfo;
import com.github.retrooper.packetevents.protocol.item.dispense.DispenseBehaviorEntry;
import com.github.retrooper.packetevents.protocol.item.dispense.DispenseBehaviors;
import com.github.retrooper.packetevents.protocol.particle.Particle;
import com.github.retrooper.packetevents.protocol.particle.data.ParticleBubbleColumnUpData;
import com.github.retrooper.packetevents.protocol.particle.data.ParticleWaterCurrentDownData;
import com.github.retrooper.packetevents.protocol.particle.type.ParticleTypes;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.player.DiggingAction;
import com.github.retrooper.packetevents.protocol.player.EquipmentSlot;
import com.github.retrooper.packetevents.protocol.vector.positionpath.SteppedPositionPath;
import com.github.retrooper.packetevents.protocol.vector.vecdelta.SteppedVecDelta;
import com.github.retrooper.packetevents.protocol.world.chunk.impl.v_1_18.Chunk_v1_18;
import com.github.retrooper.packetevents.protocol.world.chunk.palette.DataPalette;
import com.github.retrooper.packetevents.protocol.world.chunk.palette.PaletteType;
import com.github.retrooper.packetevents.protocol.world.states.type.BlockSoundSets;
import com.github.retrooper.packetevents.resources.ResourceLocation;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.configuration.server.WrapperConfigServerDeclareCommands;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerChunkBiomes;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDeclareCommands;
import com.github.retrooper.packetevents.test.base.BaseDummyAPITest;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class V264SubCodecWireTest extends BaseDummyAPITest {

    @Test
    @DisplayName("Biome palette resolution switches from 4x4x4 (26.3) to 16x16x16 (26.4) in Chunk_v1_18 and ChunkBiomes")
    public void testBiomePaletteResolution26_4() {
        assertEquals(PaletteType.BIOME, PaletteType.getBiomePaletteType(ClientVersion.V_26_3));
        assertEquals(PaletteType.BIOME_26_4, PaletteType.getBiomePaletteType(ClientVersion.V_26_4));
        assertEquals(64, PaletteType.BIOME.getStorageSize());
        assertEquals(4096, PaletteType.BIOME_26_4.getStorageSize());

        for (ServerVersion version : new ServerVersion[]{ServerVersion.V_26_3, ServerVersion.V_26_4}) {
            ClientVersion clientVersion = version.toClientVersion();
            PaletteType expectedType = PaletteType.getBiomePaletteType(clientVersion);

            Chunk_v1_18 section = new Chunk_v1_18(clientVersion);
            section.getBiomeData().set(0, 0, 0, 1);
            section.getBiomeData().set(1, 1, 1, 2);
            if (version == ServerVersion.V_26_4) {
                section.getBiomeData().set(15, 15, 15, 3);
            }

            Object buf = UnpooledByteBufAllocationHelper.buffer();
            try {
                PacketWrapper<?> out = PacketWrapper.createUniversalPacketWrapper(buf, version);
                Chunk_v1_18.write(out, section);

                PacketWrapper<?> in = PacketWrapper.createUniversalPacketWrapper(buf, version);
                Chunk_v1_18 decoded = Chunk_v1_18.read(in);
                assertEquals(0, ByteBufHelper.readableBytes(buf), "Zero trailing bytes for Chunk_v1_18 on " + version);
                assertEquals(expectedType, decoded.getBiomeData().paletteType);
                assertEquals(1, decoded.getBiomeData().get(0, 0, 0));
                assertEquals(2, decoded.getBiomeData().get(1, 1, 1));
                if (version == ServerVersion.V_26_4) {
                    assertEquals(3, decoded.getBiomeData().get(15, 15, 15));
                }
            } finally {
                ByteBufHelper.release(buf);
            }

            DataPalette biomePalette = expectedType.create();
            biomePalette.set(0, 0, 0, 4);
            biomePalette.set(1, 0, 0, 5);
            WrapperPlayServerChunkBiomes.ChunkBiomeData biomeData =
                    WrapperPlayServerChunkBiomes.ChunkBiomeData.createWithRepeatingPalette(biomePalette, 2);

            Object biomeBuf = UnpooledByteBufAllocationHelper.buffer();
            Object reEncodedBuf = UnpooledByteBufAllocationHelper.buffer();
            try {
                PacketWrapper<?> out = PacketWrapper.createUniversalPacketWrapper(biomeBuf, version);
                WrapperPlayServerChunkBiomes.ChunkBiomeData.write(out, biomeData);
                byte[] originalBytes = ByteBufHelper.copyBytes(biomeBuf);

                PacketWrapper<?> in = PacketWrapper.createUniversalPacketWrapper(biomeBuf, version);
                WrapperPlayServerChunkBiomes.ChunkBiomeData decoded =
                        WrapperPlayServerChunkBiomes.ChunkBiomeData.read(in);
                assertEquals(0, ByteBufHelper.readableBytes(biomeBuf), "Zero trailing bytes for ChunkBiomeData on " + version);

                PacketWrapper<?> reOut = PacketWrapper.createUniversalPacketWrapper(reEncodedBuf, version);
                WrapperPlayServerChunkBiomes.ChunkBiomeData.write(reOut, decoded);
                byte[] roundTrippedBytes = ByteBufHelper.copyBytes(reEncodedBuf);
                assertEquals(originalBytes.length, roundTrippedBytes.length);
                assertTrue(Arrays.equals(originalBytes, roundTrippedBytes));
            } finally {
                ByteBufHelper.release(biomeBuf);
                ByteBufHelper.release(reEncodedBuf);
            }
        }
    }

    @Test
    @DisplayName("26.4 command nodes round-trip SuggestionTypes, LITERAL values, VEC2/VEC3, TIME, context key sets, and PATTERN")
    public void testCommandTree26_4() {
        List<Node> nodes = Arrays.asList(
                new Node((byte) 0, Arrays.asList(1, 2, 3, 4, 5, 6), 0, null, (Parsers.Parser) null, null, null),
                new Node((byte) (Node.TYPE_ARGUMENT | Node.FLAG_CUSTOM_SUGGESTIONS), Collections.emptyList(), 0,
                        "pos", Parsers.VEC3, Collections.singletonList(true),
                        SuggestionTypes.LITERAL.getName(), Arrays.asList("0 0 0", "1 2 3")),
                new Node((byte) Node.TYPE_ARGUMENT, Collections.emptyList(), 0,
                        "pos2", Parsers.VEC2, Collections.singletonList(false), null),
                new Node((byte) (Node.TYPE_ARGUMENT | Node.FLAG_CUSTOM_SUGGESTIONS), Collections.emptyList(), 0,
                        "duration", Parsers.TIME, Arrays.asList((byte) 0x03, 10, 200),
                        SuggestionTypes.ASK_SERVER.getName(), null),
                new Node((byte) Node.TYPE_ARGUMENT, Collections.emptyList(), 0,
                        "loot", Parsers.LOOT_TABLE, Collections.singletonList(2), null),
                new Node((byte) Node.TYPE_ARGUMENT, Collections.emptyList(), 0,
                        "slot_src", Parsers.SLOT_SOURCE, Collections.singletonList(1), null),
                new Node((byte) Node.TYPE_ARGUMENT, Collections.emptyList(), 0,
                        "pat", Parsers.PATTERN, Arrays.asList("[a-z]+", Component.text("hint")), null)
        );

        Object playBuf = UnpooledByteBufAllocationHelper.buffer();
        try {
            PacketWrapper<?> out = PacketWrapper.createUniversalPacketWrapper(playBuf, ServerVersion.V_26_4);
            WrapperPlayServerDeclareCommands writePkt = new WrapperPlayServerDeclareCommands(nodes, 0);
            out.writeVarInt(nodes.size());
            for (Node n : writePkt.getNodes()) {
                out.writeNode(n);
            }
            out.writeVarInt(writePkt.getRootIndex());

            PacketWrapper<?> in = PacketWrapper.createUniversalPacketWrapper(playBuf, ServerVersion.V_26_4);
            int count = in.readVarInt();
            assertEquals(nodes.size(), count);
            Node n0 = in.readNode();
            Node n1 = in.readNode();
            Node n2 = in.readNode();
            Node n3 = in.readNode();
            Node n4 = in.readNode();
            Node n5 = in.readNode();
            Node n6 = in.readNode();
            assertEquals(0, in.readVarInt());
            assertEquals(0, ByteBufHelper.readableBytes(playBuf));

            assertEquals(6, n0.getChildren().size());
            assertEquals(Collections.singletonList(true), n1.getProperties().orElseThrow());
            assertEquals(SuggestionTypes.LITERAL.getName(), n1.getSuggestionsType().orElseThrow());
            assertEquals(Arrays.asList("0 0 0", "1 2 3"), n1.getSuggestionValues().orElseThrow());
            assertEquals(Collections.singletonList(false), n2.getProperties().orElseThrow());
            assertEquals(Arrays.asList((byte) 0x03, 10, 200), n3.getProperties().orElseThrow());
            assertEquals(SuggestionTypes.ASK_SERVER.getName(), n3.getSuggestionsType().orElseThrow());
            assertEquals(Collections.singletonList(2), n4.getProperties().orElseThrow());
            assertEquals(Collections.singletonList(1), n5.getProperties().orElseThrow());
            assertEquals("[a-z]+", n6.getProperties().orElseThrow().get(0));
        } finally {
            ByteBufHelper.release(playBuf);
        }

        WrapperConfigServerDeclareCommands cfgPkt = new WrapperConfigServerDeclareCommands(nodes, 0);
        assertEquals(nodes.size(), cfgPkt.getNodes().size());
    }

    @Test
    @DisplayName("26.4 particles (CURRENT_DOWN, BUBBLE_COLUMN_UP) and item components round-trip cleanly")
    public void testParticlesAndComponents26_4() {
        Object buf = UnpooledByteBufAllocationHelper.buffer();
        try {
            PacketWrapper<?> out = PacketWrapper.createUniversalPacketWrapper(buf, ServerVersion.V_26_4);
            Particle.write(out, new Particle<>(ParticleTypes.CURRENT_DOWN, new ParticleWaterCurrentDownData(0.75f)));
            Particle.write(out, new Particle<>(ParticleTypes.BUBBLE_COLUMN_UP, new ParticleBubbleColumnUpData(0.25f)));
            ComponentTypes.TOOLTIP_DISPLAY.write(out, new ItemTooltipDisplay(false, true,
                    new LinkedHashSet<>(Set.of(ComponentTypes.LORE))));
            ComponentTypes.CONSUMABLE.write(out, new ItemConsumable(1.6f, ItemConsumable.Animation.EAT,
                    null, true, Collections.emptyList()));
            ComponentTypes.EQUIPPABLE.write(out, new ItemEquippable(EquipmentSlot.CHEST_PLATE, null,
                    ResourceLocation.minecraft("diamond"), null, null, true, true, true, false, false, null));
            ComponentTypes.DISPENSE_BEHAVIOR.write(out, DispenseBehaviors.DEFAULT);

            PacketWrapper<?> in = PacketWrapper.createUniversalPacketWrapper(buf, ServerVersion.V_26_4);
            Particle<?> p1 = Particle.read(in);
            Particle<?> p2 = Particle.read(in);
            ItemTooltipDisplay tooltip = ComponentTypes.TOOLTIP_DISPLAY.read(in);
            ItemConsumable consumable = ComponentTypes.CONSUMABLE.read(in);
            ItemEquippable equippable = ComponentTypes.EQUIPPABLE.read(in);
            DispenseBehaviorEntry dispense = ComponentTypes.DISPENSE_BEHAVIOR.read(in);

            assertEquals(0, ByteBufHelper.readableBytes(buf));
            assertEquals(0.75f, ((ParticleWaterCurrentDownData) p1.getData()).getRadius());
            assertEquals(0.25f, ((ParticleBubbleColumnUpData) p2.getData()).getPopChance());
            assertFalse(tooltip.isSplitLines());
            assertTrue(tooltip.isHideTooltip());
            assertNull(consumable.getSound());
            assertNull(equippable.getEquipSound());
            assertNull(equippable.getShearingSound());
            assertEquals(DispenseBehaviors.DEFAULT, dispense);
            assertTrue(BlockSoundSets.getRegistry().getEntries().size() > 100);
        } finally {
            ByteBufHelper.release(buf);
        }
    }

    @Test
    @DisplayName("26.4 SteppedPositionPath and SteppedVecDelta round-trip startImmediately boolean")
    public void testSteppedPathAndVecDelta26_4() {
        Object buf = UnpooledByteBufAllocationHelper.buffer();
        try {
            PacketWrapper<?> out = PacketWrapper.createUniversalPacketWrapper(buf, ServerVersion.V_26_4);
            SteppedPositionPath path = new SteppedPositionPath(
                    Collections.singletonList(new SteppedPositionPath.Step(1.0, 2.0, 3.0, 4)), true);
            SteppedPositionPath.write(out, path);

            SteppedVecDelta delta = new SteppedVecDelta(
                    Collections.singletonList(new SteppedVecDelta.DeltaStep(5, (short) 10, (short) 20, (short) -10)), true);
            SteppedVecDelta.write(out, delta);

            PacketWrapper<?> in = PacketWrapper.createUniversalPacketWrapper(buf, ServerVersion.V_26_4);
            SteppedPositionPath decodedPath = SteppedPositionPath.read(in);
            SteppedVecDelta decodedDelta = SteppedVecDelta.read(in, 1);

            assertEquals(0, ByteBufHelper.readableBytes(buf));
            assertTrue(decodedPath.isStartImmediately());
            assertEquals(1, decodedPath.getSteps().size());
            assertTrue(decodedDelta.isStartImmediately());
            assertEquals(1, decodedDelta.getSteps().size());
        } finally {
            ByteBufHelper.release(buf);
        }
    }

    @Test
    @DisplayName("26.4 DebugPathInfo round-trips stuckCountdown VarInt")
    public void testDebugPathInfo26_4() {
        Object buf = UnpooledByteBufAllocationHelper.buffer();
        try {
            PacketWrapper<?> out = PacketWrapper.createUniversalPacketWrapper(buf, ServerVersion.V_26_4);
            DebugPath emptyPath = new DebugPath(false, 0, com.github.retrooper.packetevents.util.Vector3i.zero(),
                    Collections.emptyList(), Collections.emptySet(), Collections.emptyList(), Collections.emptyList());
            DebugPathInfo.write(out, new DebugPathInfo(emptyPath, 1.5f, 42));

            PacketWrapper<?> in = PacketWrapper.createUniversalPacketWrapper(buf, ServerVersion.V_26_4);
            DebugPathInfo decoded = DebugPathInfo.read(in);
            assertEquals(0, ByteBufHelper.readableBytes(buf));
            assertEquals(1.5f, decoded.getMaxNodeDistance());
            assertEquals(42, decoded.getStuckCountdown());
        } finally {
            ByteBufHelper.release(buf);
        }
    }

    @Test
    @DisplayName("DiggingAction maps CANCEL_USE_ITEM and SWAP_ITEM_WITH_OFFHAND across 26.2, 26.3, and 26.4")
    public void testDiggingActionIds() {
        assertEquals(7, DiggingAction.CANCEL_USE_ITEM.getId(ServerVersion.V_26_4));
        assertEquals(8, DiggingAction.SWAP_ITEM_WITH_OFFHAND.getId(ServerVersion.V_26_4));
        assertEquals(9, DiggingAction.STAB.getId(ServerVersion.V_26_4));
        assertEquals(DiggingAction.CANCEL_USE_ITEM, DiggingAction.getById(ServerVersion.V_26_4, 7));
        assertEquals(DiggingAction.SWAP_ITEM_WITH_OFFHAND, DiggingAction.getById(ServerVersion.V_26_4, 8));

        assertEquals(7, DiggingAction.SWAP_ITEM_WITH_OFFHAND.getId(ServerVersion.V_26_3));
        assertEquals(DiggingAction.SWAP_ITEM_WITH_OFFHAND, DiggingAction.getById(ServerVersion.V_26_3, 7));
        assertThrows(IllegalStateException.class, () -> DiggingAction.CANCEL_USE_ITEM.getId(ServerVersion.V_26_3));

        assertEquals(6, DiggingAction.SWAP_ITEM_WITH_OFFHAND.getId(ServerVersion.V_26_2));
        assertEquals(DiggingAction.SWAP_ITEM_WITH_OFFHAND, DiggingAction.getById(ServerVersion.V_26_2, 6));
    }
}
