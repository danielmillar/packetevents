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
import com.github.retrooper.packetevents.protocol.ConnectionState;
import com.github.retrooper.packetevents.protocol.attribute.Attributes;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.data.builder.ArmorStandMetadata;
import com.github.retrooper.packetevents.protocol.entity.data.builder.BlockDisplayMetadata;
import com.github.retrooper.packetevents.protocol.entity.data.builder.DisplayMetadataBuilder;
import com.github.retrooper.packetevents.protocol.entity.data.builder.PlayerMetadata;
import com.github.retrooper.packetevents.protocol.entity.data.builder.TextDisplayMetadata;
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import com.github.retrooper.packetevents.protocol.item.type.ItemTypes;
import com.github.retrooper.packetevents.protocol.particle.Particle;
import com.github.retrooper.packetevents.protocol.particle.data.ParticleBlockStateData;
import com.github.retrooper.packetevents.protocol.particle.type.ParticleTypes;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.player.DiggingAction;
import com.github.retrooper.packetevents.protocol.player.GameMode;
import com.github.retrooper.packetevents.protocol.player.HumanoidArm;
import com.github.retrooper.packetevents.protocol.player.InteractionHand;
import com.github.retrooper.packetevents.protocol.player.SkinSection;
import com.github.retrooper.packetevents.protocol.player.UserProfile;
import com.github.retrooper.packetevents.protocol.potion.PotionTypes;
import com.github.retrooper.packetevents.protocol.sound.SoundCategory;
import com.github.retrooper.packetevents.protocol.sound.Sounds;
import com.github.retrooper.packetevents.protocol.world.BlockChangeBatch;
import com.github.retrooper.packetevents.protocol.world.BlockFace;
import com.github.retrooper.packetevents.protocol.world.Location;
import com.github.retrooper.packetevents.protocol.world.chunk.BaseChunk;
import com.github.retrooper.packetevents.protocol.world.chunk.impl.v_1_18.Chunk_v1_18;
import com.github.retrooper.packetevents.protocol.world.states.WrappedBlockState;
import com.github.retrooper.packetevents.protocol.world.states.type.StateTypes;
import com.github.retrooper.packetevents.test.base.BaseDummyAPITest;
import com.github.retrooper.packetevents.util.Vector3d;
import com.github.retrooper.packetevents.util.Vector3f;
import com.github.retrooper.packetevents.util.Vector3i;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.configuration.server.WrapperConfigServerResourcePackSend;
import com.github.retrooper.packetevents.wrapper.handshaking.client.WrapperHandshakingClientHandshake;
import com.github.retrooper.packetevents.wrapper.login.client.WrapperLoginClientLoginStart;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientEntityAction;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientInteractEntity;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientPlayerBlockPlacement;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientPlayerDigging;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientPlayerPositionAndRotation;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientUseItem;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerBlockAction;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerBlockChange;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerBossBar;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerChangeGameState;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDestroyEntities;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDisplayScoreboard;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEffect;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityEffect;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityEquipment;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityMetadata;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityRelativeMove;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntitySoundEffect;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityStatus;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityTeleport;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityVelocity;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerMultiBlockChange;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerParticle;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfoUpdate;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerResourcePackSend;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerScoreboardObjective;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSoundEffect;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSpawnEntity;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerUpdateAttributes;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerUpdateScore;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerWindowProperty;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CrossVersionWireMatrixTest extends BaseDummyAPITest {

    private static final List<ServerVersion> BROADCAST_SEQUENCE = List.of(
            ServerVersion.V_1_21_11,
            ServerVersion.V_26_3,
            ServerVersion.V_26_4,
            ServerVersion.V_26_1,
            ServerVersion.V_26_2,
            ServerVersion.V_1_21_11
    );

    @ParameterizedTest
    @EnumSource(value = ServerVersion.class, names = {"V_1_21_11", "V_26_1", "V_26_2", "V_26_3", "V_26_4"})
    @DisplayName("High-traffic Play Server wrappers round-trip with zero trailing bytes across all supported versions")
    public void testHighTrafficPlayServerRoundTripZeroTrailingBytes(ServerVersion version) {
        ClientVersion clientVersion = version.toClientVersion();
        WrappedBlockState bulb = WrappedBlockState.getDefaultState(StateTypes.COPPER_BULB);
        UUID uuid = new UUID(0x1122334455667788L, 0x8877665544332211L);

        WrapperPlayServerSpawnEntity spawn = roundTrip(version,
                WrapperPlayServerSpawnEntity.builder(101, EntityTypes.ZOMBIE)
                        .uuid(uuid)
                        .position(10.5, 64.0, -20.25)
                        .pitch(15.0f)
                        .yaw(90.0f)
                        .headYaw(45.0f)
                        .velocity(0.1, 0.2, -0.1)
                        .build(),
                () -> new WrapperPlayServerSpawnEntity(0, uuid, EntityTypes.PIG, new Location(0, 0, 0, 0, 0), 0f, 0, null));
        assertEquals(101, spawn.getEntityId());
        assertEquals(EntityTypes.ZOMBIE, spawn.getEntityType());

        WrapperPlayServerSpawnEntity falling = roundTrip(version,
                WrapperPlayServerSpawnEntity.builder(102, EntityTypes.FALLING_BLOCK)
                        .uuid(uuid)
                        .position(1.0, 70.0, 2.0)
                        .fallingBlock(bulb)
                        .build(),
                () -> new WrapperPlayServerSpawnEntity(0, uuid, EntityTypes.FALLING_BLOCK, new Location(0, 0, 0, 0, 0), 0f, 0, null));
        assertEquals(bulb.getGlobalId(clientVersion), falling.getData());

        WrapperPlayServerBlockChange blockChange = roundTrip(version,
                WrapperPlayServerBlockChange.of(new Vector3i(5, 65, -3), bulb),
                () -> new WrapperPlayServerBlockChange(new Vector3i(0, 0, 0), 0));
        assertEquals(bulb.getGlobalId(clientVersion), blockChange.getBlockId());

        List<PacketWrapper<?>> multiPackets = BlockChangeBatch.builder()
                .set(1, 64, 2, bulb)
                .set(3, 64, 4, StateTypes.STONE)
                .buildPackets();
        assertEquals(1, multiPackets.size());
        WrapperPlayServerMultiBlockChange multiSource = assertInstanceOf(WrapperPlayServerMultiBlockChange.class, multiPackets.get(0));
        WrapperPlayServerMultiBlockChange multi = roundTrip(version, multiSource,
                () -> new WrapperPlayServerMultiBlockChange(new Vector3i(0, 0, 0), false, new WrapperPlayServerMultiBlockChange.EncodedBlock[0]));
        assertEquals(2, multi.getBlocks().length);

        WrapperPlayServerEffect effect = roundTrip(version,
                WrapperPlayServerEffect.blockBreak(new Vector3i(1, 2, 3), bulb),
                () -> new WrapperPlayServerEffect(0, new Vector3i(0, 0, 0), 0, false));
        assertEquals(WrapperPlayServerEffect.LevelEvent.PARTICLES_AND_SOUND_DESTROY_BLOCK, effect.getType());
        assertEquals(bulb.getGlobalId(clientVersion), effect.getData());

        WrapperPlayServerBlockAction blockAction = roundTrip(version,
                WrapperPlayServerBlockAction.chestOpenCount(new Vector3i(4, 64, 5), StateTypes.CHEST, 2),
                () -> new WrapperPlayServerBlockAction(new Vector3i(0, 0, 0), 0, 0, 0));
        assertEquals(StateTypes.CHEST.getMapped().getId(clientVersion), blockAction.getBlockTypeId());

        WrapperPlayServerParticle particle = roundTrip(version,
                WrapperPlayServerParticle.builder(new Particle<>(ParticleTypes.BLOCK, new ParticleBlockStateData(bulb)))
                        .position(1.5, 65.0, 2.5)
                        .offset(0.2f, 0.3f, 0.4f)
                        .maxSpeed(0.05f)
                        .count(8)
                        .longDistance(true)
                        .build(),
                () -> new WrapperPlayServerParticle(new Particle<>(ParticleTypes.FLAME), false, new Vector3d(), new Vector3f(), 0f, 0));
        assertEquals(8, particle.getParticleCount());
        assertEquals(bulb.getGlobalId(clientVersion), ((ParticleBlockStateData) particle.getParticle().getData()).getBlockState().getGlobalId(clientVersion));

        WrapperPlayServerSoundEffect sound = roundTrip(version,
                WrapperPlayServerSoundEffect.builder(Sounds.ENTITY_EXPERIENCE_ORB_PICKUP)
                        .category(SoundCategory.PLAYER)
                        .position(8, 64, 16)
                        .volume(1.0f)
                        .pitch(1.2f)
                        .seed(12345L)
                        .build(),
                () -> new WrapperPlayServerSoundEffect(Sounds.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.MASTER, new Vector3i(), 1f, 1f));
        assertEquals(1.2f, sound.getPitch());

        WrapperPlayServerEntitySoundEffect entitySound = roundTrip(version,
                WrapperPlayServerEntitySoundEffect.builder(Sounds.ENTITY_PLAYER_LEVELUP, 101)
                        .category(SoundCategory.PLAYER)
                        .volume(0.8f)
                        .pitch(1.0f)
                        .seed(99L)
                        .build(),
                () -> new WrapperPlayServerEntitySoundEffect(Sounds.ENTITY_PLAYER_LEVELUP, SoundCategory.MASTER, 0, 1f, 1f));
        assertEquals(101, entitySound.getEntityId());

        WrapperPlayServerEntityEffect entityEffect = roundTrip(version,
                WrapperPlayServerEntityEffect.builder(101, PotionTypes.SPEED)
                        .amplifier(1)
                        .infiniteDuration()
                        .ambient(true)
                        .showParticles(true)
                        .showIcon(true)
                        .blend(true)
                        .build(),
                () -> new WrapperPlayServerEntityEffect(0, PotionTypes.SPEED, 0, 0, (byte) 0));
        assertEquals(-1, entityEffect.getEffectDurationTicks());
        assertTrue(entityEffect.isBlend());

        WrapperPlayServerEntityEquipment equipment = roundTrip(version,
                WrapperPlayServerEntityEquipment.builder(101)
                        .mainHand(ItemStack.builder().type(ItemTypes.DIAMOND_SWORD).amount(1).build())
                        .helmet(ItemStack.builder().type(ItemTypes.IRON_HELMET).amount(1).build())
                        .build(),
                () -> new WrapperPlayServerEntityEquipment(0, List.of()));
        assertEquals(2, equipment.getEquipment().size());

        WrapperPlayServerEntityStatus status = roundTrip(version,
                WrapperPlayServerEntityStatus.of(101, WrapperPlayServerEntityStatus.Status.PROTECTED_FROM_DEATH),
                () -> new WrapperPlayServerEntityStatus(0, 0));
        assertEquals(WrapperPlayServerEntityStatus.Status.PROTECTED_FROM_DEATH, status.getStatus());

        WrapperPlayServerEntityMetadata textMeta = roundTrip(version,
                TextDisplayMetadata.builder()
                        .glowing(true)
                        .billboard(DisplayMetadataBuilder.Billboard.CENTER)
                        .scale(1.5f)
                        .text(Component.text("Hello"))
                        .shadow(true)
                        .toPacket(200),
                () -> new WrapperPlayServerEntityMetadata(0, List.of()));
        assertEquals(200, textMeta.getEntityId());
        assertTrue(textMeta.getEntityMetadata().size() >= 5);

        WrapperPlayServerEntityMetadata blockMeta = roundTrip(version,
                BlockDisplayMetadata.builder().blockState(bulb).toPacket(201),
                () -> new WrapperPlayServerEntityMetadata(0, List.of()));
        assertEquals(bulb.getGlobalId(clientVersion), blockMeta.getEntityMetadata().get(0).getValue());

        WrapperPlayServerEntityMetadata armorMeta = roundTrip(version,
                ArmorStandMetadata.builder().small(true).marker(true).headPose(new Vector3f(10f, 20f, 30f)).toPacket(202),
                () -> new WrapperPlayServerEntityMetadata(0, List.of()));
        assertEquals(2, armorMeta.getEntityMetadata().size());

        WrapperPlayServerEntityMetadata playerMeta = roundTrip(version,
                PlayerMetadata.builder()
                        .mainHand(HumanoidArm.LEFT)
                        .allSkinSections()
                        .skinSection(SkinSection.CAPE, false)
                        .absorption(4.0f)
                        .toPacket(203),
                () -> new WrapperPlayServerEntityMetadata(0, List.of()));
        assertEquals(3, playerMeta.getEntityMetadata().size());

        WrapperPlayServerBossBar bossBar = roundTrip(version,
                WrapperPlayServerBossBar.add(uuid)
                        .title(Component.text("Dragon"))
                        .health(0.5f)
                        .color(BossBar.Color.PURPLE)
                        .overlay(BossBar.Overlay.NOTCHED_12)
                        .darkenScreen(true)
                        .build(),
                () -> new WrapperPlayServerBossBar(uuid, WrapperPlayServerBossBar.Action.REMOVE));
        assertEquals(WrapperPlayServerBossBar.Action.ADD, bossBar.getAction());
        assertEquals(0.5f, bossBar.getHealth());

        WrapperPlayServerTeams teams = roundTrip(version,
                WrapperPlayServerTeams.create("blue")
                        .displayName(Component.text("Blue"))
                        .color(NamedTextColor.BLUE)
                        .entities("Steve", "Alex")
                        .build(),
                () -> new WrapperPlayServerTeams("blue", WrapperPlayServerTeams.TeamMode.REMOVE, (WrapperPlayServerTeams.ScoreBoardTeamInfo) null));
        assertEquals(List.of("Steve", "Alex"), teams.getPlayers());

        WrapperPlayServerScoreboardObjective objective = roundTrip(version,
                WrapperPlayServerScoreboardObjective.create("score")
                        .displayName(Component.text("Score"))
                        .renderType(WrapperPlayServerScoreboardObjective.RenderType.INTEGER)
                        .build(),
                () -> new WrapperPlayServerScoreboardObjective("score", WrapperPlayServerScoreboardObjective.ObjectiveMode.REMOVE, null, null));
        assertEquals("score", objective.getName());

        WrapperPlayServerDisplayScoreboard displayScoreboard = roundTrip(version,
                WrapperPlayServerDisplayScoreboard.sidebar("score"),
                () -> new WrapperPlayServerDisplayScoreboard(0, ""));
        assertEquals("score", displayScoreboard.getScoreName());

        WrapperPlayServerUpdateScore updateScore = roundTrip(version,
                WrapperPlayServerUpdateScore.set("Steve", "score", 42)
                        .displayName(Component.text("Steve"))
                        .build(),
                () -> new WrapperPlayServerUpdateScore("", WrapperPlayServerUpdateScore.Action.CREATE_OR_UPDATE_ITEM, "", Optional.of(0)));
        assertEquals(42, updateScore.getValue().orElseThrow());

        WrapperPlayServerChangeGameState gameState = roundTrip(version,
                WrapperPlayServerChangeGameState.changeGameMode(GameMode.CREATIVE),
                () -> new WrapperPlayServerChangeGameState(WrapperPlayServerChangeGameState.Reason.NO_RESPAWN_BLOCK_AVAILABLE, 0f));
        assertEquals(WrapperPlayServerChangeGameState.Reason.CHANGE_GAME_MODE, gameState.getReason());

        WrapperPlayServerWindowProperty windowProp = roundTrip(version,
                new WrapperPlayServerWindowProperty((byte) 3, WrapperPlayServerWindowProperty.Property.FURNACE_PROGRESS, 100),
                () -> new WrapperPlayServerWindowProperty((byte) 0, 0, 0));
        assertEquals(100, windowProp.getValue());

        WrapperPlayServerResourcePackSend pack = roundTrip(version,
                WrapperPlayServerResourcePackSend.builder("https://example.com/pack.zip")
                        .hash("0123456789abcdef0123456789abcdef01234567")
                        .required(true)
                        .prompt(Component.text("Accept?"))
                        .build(),
                () -> new WrapperPlayServerResourcePackSend(uuid, "", "", false, null));
        assertEquals("https://example.com/pack.zip", pack.getUrl());

        WrapperPlayServerPlayerInfoUpdate info = roundTrip(version,
                WrapperPlayServerPlayerInfoUpdate.addPlayer(new UserProfile(uuid, "Steve"))
                        .gameMode(GameMode.SURVIVAL)
                        .latency(25)
                        .listed(true)
                        .displayName(Component.text("Steve"))
                        .build(),
                () -> new WrapperPlayServerPlayerInfoUpdate(WrapperPlayServerPlayerInfoUpdate.Action.ADD_PLAYER, List.of()));
        assertEquals(1, info.getEntries().size());
        assertEquals(25, info.getEntries().get(0).getLatency());

        WrapperPlayServerUpdateAttributes attributes = roundTrip(version,
                WrapperPlayServerUpdateAttributes.builder(101)
                        .attribute(Attributes.MOVEMENT_SPEED, 0.15)
                        .build(),
                () -> new WrapperPlayServerUpdateAttributes(0, List.of()));
        assertEquals(1, attributes.getProperties().size());

        WrapperPlayServerEntityTeleport teleport = roundTrip(version,
                WrapperPlayServerEntityTeleport.builder(101)
                        .location(new Location(1.0, 64.0, 2.0, 90f, 15f))
                        .onGround(true)
                        .build(),
                () -> new WrapperPlayServerEntityTeleport(0, new Location(0, 0, 0, 0, 0), false));
        assertEquals(101, teleport.getEntityId());

        WrapperPlayServerEntityVelocity velocity = roundTrip(version,
                new WrapperPlayServerEntityVelocity(101, new Vector3d(0.25, 0.5, -0.25)),
                () -> new WrapperPlayServerEntityVelocity(0, new Vector3d()));
        assertEquals(101, velocity.getEntityId());

        WrapperPlayServerEntityRelativeMove move = roundTrip(version,
                WrapperPlayServerEntityRelativeMove.builder(101).delta(0.5, 0.0, -0.5).onGround(true).build(),
                () -> new WrapperPlayServerEntityRelativeMove(0, 0, 0, 0, false));
        assertEquals(101, move.getEntityId());

        WrapperPlayServerDestroyEntities destroy = roundTrip(version,
                new WrapperPlayServerDestroyEntities(101, 102, 103),
                () -> new WrapperPlayServerDestroyEntities(new int[0]));
        assertEquals(3, destroy.getEntityIds().length);
    }

    @ParameterizedTest
    @EnumSource(value = ServerVersion.class, names = {"V_1_21_11", "V_26_1", "V_26_2", "V_26_3", "V_26_4"})
    @DisplayName("Play Client and other-phase wrappers round-trip with zero trailing bytes across all supported versions")
    public void testPlayClientAndOtherPhaseRoundTripZeroTrailingBytes(ServerVersion version) {
        UUID uuid = new UUID(0xAABBCCDD11223344L, 0x556677889900AABBL);

        WrapperPlayClientInteractEntity interact = roundTrip(version,
                WrapperPlayClientInteractEntity.builder(55)
                        .action(WrapperPlayClientInteractEntity.InteractAction.ATTACK)
                        .sneaking(true)
                        .build(),
                () -> new WrapperPlayClientInteractEntity(0, WrapperPlayClientInteractEntity.InteractAction.ATTACK, null, Optional.empty(), Optional.empty()));
        assertEquals(55, interact.getEntityId());

        WrapperPlayClientPlayerBlockPlacement placement = roundTrip(version,
                WrapperPlayClientPlayerBlockPlacement.builder(10, 64, 20)
                        .hand(InteractionHand.MAIN_HAND)
                        .face(BlockFace.UP)
                        .cursorPosition(new Vector3f(0.5f, 1.0f, 0.5f))
                        .insideBlock(false)
                        .sequence(7)
                        .build(),
                () -> new WrapperPlayClientPlayerBlockPlacement(InteractionHand.MAIN_HAND, new Vector3i(), BlockFace.UP, new Vector3f(), null, false, 0));
        assertEquals(7, placement.getSequence());

        WrapperPlayClientPlayerDigging digging = roundTrip(version,
                WrapperPlayClientPlayerDigging.builder(DiggingAction.START_DIGGING)
                        .blockPosition(new Vector3i(1, 2, 3))
                        .blockFace(BlockFace.NORTH)
                        .sequence(9)
                        .build(),
                () -> new WrapperPlayClientPlayerDigging(DiggingAction.START_DIGGING, new Vector3i(), BlockFace.UP, 0));
        assertEquals(9, digging.getSequence());

        WrapperPlayClientPlayerPositionAndRotation posRot = roundTrip(version,
                WrapperPlayClientPlayerPositionAndRotation.builder()
                        .position(12.5, 65.0, -4.5)
                        .yaw(180f)
                        .pitch(-10f)
                        .onGround(true)
                        .build(),
                () -> new WrapperPlayClientPlayerPositionAndRotation(new Location(0, 0, 0, 0, 0), false));
        assertEquals(12.5, posRot.getLocation().getX());

        WrapperPlayClientUseItem useItem = roundTrip(version,
                WrapperPlayClientUseItem.builder(InteractionHand.OFF_HAND)
                        .sequence(3)
                        .yaw(45f)
                        .pitch(10f)
                        .build(),
                () -> new WrapperPlayClientUseItem(InteractionHand.MAIN_HAND, 0, 0f, 0f));
        assertEquals(InteractionHand.OFF_HAND, useItem.getHand());

        WrapperPlayClientEntityAction entityAction = roundTrip(version,
                new WrapperPlayClientEntityAction(10, WrapperPlayClientEntityAction.Action.START_SPRINTING, 0),
                () -> new WrapperPlayClientEntityAction(0, WrapperPlayClientEntityAction.Action.START_SPRINTING, 0));
        assertEquals(WrapperPlayClientEntityAction.Action.START_SPRINTING, entityAction.getAction());

        WrapperConfigServerResourcePackSend configPack = roundTrip(version,
                WrapperConfigServerResourcePackSend.builder("https://example.com/config-pack.zip")
                        .hash("abcdef0123456789abcdef0123456789abcdef01")
                        .required(false)
                        .build(),
                () -> new WrapperConfigServerResourcePackSend(uuid, "", "", false, null));
        assertEquals("https://example.com/config-pack.zip", configPack.getUrl());

        WrapperLoginClientLoginStart loginStart = roundTrip(version,
                WrapperLoginClientLoginStart.builder("Alex")
                        .playerUUID(uuid)
                        .build(),
                () -> new WrapperLoginClientLoginStart(version.toClientVersion(), "", null, null));
        assertEquals("Alex", loginStart.getUsername());

        WrapperHandshakingClientHandshake handshake = roundTrip(version,
                WrapperHandshakingClientHandshake.builder(version.toClientVersion(), "play.example.com")
                        .serverPort(25565)
                        .build(),
                () -> new WrapperHandshakingClientHandshake(0, "", 0, ConnectionState.STATUS));
        assertEquals(version.getProtocolVersion(), handshake.getProtocolVersion());
    }

    @Test
    @DisplayName("Single wrapper instances broadcast across 1.21.11 -> 26.3 -> 26.1 -> 26.2 -> 1.21.11 without baking IDs")
    public void testSingleWrapperBroadcastAcrossVersionsWithoutStatePoisoning() {
        WrappedBlockState bulb = WrappedBlockState.getDefaultState(StateTypes.COPPER_BULB);
        UUID uuid = new UUID(1L, 2L);

        WrapperPlayServerBlockChange sharedBlockChange = WrapperPlayServerBlockChange.of(new Vector3i(5, 64, 5), bulb);
        WrapperPlayServerSpawnEntity sharedFalling = WrapperPlayServerSpawnEntity.builder(77, EntityTypes.FALLING_BLOCK)
                .uuid(uuid)
                .position(1, 65, 1)
                .fallingBlock(bulb)
                .build();
        WrapperPlayServerEffect sharedEffect = WrapperPlayServerEffect.blockBreak(new Vector3i(2, 64, 2), bulb);
        WrapperPlayServerBlockAction sharedAction = WrapperPlayServerBlockAction.chestOpenCount(new Vector3i(3, 64, 3), StateTypes.COPPER_CHEST, 1);
        WrapperPlayServerParticle sharedParticle = WrapperPlayServerParticle.builder(
                        new Particle<>(ParticleTypes.BLOCK, new ParticleBlockStateData(bulb)))
                .position(1, 64, 1)
                .count(4)
                .build();
        WrapperPlayServerEntityMetadata sharedMetadata = BlockDisplayMetadata.builder()
                .blockState(bulb)
                .toPacket(88);

        for (ServerVersion version : BROADCAST_SEQUENCE) {
            ClientVersion clientVersion = version.toClientVersion();
            int expectedBulbId = bulb.getGlobalId(clientVersion);
            int expectedChestTypeId = StateTypes.COPPER_CHEST.getMapped().getId(clientVersion);

            WrapperPlayServerBlockChange bc = roundTrip(version, sharedBlockChange,
                    () -> new WrapperPlayServerBlockChange(new Vector3i(), 0));
            assertEquals(expectedBulbId, bc.getBlockId(), "BlockChange mismatch on " + version);

            WrapperPlayServerSpawnEntity fb = roundTrip(version, sharedFalling,
                    () -> new WrapperPlayServerSpawnEntity(0, uuid, EntityTypes.FALLING_BLOCK, new Location(0, 0, 0, 0, 0), 0f, 0, null));
            assertEquals(expectedBulbId, fb.getData(), "SpawnEntity fallingBlock mismatch on " + version);

            WrapperPlayServerEffect ef = roundTrip(version, sharedEffect,
                    () -> new WrapperPlayServerEffect(0, new Vector3i(), 0, false));
            assertEquals(expectedBulbId, ef.getData(), "Effect blockBreak mismatch on " + version);

            WrapperPlayServerBlockAction ba = roundTrip(version, sharedAction,
                    () -> new WrapperPlayServerBlockAction(new Vector3i(), 0, 0, 0));
            assertEquals(expectedChestTypeId, ba.getBlockTypeId(), "BlockAction mismatch on " + version);

            WrapperPlayServerParticle pt = roundTrip(version, sharedParticle,
                    () -> new WrapperPlayServerParticle(new Particle<>(ParticleTypes.FLAME), false, new Vector3d(), new Vector3f(), 0f, 0));
            assertEquals(expectedBulbId, ((ParticleBlockStateData) pt.getParticle().getData()).getBlockState().getGlobalId(clientVersion),
                    "ParticleBlockStateData mismatch on " + version);

            WrapperPlayServerEntityMetadata md = roundTrip(version, sharedMetadata,
                    () -> new WrapperPlayServerEntityMetadata(0, List.of()));
            List<EntityData<?>> entries = md.getEntityMetadata();
            assertEquals(1, entries.size(), "EntityMetadata entry count mismatch on " + version);
            assertEquals(expectedBulbId, entries.get(0).getValue(), "BlockDisplayMetadata mismatch on " + version);
        }
    }

    @Test
    @DisplayName("Chunk_v1_18 broadcasts across all 4 supported versions with zero trailing bytes and exact remapped IDs")
    public void testChunkSectionCrossVersionBroadcastMatrix() {
        Chunk_v1_18 section = (Chunk_v1_18) BaseChunk.create(ClientVersion.V_1_21_11);
        WrappedBlockState bulb = WrappedBlockState.getDefaultState(StateTypes.COPPER_BULB);
        WrappedBlockState water = WrappedBlockState.getDefaultState(StateTypes.WATER);
        WrappedBlockState stone = WrappedBlockState.getDefaultState(StateTypes.STONE);

        section.set(1, 2, 3, bulb);
        section.set(4, 5, 6, water);
        section.set(7, 8, 9, stone);

        for (ServerVersion version : BROADCAST_SEQUENCE) {
            ClientVersion clientVersion = version.toClientVersion();
            ByteBuf buf = Unpooled.buffer();
            try {
                PacketWrapper<?> writer = PacketWrapper.createUniversalPacketWrapper(buf);
                writer.setServerVersion(version);
                Chunk_v1_18.write(writer, section);
                assertTrue(buf.readableBytes() > 0, "Empty chunk output on " + version);

                PacketWrapper<?> reader = PacketWrapper.createUniversalPacketWrapper(buf);
                reader.setServerVersion(version);
                Chunk_v1_18 decoded = Chunk_v1_18.read(reader);
                assertEquals(0, buf.readableBytes(), "Trailing bytes after Chunk_v1_18 read on " + version);

                assertEquals(0, decoded.getBlockId(0, 0, 0), "Air cell corrupted on " + version);
                assertEquals(bulb.getGlobalId(clientVersion), decoded.getBlockId(1, 2, 3), "COPPER_BULB mismatch on " + version);
                assertEquals(water.getGlobalId(clientVersion), decoded.getBlockId(4, 5, 6), "WATER mismatch on " + version);
                assertEquals(stone.getGlobalId(clientVersion), decoded.getBlockId(7, 8, 9), "STONE mismatch on " + version);
                assertEquals(3, decoded.getBlockCount(), "blockCount mismatch on " + version);
                int expectedFluidCount = version.isNewerThanOrEquals(ServerVersion.V_26_1) ? 1 : 0;
                assertEquals(expectedFluidCount, decoded.getFluidCount(), "fluidCount mismatch on " + version);
            } finally {
                buf.release();
            }
        }
    }

    private static <T extends PacketWrapper<?>> T roundTrip(ServerVersion version, T source, Supplier<T> readerFactory) {
        ByteBuf buf = Unpooled.buffer();
        try {
            source.setBuffer(buf);
            source.setServerVersion(version);
            source.write();
            assertTrue(buf.readableBytes() > 0, source.getClass().getSimpleName() + " wrote 0 bytes on " + version);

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
