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

import com.github.retrooper.packetevents.event.EventManager;
import com.github.retrooper.packetevents.event.PacketListenerCommon;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketReceiveEvent;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.ConnectionState;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.protocol.player.UserProfile;
import com.github.retrooper.packetevents.protocol.world.BlockChangeBatch;
import com.github.retrooper.packetevents.protocol.world.states.WrappedBlockState;
import com.github.retrooper.packetevents.protocol.world.states.type.StateTypes;
import com.github.retrooper.packetevents.test.base.BaseDummyAPITest;
import com.github.retrooper.packetevents.util.Vector3i;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientKeepAlive;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerBlockChange;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerKeepAlive;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerMultiBlockChange;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CoreErgonomicsTest extends BaseDummyAPITest {

    @Test
    @DisplayName("BlockChangeBatch partitions blocks by chunk section, deduplicates overwrites, and supports fill")
    public void testBlockChangeBatch() {
        assertTrue(BlockChangeBatch.builder().buildPackets().isEmpty());

        List<PacketWrapper<?>> single = BlockChangeBatch.builder()
                .set(10, 64, -5, StateTypes.DIAMOND_BLOCK)
                .buildPackets();
        assertEquals(1, single.size());
        WrapperPlayServerBlockChange singlePacket = assertInstanceOf(WrapperPlayServerBlockChange.class, single.get(0));
        assertEquals(new Vector3i(10, 64, -5), singlePacket.getBlockPosition());
        assertEquals(StateTypes.DIAMOND_BLOCK, singlePacket.getBlockState().getType());

        BlockChangeBatch.Builder batch = BlockChangeBatch.builder()
                .fill(new Vector3i(1, 64, 1), new Vector3i(0, 64, 0), StateTypes.STONE)
                .set(0, 64, 0, StateTypes.GOLD_BLOCK)
                .set(-1, 64, -1, StateTypes.BARRIER);

        assertEquals(5, batch.size());
        List<PacketWrapper<?>> packets = batch.buildPackets();
        assertEquals(2, packets.size());

        WrapperPlayServerMultiBlockChange section0 =
                assertInstanceOf(WrapperPlayServerMultiBlockChange.class, packets.get(0));
        assertEquals(new Vector3i(0, 4, 0), section0.getChunkPosition());
        assertEquals(4, section0.getBlocks().length);
        assertEquals(
                StateTypes.GOLD_BLOCK,
                section0.getBlocks()[0].getBlockState(ClientVersion.V_26_3).getType()
        );

        WrapperPlayServerBlockChange negSection =
                assertInstanceOf(WrapperPlayServerBlockChange.class, packets.get(1));
        assertEquals(new Vector3i(-1, 64, -1), negSection.getBlockPosition());
        assertEquals(StateTypes.BARRIER, negSection.getBlockState().getType());

        WrapperPlayServerBlockChange factory = WrapperPlayServerBlockChange.of(3, 70, 4, StateTypes.EMERALD_BLOCK);
        assertEquals(new Vector3i(3, 70, 4), factory.getBlockPosition());
        assertEquals(StateTypes.EMERALD_BLOCK, factory.getBlockState().getType());
    }

    @Test
    @DisplayName("PacketListenerBuilder and EventManager typed helpers decode packets in priority order")
    public void testTypedPacketListeners() {
        EventManager eventManager = new EventManager();
        List<String> calls = new ArrayList<>();

        PacketListenerCommon high = eventManager.onReceive(
                PacketType.Play.Client.KEEP_ALIVE,
                PacketListenerPriority.HIGH,
                WrapperPlayClientKeepAlive::new,
                (event, packet) -> calls.add("high:" + packet.getId())
        );
        PacketListenerCommon multi = eventManager.listener()
                .priority(PacketListenerPriority.LOW)
                .onReceive(PacketType.Play.Client.KEEP_ALIVE, WrapperPlayClientKeepAlive::new,
                        (event, packet) -> calls.add("low:" + packet.getId()))
                .onSend(PacketType.Play.Server.KEEP_ALIVE, WrapperPlayServerKeepAlive::new,
                        (event, packet) -> calls.add("send:" + packet.getId()))
                .register();

        User user = new User(null, ConnectionState.PLAY, ClientVersion.V_26_3, new UserProfile(UUID.randomUUID(), "Test"));

        ByteBuf c2sBuf = Unpooled.buffer();
        try {
            PacketWrapper<?> writer = PacketWrapper.createUniversalPacketWrapper(c2sBuf);
            writer.setServerVersion(ServerVersion.V_26_3);
            writer.writeLong(1234L);

            int receiveId = PacketType.Play.Client.KEEP_ALIVE.getId(ClientVersion.V_26_3);
            PacketReceiveEvent receiveEvent = new PacketReceiveEvent(
                    receiveId, PacketType.Play.Client.KEEP_ALIVE, ServerVersion.V_26_3, null, user, null, c2sBuf
            ) {
            };
            eventManager.callEvent(receiveEvent);
        } finally {
            c2sBuf.release();
        }

        ByteBuf s2cBuf = Unpooled.buffer();
        try {
            PacketWrapper<?> writer = PacketWrapper.createUniversalPacketWrapper(s2cBuf);
            writer.setServerVersion(ServerVersion.V_26_3);
            writer.writeLong(5678L);

            int sendId = PacketType.Play.Server.KEEP_ALIVE.getId(ClientVersion.V_26_3);
            PacketSendEvent sendEvent = new PacketSendEvent(
                    sendId, PacketType.Play.Server.KEEP_ALIVE, ServerVersion.V_26_3, null, user, null, s2cBuf
            ) {
            };
            eventManager.callEvent(sendEvent);
        } finally {
            s2cBuf.release();
        }

        assertEquals(List.of("low:1234", "high:1234", "send:5678"), calls);

        eventManager.unregisterListeners(high, multi);
    }

    @Test
    @DisplayName("User#sendPacketBundle skips delimiters for 0-1 packets and brackets 2+ packets")
    public void testUserSendPacketBundle() {
        List<String> trace = new ArrayList<>();
        User user = new User(null, ConnectionState.PLAY, ClientVersion.V_26_3, new UserProfile(UUID.randomUUID(), "BundleTest")) {
            @Override
            public void sendPacket(PacketWrapper<?> wrapper) {
                trace.add("send:" + wrapper.getClass().getSimpleName());
            }

            @Override
            public void sendPacketSilently(PacketWrapper<?> wrapper) {
                trace.add("sendSilent:" + wrapper.getClass().getSimpleName());
            }

            @Override
            public void writePacket(PacketWrapper<?> wrapper) {
                trace.add("write:" + wrapper.getClass().getSimpleName());
            }

            @Override
            public void writePacketSilently(PacketWrapper<?> wrapper) {
                trace.add("writeSilent:" + wrapper.getClass().getSimpleName());
            }

            @Override
            public void flushPackets() {
                trace.add("flush");
            }
        };

        user.sendPacketBundle();
        assertTrue(trace.isEmpty());

        user.sendPacketBundle(new WrapperPlayServerKeepAlive(1L));
        assertEquals(List.of("send:WrapperPlayServerKeepAlive"), trace);
        trace.clear();

        user.sendPacketBundle(
                new WrapperPlayServerKeepAlive(2L),
                WrapperPlayServerBlockChange.of(0, 64, 0, WrappedBlockState.getDefaultState(StateTypes.STONE))
        );
        assertEquals(List.of(
                "write:WrapperPlayServerBundle",
                "write:WrapperPlayServerKeepAlive",
                "write:WrapperPlayServerBlockChange",
                "write:WrapperPlayServerBundle",
                "flush"
        ), trace);
        trace.clear();

        user.sendPacketBundleSilently(
                new WrapperPlayServerKeepAlive(3L),
                new WrapperPlayServerKeepAlive(4L)
        );
        assertEquals(List.of(
                "writeSilent:WrapperPlayServerBundle",
                "writeSilent:WrapperPlayServerKeepAlive",
                "writeSilent:WrapperPlayServerKeepAlive",
                "writeSilent:WrapperPlayServerBundle",
                "flush"
        ), trace);
        trace.clear();

        user.sendPackets(new WrapperPlayServerKeepAlive(5L), new WrapperPlayServerKeepAlive(6L));
        assertEquals(List.of(
                "write:WrapperPlayServerKeepAlive",
                "write:WrapperPlayServerKeepAlive",
                "flush"
        ), trace);
    }
}
