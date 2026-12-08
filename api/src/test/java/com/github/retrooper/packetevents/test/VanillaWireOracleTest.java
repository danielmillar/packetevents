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
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes;
import com.github.retrooper.packetevents.protocol.entity.data.builder.ArmorStandMetadata;
import com.github.retrooper.packetevents.protocol.entity.data.builder.BlockDisplayMetadata;
import com.github.retrooper.packetevents.protocol.entity.data.builder.PlayerMetadata;
import com.github.retrooper.packetevents.protocol.entity.data.builder.TextDisplayMetadata;
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.packettype.PacketTypeCommon;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.player.DiggingAction;
import com.github.retrooper.packetevents.protocol.player.GameMode;
import com.github.retrooper.packetevents.protocol.player.HumanoidArm;
import com.github.retrooper.packetevents.protocol.player.InteractionHand;
import com.github.retrooper.packetevents.protocol.world.BlockFace;
import com.github.retrooper.packetevents.protocol.world.Location;
import com.github.retrooper.packetevents.protocol.world.states.WrappedBlockState;
import com.github.retrooper.packetevents.protocol.world.states.type.StateTypes;
import com.github.retrooper.packetevents.test.base.BaseDummyAPITest;
import com.github.retrooper.packetevents.util.Vector3f;
import com.github.retrooper.packetevents.util.Vector3i;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientKeepAlive;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientPlayerDigging;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientTeleportConfirm;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientUseItem;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerBlockAction;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerBlockChange;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerBossBar;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerChangeGameState;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDestroyEntities;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDisplayScoreboard;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEffect;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityMetadata;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityStatus;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerKeepAlive;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSpawnEntity;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerWindowProperty;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class VanillaWireOracleTest extends BaseDummyAPITest {

    private static final HexFormat HEX = HexFormat.of();
    private static JsonObject ORACLE_VERSIONS;

    @BeforeAll
    public static void loadOracle() throws IOException {
        try (InputStream stream = VanillaWireOracleTest.class.getResourceAsStream("/wire-oracle/vanilla_oracle.json")) {
            assertNotNull(stream, "Missing wire-oracle/vanilla_oracle.json test resource");
            ORACLE_VERSIONS = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                    .getAsJsonObject()
                    .getAsJsonObject("versions");
        }
    }

    @ParameterizedTest
    @EnumSource(value = ServerVersion.class, names = {"V_1_21_11", "V_26_1", "V_26_2", "V_26_3", "V_26_4"})
    @DisplayName("PacketEvents packet IDs match Mojang packets.json across 1.21.11-26.3")
    public void testVanillaPacketIdsMatch(ServerVersion version) {
        ClientVersion clientVersion = version.toClientVersion();
        JsonObject packets = ORACLE_VERSIONS.getAsJsonObject(clientVersion.name()).getAsJsonObject("packets");

        JsonObject playOut = packets.getAsJsonObject("play").getAsJsonObject("clientbound");
        Map<String, PacketTypeCommon> playServerChecks = Map.ofEntries(
                Map.entry("minecraft:bundle_delimiter", PacketType.Play.Server.BUNDLE),
                Map.entry("minecraft:add_entity", PacketType.Play.Server.SPAWN_ENTITY),
                Map.entry("minecraft:block_event", PacketType.Play.Server.BLOCK_ACTION),
                Map.entry("minecraft:block_update", PacketType.Play.Server.BLOCK_CHANGE),
                Map.entry("minecraft:boss_event", PacketType.Play.Server.BOSS_BAR),
                Map.entry("minecraft:container_set_data", PacketType.Play.Server.WINDOW_PROPERTY),
                Map.entry("minecraft:entity_event", PacketType.Play.Server.ENTITY_STATUS),
                Map.entry("minecraft:game_event", PacketType.Play.Server.CHANGE_GAME_STATE),
                Map.entry("minecraft:keep_alive", PacketType.Play.Server.KEEP_ALIVE),
                Map.entry("minecraft:level_chunk_with_light", PacketType.Play.Server.CHUNK_DATA),
                Map.entry("minecraft:level_event", PacketType.Play.Server.EFFECT),
                Map.entry("minecraft:level_particles", PacketType.Play.Server.PARTICLE),
                Map.entry("minecraft:player_info_update", PacketType.Play.Server.PLAYER_INFO_UPDATE),
                Map.entry("minecraft:remove_entities", PacketType.Play.Server.DESTROY_ENTITIES),
                Map.entry("minecraft:section_blocks_update", PacketType.Play.Server.MULTI_BLOCK_CHANGE),
                Map.entry("minecraft:set_display_objective", PacketType.Play.Server.DISPLAY_SCOREBOARD),
                Map.entry("minecraft:set_entity_data", PacketType.Play.Server.ENTITY_METADATA),
                Map.entry("minecraft:set_equipment", PacketType.Play.Server.ENTITY_EQUIPMENT),
                Map.entry("minecraft:set_objective", PacketType.Play.Server.SCOREBOARD_OBJECTIVE),
                Map.entry("minecraft:set_player_team", PacketType.Play.Server.TEAMS),
                Map.entry("minecraft:set_score", PacketType.Play.Server.UPDATE_SCORE),
                Map.entry("minecraft:sound", PacketType.Play.Server.SOUND_EFFECT),
                Map.entry("minecraft:sound_entity", PacketType.Play.Server.ENTITY_SOUND_EFFECT),
                Map.entry("minecraft:update_attributes", PacketType.Play.Server.UPDATE_ATTRIBUTES),
                Map.entry("minecraft:update_mob_effect", PacketType.Play.Server.ENTITY_EFFECT)
        );
        for (Map.Entry<String, PacketTypeCommon> entry : playServerChecks.entrySet()) {
            int expected = playOut.get(entry.getKey()).getAsInt();
            assertEquals(expected, entry.getValue().getId(clientVersion),
                    "Play Server packet ID mismatch for " + entry.getKey() + " on " + clientVersion);
        }

        JsonObject playIn = packets.getAsJsonObject("play").getAsJsonObject("serverbound");
        Map<String, PacketTypeCommon> playClientChecks = Map.ofEntries(
                Map.entry("minecraft:accept_teleportation", PacketType.Play.Client.TELEPORT_CONFIRM),
                Map.entry("minecraft:chat", PacketType.Play.Client.CHAT_MESSAGE),
                Map.entry("minecraft:chat_command", PacketType.Play.Client.CHAT_COMMAND_UNSIGNED),
                Map.entry("minecraft:chat_command_signed", PacketType.Play.Client.CHAT_COMMAND),
                Map.entry("minecraft:container_click", PacketType.Play.Client.CLICK_WINDOW),
                Map.entry("minecraft:interact", PacketType.Play.Client.INTERACT_ENTITY),
                Map.entry("minecraft:keep_alive", PacketType.Play.Client.KEEP_ALIVE),
                Map.entry("minecraft:move_player_pos", PacketType.Play.Client.PLAYER_POSITION),
                Map.entry("minecraft:move_player_pos_rot", PacketType.Play.Client.PLAYER_POSITION_AND_ROTATION),
                Map.entry("minecraft:player_action", PacketType.Play.Client.PLAYER_DIGGING),
                Map.entry("minecraft:player_command", PacketType.Play.Client.ENTITY_ACTION),
                Map.entry("minecraft:use_item", PacketType.Play.Client.USE_ITEM),
                Map.entry("minecraft:use_item_on", PacketType.Play.Client.PLAYER_BLOCK_PLACEMENT)
        );
        for (Map.Entry<String, PacketTypeCommon> entry : playClientChecks.entrySet()) {
            int expected = playIn.get(entry.getKey()).getAsInt();
            assertEquals(expected, entry.getValue().getId(clientVersion),
                    "Play Client packet ID mismatch for " + entry.getKey() + " on " + clientVersion);
        }

        JsonObject configOut = packets.getAsJsonObject("configuration").getAsJsonObject("clientbound");
        assertEquals(configOut.get("minecraft:finish_configuration").getAsInt(),
                PacketType.Configuration.Server.CONFIGURATION_END.getId(clientVersion));
        assertEquals(configOut.get("minecraft:resource_pack_push").getAsInt(),
                PacketType.Configuration.Server.RESOURCE_PACK_SEND.getId(clientVersion));

        JsonObject loginIn = packets.getAsJsonObject("login").getAsJsonObject("serverbound");
        assertEquals(loginIn.get("minecraft:hello").getAsInt(),
                PacketType.Login.Client.LOGIN_START.getId(clientVersion));

        for (String phase : List.of("handshake", "status", "login", "configuration", "play")) {
            if (!packets.has(phase)) {
                continue;
            }
            com.github.retrooper.packetevents.protocol.ConnectionState state = switch (phase) {
                case "handshake" -> com.github.retrooper.packetevents.protocol.ConnectionState.HANDSHAKING;
                case "status" -> com.github.retrooper.packetevents.protocol.ConnectionState.STATUS;
                case "login" -> com.github.retrooper.packetevents.protocol.ConnectionState.LOGIN;
                case "configuration" -> com.github.retrooper.packetevents.protocol.ConnectionState.CONFIGURATION;
                case "play" -> com.github.retrooper.packetevents.protocol.ConnectionState.PLAY;
                default -> throw new IllegalStateException(phase);
            };
            JsonObject phaseObj = packets.getAsJsonObject(phase);
            for (String dir : List.of("clientbound", "serverbound")) {
                if (!phaseObj.has(dir)) {
                    continue;
                }
                com.github.retrooper.packetevents.protocol.PacketSide side = dir.equals("clientbound")
                        ? com.github.retrooper.packetevents.protocol.PacketSide.SERVER
                        : com.github.retrooper.packetevents.protocol.PacketSide.CLIENT;
                JsonObject dirObj = phaseObj.getAsJsonObject(dir);
                for (String packetName : dirObj.keySet()) {
                    int id = dirObj.get(packetName).getAsInt();
                    PacketTypeCommon mapped = PacketType.getById(side, state, clientVersion, id);
                    assertNotNull(mapped, "Unmapped vanilla packet " + phase + "/" + dir + " " + packetName
                            + " (id=" + id + ") on " + clientVersion);
                    assertEquals(id, mapped.getId(clientVersion),
                            "Round-trip ID mismatch for " + phase + "/" + dir + " " + packetName + " on " + clientVersion);
                }
            }
        }
    }

    @ParameterizedTest
    @EnumSource(value = ServerVersion.class, names = {"V_1_21_11", "V_26_1", "V_26_2", "V_26_3", "V_26_4"})
    @DisplayName("Block state, block, entity type, and EntityDataSerializer IDs match Mojang reports across 1.21.11-26.3")
    public void testVanillaRegistryIdsMatch(ServerVersion version) {
        ClientVersion cv = version.toClientVersion();
        JsonObject ver = ORACLE_VERSIONS.getAsJsonObject(cv.name());

        JsonObject states = ver.getAsJsonObject("default_block_states");
        assertEquals(states.get("minecraft:stone").getAsInt(), WrappedBlockState.getDefaultState(StateTypes.STONE).getGlobalId(cv));
        assertEquals(states.get("minecraft:water").getAsInt(), WrappedBlockState.getDefaultState(StateTypes.WATER).getGlobalId(cv));
        assertEquals(states.get("minecraft:chest").getAsInt(), WrappedBlockState.getDefaultState(StateTypes.CHEST).getGlobalId(cv));
        assertEquals(states.get("minecraft:copper_bulb").getAsInt(), WrappedBlockState.getDefaultState(StateTypes.COPPER_BULB).getGlobalId(cv));
        assertEquals(states.get("minecraft:copper_chest").getAsInt(), WrappedBlockState.getDefaultState(StateTypes.COPPER_CHEST).getGlobalId(cv));

        JsonObject blocks = ver.getAsJsonObject("block_ids");
        assertEquals(blocks.get("minecraft:chest").getAsInt(), StateTypes.CHEST.getMapped().getId(cv));
        assertEquals(blocks.get("minecraft:copper_chest").getAsInt(), StateTypes.COPPER_CHEST.getMapped().getId(cv));

        JsonObject entities = ver.getAsJsonObject("entity_ids");
        assertEquals(entities.get("minecraft:falling_block").getAsInt(), EntityTypes.FALLING_BLOCK.getId(cv));
        assertEquals(entities.get("minecraft:zombie").getAsInt(), EntityTypes.ZOMBIE.getId(cv));
        assertEquals(entities.get("minecraft:text_display").getAsInt(), EntityTypes.TEXT_DISPLAY.getId(cv));
        assertEquals(entities.get("minecraft:block_display").getAsInt(), EntityTypes.BLOCK_DISPLAY.getId(cv));
        assertEquals(entities.get("minecraft:armor_stand").getAsInt(), EntityTypes.ARMOR_STAND.getId(cv));

        JsonObject serializers = ver.getAsJsonObject("entity_data_serializers");
        assertEquals(serializers.get("BYTE").getAsInt(), EntityDataTypes.BYTE.getId(cv));
        assertEquals(serializers.get("INT").getAsInt(), EntityDataTypes.INT.getId(cv));
        assertEquals(serializers.get("FLOAT").getAsInt(), EntityDataTypes.FLOAT.getId(cv));
        assertEquals(serializers.get("BOOLEAN").getAsInt(), EntityDataTypes.BOOLEAN.getId(cv));
        assertEquals(serializers.get("ROTATIONS").getAsInt(), EntityDataTypes.ROTATION.getId(cv));
        assertEquals(serializers.get("BLOCK_STATE").getAsInt(), EntityDataTypes.BLOCK_STATE.getId(cv));
        assertEquals(serializers.get("OPTIONAL_BLOCK_STATE").getAsInt(), EntityDataTypes.OPTIONAL_BLOCK_STATE.getId(cv));
        assertEquals(serializers.get("VECTOR3").getAsInt(), EntityDataTypes.VECTOR3F.getId(cv));
        assertEquals(serializers.get("QUATERNION").getAsInt(), EntityDataTypes.QUATERNION.getId(cv));
        assertEquals(serializers.get("HUMANOID_ARM").getAsInt(), EntityDataTypes.HUMANOID_ARM.getId(cv));
    }

    @ParameterizedTest
    @EnumSource(value = ServerVersion.class, names = {"V_1_21_11", "V_26_1", "V_26_2", "V_26_3", "V_26_4"})
    @DisplayName("PacketEvents wire bytes match vanilla StreamCodec golden bytes byte-for-byte across 1.21.11-26.3")
    public void testVanillaWireBytesExactMatch(ServerVersion version) throws IOException {
        ClientVersion cv = version.toClientVersion();
        JsonObject ver = ORACLE_VERSIONS.getAsJsonObject(cv.name());
        int copperBulbStateId = ver.getAsJsonObject("default_block_states").get("minecraft:copper_bulb").getAsInt();
        int copperChestBlockId = ver.getAsJsonObject("block_ids").get("minecraft:copper_chest").getAsInt();
        int fallingBlockEntityId = ver.getAsJsonObject("entity_ids").get("minecraft:falling_block").getAsInt();
        JsonObject ser = ver.getAsJsonObject("entity_data_serializers");
        WrappedBlockState bulb = WrappedBlockState.getDefaultState(StateTypes.COPPER_BULB);
        UUID uuid = new UUID(0x0102030405060708L, 0x1112131415161718L);

        byte[] blockUpdateExpected = new VanillaWireEncoder()
                .writeBlockPos(5, 65, -3)
                .writeVarInt(copperBulbStateId)
                .toBytes();
        WrapperPlayServerBlockChange decodedBlock = assertBidirectionalWireMatch(
                "block_update", version, blockUpdateExpected,
                WrapperPlayServerBlockChange.of(new Vector3i(5, 65, -3), bulb),
                () -> new WrapperPlayServerBlockChange(new Vector3i(), 0));
        assertEquals(copperBulbStateId, decodedBlock.getBlockId());

        byte[] addEntityExpected = new VanillaWireEncoder()
                .writeVarInt(42)
                .writeUuid(uuid)
                .writeVarInt(fallingBlockEntityId)
                .writeDouble(1.5)
                .writeDouble(70.0)
                .writeDouble(-2.25)
                .writeByte(0)
                .writeByte(0)
                .writeByte(64)
                .writeByte(64)
                .writeVarInt(copperBulbStateId)
                .toBytes();
        WrapperPlayServerSpawnEntity decodedSpawn = assertBidirectionalWireMatch(
                "add_entity_falling_block", version, addEntityExpected,
                WrapperPlayServerSpawnEntity.builder(42, EntityTypes.FALLING_BLOCK)
                        .uuid(uuid)
                        .position(1.5, 70.0, -2.25)
                        .pitch(0f)
                        .yaw(90f)
                        .headYaw(90f)
                        .fallingBlock(bulb)
                        .build(),
                () -> new WrapperPlayServerSpawnEntity(0, uuid, EntityTypes.FALLING_BLOCK, new Location(0, 0, 0, 0, 0), 0f, 0, null));
        assertEquals(copperBulbStateId, decodedSpawn.getData());

        byte[] levelEventExpected = new VanillaWireEncoder()
                .writeInt(2001)
                .writeBlockPos(1, 2, 3)
                .writeInt(copperBulbStateId)
                .writeBoolean(false)
                .toBytes();
        WrapperPlayServerEffect decodedEffect = assertBidirectionalWireMatch(
                "level_event_block_break", version, levelEventExpected,
                WrapperPlayServerEffect.blockBreak(new Vector3i(1, 2, 3), bulb),
                () -> new WrapperPlayServerEffect(0, new Vector3i(), 0, false));
        assertEquals(copperBulbStateId, decodedEffect.getData());

        byte[] blockEventExpected = new VanillaWireEncoder()
                .writeBlockPos(4, 64, 5)
                .writeByte(1)
                .writeByte(2)
                .writeVarInt(copperChestBlockId)
                .toBytes();
        WrapperPlayServerBlockAction decodedAction = assertBidirectionalWireMatch(
                "block_event_copper_chest", version, blockEventExpected,
                WrapperPlayServerBlockAction.chestOpenCount(new Vector3i(4, 64, 5), StateTypes.COPPER_CHEST, 2),
                () -> new WrapperPlayServerBlockAction(new Vector3i(), 0, 0, 0));
        assertEquals(copperChestBlockId, decodedAction.getBlockTypeId());

        byte[] blockDisplayMetaExpected = new VanillaWireEncoder()
                .writeVarInt(201)
                .writeByte(23)
                .writeVarInt(ser.get("BLOCK_STATE").getAsInt())
                .writeVarInt(copperBulbStateId)
                .writeByte(0xFF)
                .toBytes();
        WrapperPlayServerEntityMetadata decodedBlockMeta = assertBidirectionalWireMatch(
                "set_entity_data_block_display", version, blockDisplayMetaExpected,
                BlockDisplayMetadata.builder().blockState(bulb).toPacket(201),
                () -> new WrapperPlayServerEntityMetadata(0, List.of()));
        assertEquals(copperBulbStateId, decodedBlockMeta.getEntityMetadata().get(0).getValue());

        byte[] textScaleMetaExpected = new VanillaWireEncoder()
                .writeVarInt(202)
                .writeByte(12)
                .writeVarInt(ser.get("VECTOR3").getAsInt())
                .writeFloat(1.5f)
                .writeFloat(1.5f)
                .writeFloat(1.5f)
                .writeByte(0xFF)
                .toBytes();
        assertBidirectionalWireMatch(
                "set_entity_data_text_display_scale", version, textScaleMetaExpected,
                TextDisplayMetadata.builder().scale(1.5f).toPacket(202),
                () -> new WrapperPlayServerEntityMetadata(0, List.of()));

        byte[] armorStandMetaExpected = new VanillaWireEncoder()
                .writeVarInt(203)
                .writeByte(15)
                .writeVarInt(ser.get("BYTE").getAsInt())
                .writeByte(0x01 | 0x10)
                .writeByte(16)
                .writeVarInt(ser.get("ROTATIONS").getAsInt())
                .writeFloat(10f)
                .writeFloat(20f)
                .writeFloat(30f)
                .writeByte(0xFF)
                .toBytes();
        assertBidirectionalWireMatch(
                "set_entity_data_armor_stand", version, armorStandMetaExpected,
                ArmorStandMetadata.builder().small(true).marker(true).headPose(new Vector3f(10f, 20f, 30f)).toPacket(203),
                () -> new WrapperPlayServerEntityMetadata(0, List.of()));

        byte[] playerMainHandMetaExpected = new VanillaWireEncoder()
                .writeVarInt(204)
                .writeByte(15)
                .writeVarInt(ser.get("HUMANOID_ARM").getAsInt())
                .writeVarInt(0)
                .writeByte(0xFF)
                .toBytes();
        assertBidirectionalWireMatch(
                "set_entity_data_player_main_hand", version, playerMainHandMetaExpected,
                PlayerMetadata.builder().mainHand(HumanoidArm.LEFT).toPacket(204),
                () -> new WrapperPlayServerEntityMetadata(0, List.of()));

        byte[] entityStatusExpected = new VanillaWireEncoder()
                .writeInt(101)
                .writeByte(35)
                .toBytes();
        assertBidirectionalWireMatch(
                "entity_event", version, entityStatusExpected,
                WrapperPlayServerEntityStatus.of(101, WrapperPlayServerEntityStatus.Status.PROTECTED_FROM_DEATH),
                () -> new WrapperPlayServerEntityStatus(0, 0));

        byte[] windowPropExpected = new VanillaWireEncoder()
                .writeVarInt(3)
                .writeShort(2)
                .writeShort(100)
                .toBytes();
        assertBidirectionalWireMatch(
                "container_set_data", version, windowPropExpected,
                new WrapperPlayServerWindowProperty((byte) 3, WrapperPlayServerWindowProperty.Property.FURNACE_PROGRESS, 100),
                () -> new WrapperPlayServerWindowProperty((byte) 0, 0, 0));

        byte[] gameEventExpected = new VanillaWireEncoder()
                .writeByte(3)
                .writeFloat(1.0f)
                .toBytes();
        assertBidirectionalWireMatch(
                "game_event", version, gameEventExpected,
                WrapperPlayServerChangeGameState.changeGameMode(GameMode.CREATIVE),
                () -> new WrapperPlayServerChangeGameState(WrapperPlayServerChangeGameState.Reason.NO_RESPAWN_BLOCK_AVAILABLE, 0f));

        byte[] displayObjectiveExpected = new VanillaWireEncoder()
                .writeVarInt(1)
                .writeString("kills")
                .toBytes();
        assertBidirectionalWireMatch(
                "set_display_objective", version, displayObjectiveExpected,
                WrapperPlayServerDisplayScoreboard.sidebar("kills"),
                () -> new WrapperPlayServerDisplayScoreboard(0, ""));

        byte[] removeEntitiesExpected = new VanillaWireEncoder()
                .writeVarInt(3)
                .writeVarInt(10)
                .writeVarInt(20)
                .writeVarInt(30)
                .toBytes();
        assertBidirectionalWireMatch(
                "remove_entities", version, removeEntitiesExpected,
                new WrapperPlayServerDestroyEntities(10, 20, 30),
                () -> new WrapperPlayServerDestroyEntities(new int[0]));

        byte[] bossBarRemoveExpected = new VanillaWireEncoder()
                .writeUuid(uuid)
                .writeVarInt(1)
                .toBytes();
        assertBidirectionalWireMatch(
                "boss_event_remove", version, bossBarRemoveExpected,
                WrapperPlayServerBossBar.remove(uuid),
                () -> new WrapperPlayServerBossBar(uuid, WrapperPlayServerBossBar.Action.REMOVE));

        byte[] keepAliveExpected = new VanillaWireEncoder()
                .writeLong(0x0123456789ABCDEFL)
                .toBytes();
        assertBidirectionalWireMatch(
                "keep_alive_s2c", version, keepAliveExpected,
                new WrapperPlayServerKeepAlive(0x0123456789ABCDEFL),
                () -> new WrapperPlayServerKeepAlive(0L));
        assertBidirectionalWireMatch(
                "keep_alive_c2s", version, keepAliveExpected,
                new WrapperPlayClientKeepAlive(0x0123456789ABCDEFL),
                () -> new WrapperPlayClientKeepAlive(0L));

        VanillaWireEncoder teleportConfirmEncoder = new VanillaWireEncoder().writeVarInt(77);
        if (version.isNewerThanOrEquals(ServerVersion.V_26_3)) {
            teleportConfirmEncoder
                    .writeDouble(0.0)
                    .writeDouble(0.0)
                    .writeDouble(0.0)
                    .writeFloat(0.0f)
                    .writeFloat(0.0f);
        }
        assertBidirectionalWireMatch(
                "accept_teleportation", version, teleportConfirmEncoder.toBytes(),
                WrapperPlayClientTeleportConfirm.builder(77).build(),
                () -> new WrapperPlayClientTeleportConfirm(0));

        byte[] playerActionExpected = new VanillaWireEncoder()
                .writeVarInt(0)
                .writeBlockPos(1, 2, 3)
                .writeByte(2)
                .writeVarInt(9)
                .toBytes();
        assertBidirectionalWireMatch(
                "player_action", version, playerActionExpected,
                WrapperPlayClientPlayerDigging.builder(DiggingAction.START_DIGGING)
                        .blockPosition(new Vector3i(1, 2, 3))
                        .blockFace(BlockFace.NORTH)
                        .sequence(9)
                        .build(),
                () -> new WrapperPlayClientPlayerDigging(DiggingAction.START_DIGGING, new Vector3i(), BlockFace.UP, 0));

        byte[] useItemExpected = new VanillaWireEncoder()
                .writeVarInt(1)
                .writeVarInt(3)
                .writeFloat(45.0f)
                .writeFloat(10.0f)
                .toBytes();
        assertBidirectionalWireMatch(
                "use_item", version, useItemExpected,
                WrapperPlayClientUseItem.builder(InteractionHand.OFF_HAND)
                        .sequence(3)
                        .yaw(45.0f)
                        .pitch(10.0f)
                        .build(),
                () -> new WrapperPlayClientUseItem(InteractionHand.MAIN_HAND, 0, 0f, 0f));
    }

    private static <T extends PacketWrapper<?>> T assertBidirectionalWireMatch(
            String label,
            ServerVersion version,
            byte[] expectedVanillaBytes,
            T sourceWrapper,
            Supplier<T> readerFactory
    ) {
        ByteBuf writeBuf = Unpooled.buffer();
        try {
            sourceWrapper.setBuffer(writeBuf);
            sourceWrapper.setServerVersion(version);
            sourceWrapper.write();
            byte[] actualBytes = new byte[writeBuf.readableBytes()];
            writeBuf.readBytes(actualBytes);
            assertEquals(
                    HEX.formatHex(expectedVanillaBytes),
                    HEX.formatHex(actualBytes),
                    "PE -> Vanilla wire mismatch for " + label + " on " + version
            );
        } finally {
            writeBuf.release();
        }

        ByteBuf readBuf = Unpooled.wrappedBuffer(expectedVanillaBytes);
        try {
            T decoded = readerFactory.get();
            decoded.setBuffer(readBuf);
            decoded.setServerVersion(version);
            decoded.read();
            assertEquals(0, readBuf.readableBytes(),
                    "Vanilla -> PE left " + readBuf.readableBytes() + " trailing byte(s) for " + label + " on " + version);
            return decoded;
        } finally {
            readBuf.release();
        }
    }

    private static final class VanillaWireEncoder {
        private final ByteArrayOutputStream baos = new ByteArrayOutputStream();
        private final DataOutputStream out = new DataOutputStream(baos);

        VanillaWireEncoder writeByte(int v) throws IOException {
            out.writeByte(v);
            return this;
        }

        VanillaWireEncoder writeBoolean(boolean v) throws IOException {
            out.writeBoolean(v);
            return this;
        }

        VanillaWireEncoder writeShort(int v) throws IOException {
            out.writeShort(v);
            return this;
        }

        VanillaWireEncoder writeInt(int v) throws IOException {
            out.writeInt(v);
            return this;
        }

        VanillaWireEncoder writeLong(long v) throws IOException {
            out.writeLong(v);
            return this;
        }

        VanillaWireEncoder writeFloat(float v) throws IOException {
            out.writeFloat(v);
            return this;
        }

        VanillaWireEncoder writeDouble(double v) throws IOException {
            out.writeDouble(v);
            return this;
        }

        VanillaWireEncoder writeVarInt(int value) throws IOException {
            int v = value;
            while ((v & ~0x7F) != 0) {
                out.writeByte((v & 0x7F) | 0x80);
                v >>>= 7;
            }
            out.writeByte(v);
            return this;
        }

        VanillaWireEncoder writeUuid(UUID uuid) throws IOException {
            out.writeLong(uuid.getMostSignificantBits());
            out.writeLong(uuid.getLeastSignificantBits());
            return this;
        }

        VanillaWireEncoder writeString(String s) throws IOException {
            byte[] utf8 = s.getBytes(StandardCharsets.UTF_8);
            writeVarInt(utf8.length);
            out.write(utf8);
            return this;
        }

        VanillaWireEncoder writeBlockPos(int x, int y, int z) throws IOException {
            long packed = (((long) x & 0x3FFFFFFL) << 38)
                    | (((long) z & 0x3FFFFFFL) << 12)
                    | ((long) y & 0xFFFL);
            out.writeLong(packed);
            return this;
        }

        byte[] toBytes() {
            return baos.toByteArray();
        }
    }
}
