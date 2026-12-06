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
import com.github.retrooper.packetevents.protocol.attribute.Attributes;
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import com.github.retrooper.packetevents.protocol.item.type.ItemTypes;
import com.github.retrooper.packetevents.protocol.particle.type.ParticleTypes;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.player.EquipmentSlot;
import com.github.retrooper.packetevents.protocol.player.GameMode;
import com.github.retrooper.packetevents.protocol.player.UserProfile;
import com.github.retrooper.packetevents.protocol.potion.PotionTypes;
import com.github.retrooper.packetevents.protocol.sound.SoundCategory;
import com.github.retrooper.packetevents.protocol.sound.Sounds;
import com.github.retrooper.packetevents.protocol.world.BlockFace;
import com.github.retrooper.packetevents.protocol.world.Location;
import com.github.retrooper.packetevents.protocol.world.states.WrappedBlockState;
import com.github.retrooper.packetevents.protocol.world.states.type.StateTypes;
import com.github.retrooper.packetevents.test.base.BaseDummyAPITest;
import com.github.retrooper.packetevents.util.Vector3d;
import com.github.retrooper.packetevents.util.Vector3f;
import com.github.retrooper.packetevents.util.Vector3i;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.TitlePacketBuilder;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerBlockAction;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerBossBar;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerChangeGameState;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDisplayScoreboard;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEffect;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityEffect;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityEquipment;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntitySoundEffect;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityStatus;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerParticle;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfoUpdate;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerResourcePackSend;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerScoreboardObjective;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetTitleSubtitle;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetTitleText;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetTitleTimes;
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

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class PlayServerBuildersTest extends BaseDummyAPITest {

    @Test
    @DisplayName("Action-packet builders produce valid BossBar, Teams, Scoreboard, PlayerInfoUpdate, and Title packets")
    public void testActionPacketBuilders() {
        UUID barId = UUID.randomUUID();
        WrapperPlayServerBossBar bar = WrapperPlayServerBossBar.add(barId)
                .title(Component.text("Boss"))
                .health(0.75f)
                .color(BossBar.Color.RED)
                .overlay(BossBar.Overlay.NOTCHED_10)
                .darkenScreen(true)
                .createWorldFog(true)
                .build();
        assertEquals(WrapperPlayServerBossBar.Action.ADD, bar.getAction());
        assertEquals(0.75f, bar.getHealth());
        assertEquals(EnumSet.of(BossBar.Flag.DARKEN_SCREEN, BossBar.Flag.CREATE_WORLD_FOG), bar.getFlags());
        assertEquals(WrapperPlayServerBossBar.Action.REMOVE, WrapperPlayServerBossBar.remove(barId).getAction());

        WrapperPlayServerTeams team = WrapperPlayServerTeams.create("red")
                .displayName(Component.text("Red"))
                .prefix(Component.text("[R] "))
                .color(NamedTextColor.RED)
                .friendlyFire(false)
                .canSeeFriendlyInvisibles(true)
                .entities("Alice", "Bob")
                .build();
        assertEquals(WrapperPlayServerTeams.TeamMode.CREATE, team.getTeamMode());
        assertEquals(WrapperPlayServerTeams.OptionData.FRIENDLY_CAN_SEE_INVISIBLE, team.getTeamInfo().orElseThrow().getOptionData());
        assertEquals(List.of("Alice", "Bob"), team.getPlayers());

        WrapperPlayServerScoreboardObjective obj = WrapperPlayServerScoreboardObjective.create("kills")
                .displayName(Component.text("Kills"))
                .renderType(WrapperPlayServerScoreboardObjective.RenderType.INTEGER)
                .build();
        assertEquals(WrapperPlayServerScoreboardObjective.ObjectiveMode.CREATE, obj.getMode());
        assertEquals(WrapperPlayServerScoreboardObjective.ObjectiveMode.REMOVE,
                WrapperPlayServerScoreboardObjective.remove("kills").getMode());

        assertEquals(1, WrapperPlayServerDisplayScoreboard.sidebar("kills").getPosition());
        assertEquals(3 + 12, WrapperPlayServerDisplayScoreboard.sidebarTeam(NamedTextColor.RED, "kills").getPosition());

        UserProfile profile = new UserProfile(UUID.randomUUID(), "FakePlayer");
        WrapperPlayServerPlayerInfoUpdate info = WrapperPlayServerPlayerInfoUpdate.addPlayer(profile)
                .listed(true)
                .gameMode(GameMode.ADVENTURE)
                .latency(42)
                .displayName(Component.text("NPC"))
                .build();
        assertEquals(EnumSet.of(
                WrapperPlayServerPlayerInfoUpdate.Action.ADD_PLAYER,
                WrapperPlayServerPlayerInfoUpdate.Action.UPDATE_LISTED,
                WrapperPlayServerPlayerInfoUpdate.Action.UPDATE_GAME_MODE,
                WrapperPlayServerPlayerInfoUpdate.Action.UPDATE_LATENCY,
                WrapperPlayServerPlayerInfoUpdate.Action.UPDATE_DISPLAY_NAME
        ), info.getActions());
        assertEquals(1, info.getEntries().size());
        assertEquals(42, info.getEntries().get(0).getLatency());

        List<PacketWrapper<?>> titlePackets = TitlePacketBuilder.builder()
                .times(10, 40, 10)
                .subtitle(Component.text("Sub"))
                .title(Component.text("Main"))
                .buildPackets();
        assertEquals(3, titlePackets.size());
        assertInstanceOf(WrapperPlayServerSetTitleTimes.class, titlePackets.get(0));
        assertInstanceOf(WrapperPlayServerSetTitleSubtitle.class, titlePackets.get(1));
        assertInstanceOf(WrapperPlayServerSetTitleText.class, titlePackets.get(2));
    }

    @Test
    @DisplayName("High-traffic Play Server builders apply defaults and typed helpers")
    public void testHighTrafficBuilders() {
        Location loc = new Location(1.5, 64.0, -3.5, 90f, 15f);
        WrapperPlayServerSpawnEntity spawn = WrapperPlayServerSpawnEntity.builder(42, EntityTypes.FALLING_BLOCK)
                .location(loc)
                .fallingBlock(StateTypes.SAND)
                .build();
        assertEquals(42, spawn.getEntityId());
        assertEquals(90f, spawn.getHeadYaw());
        assertEquals(WrappedBlockState.getDefaultState(StateTypes.SAND).getGlobalId(), spawn.getData());
        assertTrue(spawn.getUUID().isPresent());

        WrapperPlayServerParticle particle = WrapperPlayServerParticle.builder(ParticleTypes.FLAME)
                .position(1, 2, 3)
                .offset(0.5f)
                .count(10)
                .build();
        assertEquals(new Vector3d(1, 2, 3), particle.getPosition());
        assertEquals(new Vector3f(0.5f, 0.5f, 0.5f), particle.getOffset());
        assertEquals(10, particle.getParticleCount());

        WrapperPlayServerSoundEffect sound = WrapperPlayServerSoundEffect.builder(Sounds.ENTITY_EXPERIENCE_ORB_PICKUP)
                .position(5, 65, 5)
                .pitch(1.2f)
                .build();
        assertEquals(SoundCategory.MASTER, sound.getSoundCategory());
        assertEquals(1.0f, sound.getVolume());
        assertEquals(1.2f, sound.getPitch());

        WrapperPlayServerEntitySoundEffect entitySound = WrapperPlayServerEntitySoundEffect.builder(
                        Sounds.ENTITY_EXPERIENCE_ORB_PICKUP, 7)
                .category(SoundCategory.PLAYER)
                .build();
        assertEquals(7, entitySound.getEntityId());
        assertEquals(SoundCategory.PLAYER, entitySound.getSoundCategory());

        WrapperPlayServerEntityEffect effect = WrapperPlayServerEntityEffect.builder(7, PotionTypes.SPEED)
                .amplifier(1)
                .infiniteDuration()
                .ambient(true)
                .showParticles(false)
                .showIcon(true)
                .blend(true)
                .build();
        assertEquals(-1, effect.getEffectDurationTicks());
        assertTrue(effect.isAmbient());
        assertFalse(effect.isVisible());
        assertTrue(effect.isShowIcon());
        assertTrue(effect.isBlend());

        WrapperPlayServerEntityEquipment equip = WrapperPlayServerEntityEquipment.builder(7)
                .mainHand(ItemStack.builder().type(ItemTypes.DIAMOND_SWORD).build())
                .helmet(ItemStack.builder().type(ItemTypes.DIAMOND_HELMET).build())
                .build();
        assertEquals(2, equip.getEquipment().size());
        assertEquals(EquipmentSlot.MAIN_HAND, equip.getEquipment().get(0).getSlot());
        assertEquals(EquipmentSlot.HELMET, equip.getEquipment().get(1).getSlot());

        WrapperPlayServerUpdateAttributes attrs = WrapperPlayServerUpdateAttributes.builder(7)
                .attribute(Attributes.MAX_HEALTH, 40.0)
                .build();
        assertEquals(1, attrs.getProperties().size());
        assertEquals(40.0, attrs.getProperties().get(0).getValue());

        WrapperPlayServerUpdateScore score = WrapperPlayServerUpdateScore.set("Alice", "kills", 9)
                .displayName(Component.text("Alice"))
                .build();
        assertEquals(9, score.getValue().orElseThrow());

        WrapperPlayServerResourcePackSend pack = WrapperPlayServerResourcePackSend.builder("https://example.com/pack.zip")
                .required(true)
                .prompt(Component.text("Please accept"))
                .build();
        assertTrue(pack.isRequired());
        assertEquals("https://example.com/pack.zip", pack.getUrl());
    }

    @Test
    @DisplayName("Typed protocol constants match vanilla 26.3 values")
    public void testTypedProtocolConstants() {
        WrapperPlayServerEntityStatus totem = WrapperPlayServerEntityStatus.of(5, WrapperPlayServerEntityStatus.Status.PROTECTED_FROM_DEATH);
        assertEquals(35, totem.getStatus());

        WrapperPlayServerEffect blockBreak = WrapperPlayServerEffect.blockBreak(new Vector3i(1, 2, 3), StateTypes.STONE);
        assertEquals(2001, blockBreak.getType());
        assertEquals(WrappedBlockState.getDefaultState(StateTypes.STONE).getGlobalId(), blockBreak.getData());

        WrapperPlayServerBlockAction chest = WrapperPlayServerBlockAction.chestOpenCount(new Vector3i(1, 2, 3), StateTypes.CHEST, 2);
        assertEquals(1, chest.getActionId());
        assertEquals(2, chest.getActionData());

        WrapperPlayServerBlockAction bell = WrapperPlayServerBlockAction.bellRing(new Vector3i(1, 2, 3), BlockFace.NORTH);
        assertEquals(BlockFace.NORTH.getFaceValue(), bell.getActionData());

        assertEquals(2, WrapperPlayServerWindowProperty.Property.FURNACE_PROGRESS);
        assertEquals(0, WrapperPlayServerWindowProperty.Property.LECTERN_PAGE);

        WrapperPlayServerChangeGameState gm = WrapperPlayServerChangeGameState.changeGameMode(GameMode.SPECTATOR);
        assertEquals(WrapperPlayServerChangeGameState.Reason.CHANGE_GAME_MODE, gm.getReason());
        assertEquals(GameMode.SPECTATOR.getId(), gm.getValue());
    }

    @Test
    @DisplayName("Block-referencing builders resolve block IDs at write() time for both 1.21.11 and 26.3")
    public void testCrossVersionBlockIdResolutionAtWriteTime() {
        WrappedBlockState target = WrappedBlockState.getDefaultState(StateTypes.COPPER_BULB);
        int id12111 = target.getGlobalId(ClientVersion.V_1_21_11);
        int id263 = target.getGlobalId(ClientVersion.V_26_3);

        WrapperPlayServerEffect effect = WrapperPlayServerEffect.blockBreak(new Vector3i(1, 2, 3), target);
        assertEquals(id12111, encodeAndReadEffectData(effect, ServerVersion.V_1_21_11));
        assertEquals(id263, encodeAndReadEffectData(effect, ServerVersion.V_26_3));

        WrapperPlayServerSpawnEntity falling = WrapperPlayServerSpawnEntity.builder(10, EntityTypes.FALLING_BLOCK)
                .position(1, 2, 3)
                .fallingBlock(target)
                .build();
        assertEquals(id12111, encodeAndReadSpawnData(falling, ServerVersion.V_1_21_11));
        assertEquals(id263, encodeAndReadSpawnData(falling, ServerVersion.V_26_3));

        WrapperPlayServerBlockAction action = WrapperPlayServerBlockAction.chestOpenCount(
                new Vector3i(1, 2, 3), StateTypes.COPPER_CHEST, 1
        );
        assertEquals(
                StateTypes.COPPER_CHEST.getMapped().getId(ClientVersion.V_1_21_11),
                encodeAndReadBlockActionTypeId(action, ServerVersion.V_1_21_11)
        );
        assertEquals(
                StateTypes.COPPER_CHEST.getMapped().getId(ClientVersion.V_26_3),
                encodeAndReadBlockActionTypeId(action, ServerVersion.V_26_3)
        );
    }

    private static int encodeAndReadEffectData(WrapperPlayServerEffect packet, ServerVersion version) {
        ByteBuf buf = Unpooled.buffer();
        try {
            packet.setBuffer(buf);
            packet.setServerVersion(version);
            packet.write();
            WrapperPlayServerEffect reader = new WrapperPlayServerEffect(0, Vector3i.zero(), 0, false);
            reader.setBuffer(buf);
            reader.setServerVersion(version);
            reader.read();
            return reader.getData();
        } finally {
            buf.release();
        }
    }

    private static int encodeAndReadSpawnData(WrapperPlayServerSpawnEntity packet, ServerVersion version) {
        ByteBuf buf = Unpooled.buffer();
        try {
            packet.setBuffer(buf);
            packet.setServerVersion(version);
            packet.write();
            WrapperPlayServerSpawnEntity reader = WrapperPlayServerSpawnEntity.builder(0, EntityTypes.FALLING_BLOCK).build();
            reader.setBuffer(buf);
            reader.setServerVersion(version);
            reader.read();
            return reader.getData();
        } finally {
            buf.release();
        }
    }

    private static int encodeAndReadBlockActionTypeId(WrapperPlayServerBlockAction packet, ServerVersion version) {
        ByteBuf buf = Unpooled.buffer();
        try {
            packet.setBuffer(buf);
            packet.setServerVersion(version);
            packet.write();
            WrapperPlayServerBlockAction reader = new WrapperPlayServerBlockAction(Vector3i.zero(), 0, 0, 0);
            reader.setBuffer(buf);
            reader.setServerVersion(version);
            reader.read();
            return reader.getBlockTypeId();
        } finally {
            buf.release();
        }
    }
}
