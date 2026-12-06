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

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.exception.PacketProcessException;
import com.github.retrooper.packetevents.manager.protocol.ProtocolManager;
import com.github.retrooper.packetevents.protocol.ConnectionState;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.protocol.player.UserProfile;
import com.github.retrooper.packetevents.test.base.BaseDummyAPITest;
import io.github.retrooper.packetevents.impl.netty.manager.player.PlayerManagerAbstract;
import io.github.retrooper.packetevents.injector.SpigotChannelInjector;
import io.github.retrooper.packetevents.injector.SpigotChannelInjector.PreViaState;
import io.github.retrooper.packetevents.injector.connection.PacketHandlerRelocation;
import io.github.retrooper.packetevents.injector.handlers.PacketEventsDecoder;
import io.github.retrooper.packetevents.injector.handlers.PacketEventsEncoder;
import io.github.retrooper.packetevents.util.viaversion.CustomPipelineUtil;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.handler.codec.ByteToMessageDecoder;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

public class PaperAndNettyBoundaryTest extends BaseDummyAPITest {

    @BeforeAll
    static void initHandlerNames() {
        if (PacketEvents.ENCODER_NAME == null) {
            PacketEvents.ENCODER_NAME = "pe-encoder";
        }
        if (PacketEvents.DECODER_NAME == null) {
            PacketEvents.DECODER_NAME = "pe-decoder";
        }
    }

    @Test
    @DisplayName("PlayerManagerAbstract.getClientVersion never returns null even when User.clientVersion is null")
    public void testPlayerManagerAbstractNullClientVersion() {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            User user = new User(channel, ConnectionState.HANDSHAKING, null, new UserProfile(null, null));
            ProtocolManager.USERS.put(channel, user);
            PlayerManagerAbstract pm = new PlayerManagerAbstract() {
                @Override
                public int getPing(@NotNull Object player) {
                    return 0;
                }

                @Override
                public Object getChannel(@NotNull Object player) {
                    return channel;
                }
            };
            ClientVersion version = pm.getClientVersion(new Object());
            assertNotNull(version, "getClientVersion() is @NotNull and must not return null before handshake completes");
        } finally {
            ProtocolManager.USERS.remove(channel);
            channel.finishAndReleaseAll();
        }
    }

    @Test
    @DisplayName("Paper PacketEventsEncoder.setHold(ch, false) does not NPE when encoder was removed while holding")
    public void testPaperEncoderSetHoldAfterRemoval() {
        EmbeddedChannel channel = new EmbeddedChannel();
        User user = new User(channel, ConnectionState.PLAY, ClientVersion.V_26_3,
                new UserProfile(UUID.randomUUID(), "HoldTest"));
        PacketEventsEncoder encoder = new PacketEventsEncoder(user, PreViaState.NORMAL);
        channel.pipeline().addLast(PacketEvents.ENCODER_NAME, encoder);

        ByteBuf msg = Unpooled.buffer();
        try {
            msg.writeByte(PacketType.Play.Server.KEEP_ALIVE.getId(ClientVersion.V_26_3));
            msg.writeLong(1L);
            encoder.setHold(channel, true);
            channel.writeOutbound(msg);
            channel.pipeline().remove(encoder);
            assertDoesNotThrow(() -> encoder.setHold(channel, false),
                    "setHold(ch, false) after encoder removal must not throw NPE");
        } catch (Exception e) {
            throw new AssertionError("Unexpected exception during setHold boundary test", e);
        } finally {
            try {
                channel.finishAndReleaseAll();
            } catch (IllegalStateException ignored) {
            }
        }
    }

    @Test
    @DisplayName("Paper PacketEventsEncoder releases ByteBuf if write() throws before passing downstream")
    public void testPaperEncoderReleasesBufferOnException() {
        EmbeddedChannel channel = new EmbeddedChannel();
        User user = new User(channel, ConnectionState.PLAY, ClientVersion.V_26_3,
                new UserProfile(UUID.randomUUID(), "LeakTest"));
        PacketEventsEncoder encoder = new PacketEventsEncoder(user, PreViaState.NORMAL);
        channel.pipeline().addLast(PacketEvents.ENCODER_NAME, encoder);

        ByteBuf malformed = Unpooled.wrappedBuffer(new byte[]{(byte) 0x80, (byte) 0x80, (byte) 0x80, (byte) 0x80, (byte) 0x80, 0x01});
        try {
            try {
                channel.writeOutbound(malformed);
            } catch (Exception ignored) {
            }
            assertEquals(0, malformed.refCnt(),
                    "PacketEventsEncoder leaked ByteBuf when write() threw an exception (refCnt=" + malformed.refCnt() + ")");
        } finally {
            if (malformed.refCnt() > 0) {
                malformed.release();
            }
            channel.finishAndReleaseAll();
        }
    }

    @Test
    @DisplayName("Paper PacketHandlerRelocation.compressBuffer preserves buffer when compressor is absent")
    public void testCompressBufferWhenCompressorMissing() throws Exception {
        EmbeddedChannel channel = new EmbeddedChannel(new ChannelInboundHandlerAdapter());
        ByteBuf buf = Unpooled.buffer();
        try {
            buf.writeBytes(new byte[]{1, 2, 3, 4});
            ChannelHandlerContext ctx = channel.pipeline().firstContext();
            PacketHandlerRelocation.compressBuffer(ctx, buf);
            assertEquals(4, buf.readableBytes(),
                    "compressBuffer wiped packet to 0 bytes when compressor handler was absent");
        } finally {
            buf.release();
            channel.finishAndReleaseAll();
        }
    }

    @Test
    @DisplayName("Paper PacketEventsDecoder.exceptionCaught does not NPE when user.clientVersion is null")
    public void testPaperDecoderExceptionCaughtNullClientVersion() {
        EmbeddedChannel channel = new EmbeddedChannel();
        User user = new User(channel, ConnectionState.LOGIN, null, new UserProfile(null, null));
        PacketEventsDecoder decoder = new PacketEventsDecoder(user, PreViaState.NORMAL);
        channel.pipeline().addLast(PacketEvents.DECODER_NAME, decoder);

        boolean prevDebug = PacketEvents.getAPI().getSettings().isDebugEnabled();
        boolean prevFullStack = PacketEvents.getAPI().getSettings().isFullStackTraceEnabled();
        boolean prevKick = PacketEvents.getAPI().getSettings().isKickOnPacketExceptionEnabled();
        try {
            PacketEvents.getAPI().getSettings().debug(true).fullStackTrace(true).kickOnPacketException(false);
            ChannelHandlerContext ctx = channel.pipeline().context(decoder);
            assertDoesNotThrow(() -> decoder.exceptionCaught(ctx, new PacketProcessException("test error")),
                    "exceptionCaught must not NPE when user.getClientVersion() is null");
        } finally {
            PacketEvents.getAPI().getSettings().debug(prevDebug).fullStackTrace(prevFullStack).kickOnPacketException(prevKick);
            channel.finishAndReleaseAll();
        }
    }

    @Test
    @DisplayName("Paper SpigotChannelInjector.updateUser updates both NORMAL and PRE_VIA handlers")
    public void testSpigotChannelInjectorUpdatesPreViaUser() {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            User initialUser = new User(channel, ConnectionState.HANDSHAKING, ClientVersion.V_26_3,
                    new UserProfile(UUID.randomUUID(), "Old"));
            User updatedUser = new User(channel, ConnectionState.PLAY, ClientVersion.V_26_3,
                    new UserProfile(UUID.randomUUID(), "New"));

            PacketEventsDecoder normalDecoder = new PacketEventsDecoder(initialUser, PreViaState.NORMAL);
            PacketEventsEncoder normalEncoder = new PacketEventsEncoder(initialUser, PreViaState.NORMAL);
            PacketEventsDecoder preViaDecoder = new PacketEventsDecoder(initialUser, PreViaState.PRE_VIA);
            PacketEventsEncoder preViaEncoder = new PacketEventsEncoder(initialUser, PreViaState.PRE_VIA);

            channel.pipeline().addLast(PacketEvents.DECODER_NAME, normalDecoder);
            channel.pipeline().addLast(PacketEvents.ENCODER_NAME, normalEncoder);
            channel.pipeline().addLast("pre-" + PacketEvents.DECODER_NAME, preViaDecoder);
            channel.pipeline().addLast("pre-" + PacketEvents.ENCODER_NAME, preViaEncoder);

            SpigotChannelInjector injector = new SpigotChannelInjector();
            injector.updateUser(channel, updatedUser);

            assertSame(updatedUser, normalDecoder.user);
            assertSame(updatedUser, normalEncoder.user);
            assertSame(updatedUser, preViaDecoder.user, "updateUser failed to update PRE_VIA decoder");
            assertSame(updatedUser, preViaEncoder.user, "updateUser failed to update PRE_VIA encoder");
        } finally {
            channel.finishAndReleaseAll();
        }
    }
}
