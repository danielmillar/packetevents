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

import com.github.retrooper.packetevents.protocol.ConnectionState;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import com.github.retrooper.packetevents.protocol.item.type.ItemTypes;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.player.DiggingAction;
import com.github.retrooper.packetevents.protocol.player.GameMode;
import com.github.retrooper.packetevents.protocol.player.InteractionHand;
import com.github.retrooper.packetevents.protocol.player.SkinSection;
import com.github.retrooper.packetevents.protocol.world.BlockFace;
import com.github.retrooper.packetevents.protocol.world.Location;
import com.github.retrooper.packetevents.protocol.world.damagetype.DamageTypes;
import com.github.retrooper.packetevents.test.base.BaseDummyAPITest;
import com.github.retrooper.packetevents.util.Vector3d;
import com.github.retrooper.packetevents.util.Vector3i;
import com.github.retrooper.packetevents.wrapper.common.client.WrapperCommonClientSettings;
import com.github.retrooper.packetevents.wrapper.configuration.client.WrapperConfigClientSettings;
import com.github.retrooper.packetevents.wrapper.configuration.server.WrapperConfigServerResourcePackSend;
import com.github.retrooper.packetevents.wrapper.handshaking.client.WrapperHandshakingClientHandshake;
import com.github.retrooper.packetevents.wrapper.login.client.WrapperLoginClientLoginStart;
import com.github.retrooper.packetevents.wrapper.login.client.WrapperLoginClientPluginResponse;
import com.github.retrooper.packetevents.wrapper.login.server.WrapperLoginServerEncryptionRequest;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientChatCommand;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientClickWindow;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientInteractEntity;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientPlayerAbilities;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientPlayerBlockPlacement;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientPlayerDigging;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientPlayerFlying;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientPlayerInput;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientPlayerPositionAndRotation;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientSetStructureBlock;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientSettings;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientTeleportConfirm;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientUpdateCommandBlock;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientUpdateJigsawBlock;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientUseItem;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientVehicleMove;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDamageEvent;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityPositionSync;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityRelativeMove;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityRelativeMoveAndRotation;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityRotation;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityTeleport;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerExplosion;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerInitializeWorldBorder;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerJoinGame;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerMapData;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerMerchantOffers;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerOpenWindow;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerAbilities;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerPositionAndLook;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerRotation;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerProjectilePower;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerRespawn;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerServerData;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSetSlot;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSpawnPosition;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerUpdateAdvancements;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerWindowItems;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class LibraryWideBuildersTest extends BaseDummyAPITest {

    @Test
    @DisplayName("Play Server builders produce valid packets with sane defaults")
    public void testPlayServerBuilders() {
        WrapperPlayServerJoinGame join = WrapperPlayServerJoinGame.builder(10)
                .gameMode(GameMode.CREATIVE)
                .hardcore(true)
                .build();
        assertEquals(10, join.getEntityId());
        assertEquals(GameMode.CREATIVE, join.getGameMode());
        assertTrue(join.isHardcore());

        WrapperPlayServerRespawn respawn = WrapperPlayServerRespawn.builder()
                .gameMode(GameMode.SURVIVAL)
                .build();
        assertEquals(GameMode.SURVIVAL, respawn.getGameMode());

        WrapperPlayServerMapData map = WrapperPlayServerMapData.builder(7).scale((byte) 2).locked(true).build();
        assertEquals(7, map.getMapId());
        assertTrue(map.isLocked());

        WrapperPlayServerInitializeWorldBorder border = WrapperPlayServerInitializeWorldBorder.builder()
                .x(10.0).z(-10.0).newDiameter(500.0).build();
        assertEquals(500.0, border.getNewDiameter());

        WrapperPlayServerPlayerPositionAndLook posLook = WrapperPlayServerPlayerPositionAndLook.builder(99)
                .position(1, 64, 2).yaw(45f).pitch(10f).build();
        assertEquals(99, posLook.getTeleportId());
        assertEquals(1.0, posLook.getX());

        WrapperPlayServerPlayerAbilities abilities = WrapperPlayServerPlayerAbilities.builder()
                .flightAllowed(true).flying(true).build();
        assertTrue(abilities.isFlightAllowed());
        assertEquals(0.05f, abilities.getFlySpeed());

        assertEquals(3, WrapperPlayServerMerchantOffers.builder(3).build().getContainerId());
        assertTrue(WrapperPlayServerUpdateAdvancements.builder().reset(true).build().isReset());
        assertEquals(5, WrapperPlayServerDamageEvent.builder(5, DamageTypes.GENERIC).build().getEntityId());
        assertEquals(new Vector3d(1, 2, 3), WrapperPlayServerExplosion.builder(1, 2, 3).build().getPosition());
        assertEquals(8, WrapperPlayServerEntityTeleport.builder(8).location(new Location(1, 2, 3, 0, 0)).build().getEntityId());
        assertEquals(8, WrapperPlayServerEntityPositionSync.builder(8).position(1, 2, 3).build().getId());
        assertEquals(8, WrapperPlayServerEntityRelativeMove.builder(8).delta(0.1, 0, 0).build().getEntityId());
        assertEquals(8, WrapperPlayServerEntityRelativeMoveAndRotation.builder(8).delta(0.1, 0, 0).yaw(10f).build().getEntityId());
        assertEquals(8, WrapperPlayServerEntityRotation.builder(8).yaw(20f).pitch(5f).build().getEntityId());
        assertEquals(30f, WrapperPlayServerPlayerRotation.builder().yaw(30f).pitch(15f).build().getYaw());
        assertEquals(8, WrapperPlayServerProjectilePower.builder(8).power(1.5).build().getEntityId());
        assertNotNull(WrapperPlayServerServerData.builder().motd(Component.text("Hi")).build().getMOTD());
        assertEquals(new Vector3i(0, 64, 0), WrapperPlayServerSpawnPosition.builder(new Vector3i(0, 64, 0)).build().getPosition());
        assertEquals(2, WrapperPlayServerOpenWindow.builder(2, 0).title(Component.text("Menu")).build().getContainerId());
        assertEquals(2, WrapperPlayServerWindowItems.builder(2).items(List.of(ItemStack.EMPTY)).build().getWindowId());
        assertEquals(5, WrapperPlayServerSetSlot.builder(2, 5).item(ItemStack.builder().type(ItemTypes.APPLE).build()).build().getSlot());
    }

    @Test
    @DisplayName("Play Client builders produce valid packets with sane defaults")
    public void testPlayClientBuilders() {
        assertEquals(new Vector3i(1, 2, 3), WrapperPlayClientSetStructureBlock.builder(1, 2, 3).name("test").build().getPosition());
        assertEquals(4, WrapperPlayClientClickWindow.builder(4).slot(1).build().getWindowId());
        assertEquals("en_us", WrapperPlayClientSettings.builder().build().getLocale());
        assertEquals(BlockFace.UP, WrapperPlayClientPlayerBlockPlacement.builder(1, 2, 3).build().getFace());
        assertEquals("minecraft:air", WrapperPlayClientUpdateJigsawBlock.builder(1, 2, 3).build().getFinalState());
        assertTrue(WrapperPlayClientPlayerInput.builder().forward(true).jump(true).build().isForward());
        assertTrue(WrapperPlayClientPlayerAbilities.builder().flying(true).build().isFlying());
        assertEquals(12, WrapperPlayClientTeleportConfirm.builder(12).build().getTeleportId());
        assertEquals("say hi", WrapperPlayClientUpdateCommandBlock.builder(1, 2, 3).command("say hi").build().getCommand());
        assertEquals(9, WrapperPlayClientInteractEntity.builder(9).sneaking(true).build().getEntityId());
        assertTrue(WrapperPlayClientPlayerFlying.builder().position(1, 64, 2).build().hasPositionChanged());
        assertEquals("help", WrapperPlayClientChatCommand.builder("help").build().getCommand());
        assertEquals(DiggingAction.START_DIGGING, WrapperPlayClientPlayerDigging.builder(DiggingAction.START_DIGGING).build().getAction());
        assertTrue(WrapperPlayClientPlayerPositionAndRotation.builder().position(1, 2, 3).yaw(10f).build().hasRotationChanged());
        assertEquals(InteractionHand.OFF_HAND, WrapperPlayClientUseItem.builder(InteractionHand.OFF_HAND).build().getHand());
        assertEquals(new Vector3d(1, 2, 3), WrapperPlayClientVehicleMove.builder().position(1, 2, 3).build().getPosition());
    }

    @Test
    @DisplayName("Common, Configuration, Login, and Handshaking builders produce valid packets")
    public void testOtherPhaseBuilders() {
        WrapperCommonClientSettings<?> commonSettings = WrapperCommonClientSettings.builder(PacketType.Configuration.Client.CLIENT_SETTINGS)
                .viewDistance(16)
                .skinSectionVisible(SkinSection.CAPE, false)
                .build();
        assertEquals(16, commonSettings.getViewDistance());
        assertFalse(commonSettings.isSkinSectionVisible(SkinSection.CAPE));

        WrapperConfigClientSettings configSettings = WrapperConfigClientSettings.builder()
                .locale("en_gb")
                .viewDistance(8)
                .build();
        assertEquals("en_gb", configSettings.getLocale());
        assertEquals(8, configSettings.getViewDistance());

        WrapperConfigServerResourcePackSend configPack = WrapperConfigServerResourcePackSend.builder("https://example.com/r.zip")
                .required(true)
                .build();
        assertTrue(configPack.isRequired());

        WrapperHandshakingClientHandshake handshake = WrapperHandshakingClientHandshake.builder(ClientVersion.V_26_3, "play.example.com")
                .serverPort(25566)
                .build();
        assertEquals("play.example.com", handshake.getServerAddress());
        assertEquals(25566, handshake.getServerPort());
        assertEquals(ConnectionState.LOGIN, handshake.getNextConnectionState());

        WrapperLoginClientLoginStart loginStart = WrapperLoginClientLoginStart.builder("Alex").build();
        assertEquals("Alex", loginStart.getUsername());
        assertTrue(loginStart.getPlayerUUID().isPresent());

        WrapperLoginClientPluginResponse pluginResp = WrapperLoginClientPluginResponse.builder(1)
                .data(new byte[]{1, 2, 3})
                .build();
        assertTrue(pluginResp.isSuccessful());
        assertEquals(3, pluginResp.getData().length);

        WrapperLoginServerEncryptionRequest encReq = WrapperLoginServerEncryptionRequest.builder(new byte[]{4, 5}, new byte[]{6, 7})
                .shouldAuthenticate(false)
                .build();
        assertFalse(encReq.isShouldAuthenticate());
    }
}
