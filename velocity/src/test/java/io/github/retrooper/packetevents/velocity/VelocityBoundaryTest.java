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
package io.github.retrooper.packetevents.velocity;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.PacketEventsAPI;
import com.github.retrooper.packetevents.event.PacketListener;
import com.github.retrooper.packetevents.event.PacketListenerCommon;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.injector.ChannelInjector;
import com.github.retrooper.packetevents.manager.player.PlayerManager;
import com.github.retrooper.packetevents.manager.protocol.ProtocolManager;
import com.github.retrooper.packetevents.manager.server.ServerManager;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.netty.NettyManager;
import com.github.retrooper.packetevents.protocol.ConnectionState;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.protocol.player.UserProfile;
import com.github.retrooper.packetevents.settings.PacketEventsSettings;
import io.github.retrooper.packetevents.handlers.PacketEventsEncoder;
import io.github.retrooper.packetevents.impl.netty.NettyManagerImpl;
import io.github.retrooper.packetevents.injector.ServerConnectionInitializer;
import io.github.retrooper.packetevents.injector.VelocityPipelineInjector;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class VelocityBoundaryTest {

    @BeforeAll
    static void initStubApi() {
        PacketEvents.ENCODER_NAME = "pe-encoder";
        PacketEvents.DECODER_NAME = "pe-decoder";
        NettyManager netty = new NettyManagerImpl();
        PacketEventsSettings settings = new PacketEventsSettings().checkForUpdates(false).bStats(false);
        PacketEventsAPI<Object> api = new PacketEventsAPI<>() {
            private final ServerManager serverManager = new ServerManager() {
                @Override
                public ServerVersion getVersion() {
                    return ServerVersion.V_26_3;
                }
            };

            @Override
            public void load() {
            }

            @Override
            public boolean isLoaded() {
                return true;
            }

            @Override
            public void init() {
            }

            @Override
            public boolean isInitialized() {
                return true;
            }

            @Override
            public void terminate() {
            }

            @Override
            public boolean isTerminated() {
                return false;
            }

            @Override
            public Object getPlugin() {
                return this;
            }

            @Override
            public ServerManager getServerManager() {
                return serverManager;
            }

            @Override
            public ProtocolManager getProtocolManager() {
                return null;
            }

            @Override
            public PlayerManager getPlayerManager() {
                return null;
            }

            @Override
            public NettyManager getNettyManager() {
                return netty;
            }

            @Override
            public ChannelInjector getInjector() {
                return null;
            }

            @Override
            public PacketEventsSettings getSettings() {
                return settings;
            }
        };
        PacketEvents.setAPI(api);
    }

    @Test
    @DisplayName("Velocity VelocityPipelineInjector handles closed/uninjected channels without NPE")
    public void testVelocityPipelineInjectorMissingHandlers() {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            User user = new User(channel, ConnectionState.PLAY, ClientVersion.V_26_3,
                    new UserProfile(UUID.randomUUID(), "VelTest"));
            VelocityPipelineInjector injector = new VelocityPipelineInjector(PacketEvents.getAPI(), null);
            assertDoesNotThrow(() -> injector.updateUser(channel, user),
                    "updateUser must not NPE when handlers are absent from pipeline");
            assertDoesNotThrow(() -> assertFalse(injector.isPlayerSet(channel)),
                    "isPlayerSet must not NPE when handlers are absent from pipeline");
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    @Test
    @DisplayName("Velocity ServerConnectionInitializer.destroyChannel is idempotent when handlers are already removed")
    public void testVelocityDestroyChannelIdempotent() {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            assertDoesNotThrow(() -> ServerConnectionInitializer.destroyChannel(channel),
                    "destroyChannel must not throw NoSuchElementException when handlers are absent");
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    @Test
    @DisplayName("Velocity PacketEventsEncoder runs tasksAfterSend and drops cancelled packets without writing empty buffers")
    public void testVelocityEncoderTasksAfterSendAndCancel() {
        EmbeddedChannel channel = new EmbeddedChannel();
        User user = new User(channel, ConnectionState.PLAY, ClientVersion.V_26_3,
                new UserProfile(UUID.randomUUID(), "VelEnc"));
        PacketEventsEncoder encoder = new PacketEventsEncoder(user);
        channel.pipeline().addLast(PacketEvents.ENCODER_NAME, encoder);

        AtomicBoolean afterSendRan = new AtomicBoolean(false);
        PacketListenerCommon listener = PacketEvents.getAPI().getEventManager().registerListener(
                new PacketListener() {
                    @Override
                    public void onPacketSend(PacketSendEvent event) {
                        event.getTasksAfterSend().add(() -> afterSendRan.set(true));
                    }
                }, PacketListenerPriority.NORMAL);

        ByteBuf msg = Unpooled.buffer();
        try {
            msg.writeByte(PacketType.Play.Server.KEEP_ALIVE.getId(ClientVersion.V_26_3));
            msg.writeLong(99L);
            channel.writeOutbound(msg);
            assertTrue(afterSendRan.get(),
                    "Velocity PacketEventsEncoder never executed packetSendEvent.getTasksAfterSend()");
        } finally {
            PacketEvents.getAPI().getEventManager().unregisterListener(listener);
            ByteBuf out;
            while ((out = channel.readOutbound()) != null) {
                out.release();
            }
        }

        PacketListenerCommon cancelListener = PacketEvents.getAPI().getEventManager().registerListener(
                new PacketListener() {
                    @Override
                    public void onPacketSend(PacketSendEvent event) {
                        event.setCancelled(true);
                    }
                }, PacketListenerPriority.NORMAL);
        ByteBuf cancelledMsg = Unpooled.buffer();
        try {
            cancelledMsg.writeByte(PacketType.Play.Server.KEEP_ALIVE.getId(ClientVersion.V_26_3));
            cancelledMsg.writeLong(100L);
            channel.writeOutbound(cancelledMsg);
            ByteBuf out = channel.readOutbound();
            try {
                assertNull(out, "Cancelled packet should not write an empty ByteBuf downstream on Velocity");
            } finally {
                if (out != null) {
                    out.release();
                }
            }
        } finally {
            PacketEvents.getAPI().getEventManager().unregisterListener(cancelListener);
            channel.finishAndReleaseAll();
        }
    }
}
