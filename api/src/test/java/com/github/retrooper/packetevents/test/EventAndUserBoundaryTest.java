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
import com.github.retrooper.packetevents.event.PacketListener;
import com.github.retrooper.packetevents.event.PacketListenerAbstract;
import com.github.retrooper.packetevents.event.PacketListenerCommon;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketReceiveEvent;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.ConnectionState;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.protocol.player.UserProfile;
import com.github.retrooper.packetevents.test.base.BaseDummyAPITest;
import com.github.retrooper.packetevents.util.EventCreationUtil;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class EventAndUserBoundaryTest extends BaseDummyAPITest {

    @Test
    @DisplayName("EventManager clears client-versioned listener flag after unregistering the last listener")
    public void testEventManagerHasClientVersionedListenersAfterUnregister() {
        EventManager manager = new EventManager();
        assertFalse(manager.hasClientVersionedListeners());

        PacketListenerCommon registered = manager.registerListener(new PacketListenerAbstract(PacketListenerPriority.NORMAL) {
            @Override
            public boolean useClientVersion() {
                return true;
            }
        });
        assertTrue(manager.hasClientVersionedListeners());

        manager.unregisterListener(registered);
        assertFalse(manager.hasClientVersionedListeners(),
                "hasClientVersionedListeners() stayed true after unregistering the only listener");
    }

    @Test
    @DisplayName("EventManager dispatches listeners in strict LOWEST -> MONITOR priority order and respects cancellation")
    public void testEventManagerPriorityOrderAndCancellation() {
        EventManager manager = new EventManager();
        List<String> order = new ArrayList<>();

        manager.registerListener(new PacketListener() {
            @Override
            public void onPacketReceive(PacketReceiveEvent event) {
                order.add("MONITOR:" + event.isCancelled());
            }
        }, PacketListenerPriority.MONITOR);
        manager.registerListener(new PacketListener() {
            @Override
            public void onPacketReceive(PacketReceiveEvent event) {
                order.add("LOWEST");
                event.setCancelled(true);
            }
        }, PacketListenerPriority.LOWEST);
        manager.registerListener(new PacketListener() {
            @Override
            public void onPacketReceive(PacketReceiveEvent event) {
                order.add("NORMAL:" + event.isCancelled());
            }
        }, PacketListenerPriority.NORMAL);

        EmbeddedChannel channel = new EmbeddedChannel();
        ByteBuf buf = Unpooled.buffer();
        try {
            User user = new User(channel, ConnectionState.PLAY, ClientVersion.V_26_3,
                    new UserProfile(UUID.randomUUID(), "Test"));
            int keepAliveId = PacketType.Play.Client.KEEP_ALIVE.getId(ClientVersion.V_26_3);
            buf.writeByte(keepAliveId);
            buf.writeLong(123L);
            PacketReceiveEvent event = EventCreationUtil.createReceiveEvent(
                    channel, user, null, buf, false);
            manager.callEvent(event);
            assertEquals(List.of("LOWEST", "NORMAL:true", "MONITOR:true"), order);
        } finally {
            if (buf.refCnt() > 0) {
                buf.release();
            }
            channel.finishAndReleaseAll();
        }
    }

    @Test
    @DisplayName("ProtocolPacketEvent.clone preserves connectionState after transition and cleanUp is idempotent")
    public void testProtocolPacketEventCloneAndCleanUp() {
        EmbeddedChannel channel = new EmbeddedChannel();
        ByteBuf buf = Unpooled.buffer();
        try {
            User user = new User(channel, ConnectionState.LOGIN, ClientVersion.V_26_3,
                    new UserProfile(UUID.randomUUID(), "CloneTest"));
            int loginSuccessId = PacketType.Login.Server.LOGIN_SUCCESS.getId(ClientVersion.V_26_3);
            buf.writeByte(loginSuccessId);

            PacketSendEvent original = EventCreationUtil.createSendEvent(
                    channel, user, null, buf, true);
            assertEquals(ConnectionState.LOGIN, original.getConnectionState());

            user.setEncoderState(ConnectionState.CONFIGURATION);
            PacketSendEvent cloned = original.clone();
            try {
                assertEquals(ConnectionState.LOGIN, cloned.getConnectionState(),
                        "Cloned event lost its original connectionState after user transitioned");
            } finally {
                cloned.cleanUp();
            }
            assertDoesNotThrow(cloned::cleanUp,
                    "Calling cleanUp() twice on a cloned event must be idempotent, not double-release");
        } finally {
            if (buf.refCnt() > 0) {
                buf.release();
            }
            channel.finishAndReleaseAll();
        }
    }

    @Test
    @DisplayName("User throws IllegalStateException on desynced encoder/decoder states and handles null profile safely")
    public void testUserDesyncedStateAndNullProfile() {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            User user = new User(channel, ConnectionState.PLAY, ClientVersion.V_26_3, null);
            assertDoesNotThrow(user::getName, "User.getName() should not NPE when profile is null");
            assertDoesNotThrow(user::getUUID, "User.getUUID() should not NPE when profile is null");

            user.setDecoderState(ConnectionState.CONFIGURATION);
            assertThrows(IllegalStateException.class, user::getConnectionState,
                    "getConnectionState() must throw when encoder and decoder states diverge");
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    @Test
    @DisplayName("User.sendTitle(String, String, ...) accepts null title or subtitle without NPE")
    public void testUserSendTitleNullStrings() {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            User user = new User(channel, ConnectionState.PLAY, ClientVersion.V_26_3,
                    new UserProfile(UUID.randomUUID(), "TitleTest"));
            assertDoesNotThrow(() -> user.sendTitle((String) null, "Sub", 0, 20, 0),
                    "sendTitle(String, ...) should tolerate null title like Component overload");
            assertDoesNotThrow(() -> user.sendTitle("Main", (String) null, 0, 20, 0),
                    "sendTitle(String, ...) should tolerate null subtitle like Component overload");
        } finally {
            channel.finishAndReleaseAll();
        }
    }
}
