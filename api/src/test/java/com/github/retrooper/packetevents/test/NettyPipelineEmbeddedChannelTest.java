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
import com.github.retrooper.packetevents.event.PacketListenerCommon;
import com.github.retrooper.packetevents.protocol.ConnectionState;
import com.github.retrooper.packetevents.protocol.ProtocolVersion;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.protocol.player.UserProfile;
import com.github.retrooper.packetevents.test.base.BaseDummyAPITest;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientKeepAlive;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerKeepAlive;
import io.github.retrooper.packetevents.impl.netty.manager.protocol.ProtocolManagerAbstract;
import io.github.retrooper.packetevents.injector.SpigotChannelInjector.PreViaState;
import io.github.retrooper.packetevents.injector.handlers.PacketEventsDecoder;
import io.github.retrooper.packetevents.injector.handlers.PacketEventsEncoder;
import io.github.retrooper.packetevents.manager.protocol.ProtocolManagerImpl;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ResourceLeakDetector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class NettyPipelineEmbeddedChannelTest extends BaseDummyAPITest {

    private ResourceLeakDetector.Level previousLeakLevel;
    private final List<PacketListenerCommon> registeredListeners = new ArrayList<>();

    @BeforeEach
    public void initPipelineTest() {
        this.previousLeakLevel = ResourceLeakDetector.getLevel();
        ResourceLeakDetector.setLevel(ResourceLeakDetector.Level.PARANOID);
        PacketEvents.getAPI().init();
    }

    @AfterEach
    public void cleanupPipelineTest() {
        for (PacketListenerCommon listener : this.registeredListeners) {
            PacketEvents.getAPI().getEventManager().unregisterListener(listener);
        }
        this.registeredListeners.clear();
        ResourceLeakDetector.setLevel(this.previousLeakLevel);
    }

    @Test
    @DisplayName("PacketEventsDecoder forwards, modifies on re-encode, cancels without leaking ByteBufs")
    public void testPacketEventsDecoderForwardModifyAndCancel() {
        ClientVersion serverWireVersion = PacketEvents.getAPI().getServerManager().getVersion().toClientVersion();
        EmbeddedChannel channel = new EmbeddedChannel();
        User user = new User(channel, ConnectionState.PLAY, serverWireVersion, new UserProfile(UUID.randomUUID(), "Tester"));
        channel.pipeline().addLast(PacketEvents.DECODER_NAME, new PacketEventsDecoder(user, PreViaState.NORMAL));

        try {
            AtomicLong observedId = new AtomicLong(-1L);
            AtomicBoolean cancel = new AtomicBoolean(false);
            AtomicBoolean rewrite = new AtomicBoolean(false);

            this.registeredListeners.add(PacketEvents.getAPI().getEventManager().onReceive(
                    PacketType.Play.Client.KEEP_ALIVE,
                    WrapperPlayClientKeepAlive::new,
                    (event, packet) -> {
                        observedId.set(packet.getId());
                        if (cancel.get()) {
                            event.setCancelled(true);
                        } else if (rewrite.get()) {
                            packet.setId(9999L);
                            event.markForReEncode(true);
                        }
                    }
            ));

            int packetId = PacketType.Play.Client.KEEP_ALIVE.getId(serverWireVersion);
            ByteBuf passBuf = encodePlayPacket(serverWireVersion, packetId, new WrapperPlayClientKeepAlive(1234L));
            assertTrue(channel.writeInbound(passBuf));
            assertEquals(1234L, observedId.get());
            ByteBuf forwarded = channel.readInbound();
            assertNotNull(forwarded);
            assertEquals(1234L, decodeKeepAlivePayload(forwarded, serverWireVersion));
            forwarded.release();
            assertEquals(0, forwarded.refCnt());

            cancel.set(true);
            ByteBuf cancelBuf = encodePlayPacket(serverWireVersion, packetId, new WrapperPlayClientKeepAlive(5678L));
            assertFalse(channel.writeInbound(cancelBuf));
            assertEquals(5678L, observedId.get());
            assertNull(channel.readInbound());
            assertEquals(0, cancelBuf.refCnt());

            cancel.set(false);
            rewrite.set(true);
            ByteBuf rewriteBuf = encodePlayPacket(serverWireVersion, packetId, new WrapperPlayClientKeepAlive(42L));
            assertTrue(channel.writeInbound(rewriteBuf));
            ByteBuf rewritten = channel.readInbound();
            assertNotNull(rewritten);
            assertEquals(9999L, decodeKeepAlivePayload(rewritten, serverWireVersion));
            rewritten.release();
            assertEquals(0, rewritten.refCnt());
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    @Test
    @DisplayName("PacketEventsEncoder forwards, runs tasksAfterSend (including voidPromise), and cancels without leaking")
    public void testPacketEventsEncoderForwardCancelAndVoidPromise() {
        ClientVersion serverWireVersion = PacketEvents.getAPI().getServerManager().getVersion().toClientVersion();
        EmbeddedChannel channel = new EmbeddedChannel();
        User user = new User(channel, ConnectionState.PLAY, serverWireVersion, new UserProfile(UUID.randomUUID(), "Tester"));
        channel.pipeline().addLast(PacketEvents.ENCODER_NAME, new PacketEventsEncoder(user, PreViaState.NORMAL));

        try {
            AtomicBoolean cancel = new AtomicBoolean(false);
            AtomicBoolean postTaskRan = new AtomicBoolean(false);

            this.registeredListeners.add(PacketEvents.getAPI().getEventManager().onSend(
                    PacketType.Play.Server.KEEP_ALIVE,
                    WrapperPlayServerKeepAlive::new,
                    (event, packet) -> {
                        if (cancel.get()) {
                            event.setCancelled(true);
                        } else {
                            event.getTasksAfterSend().add(() -> postTaskRan.set(true));
                        }
                    }
            ));

            int packetId = PacketType.Play.Server.KEEP_ALIVE.getId(serverWireVersion);
            ByteBuf normalBuf = encodePlayPacket(serverWireVersion, packetId, new WrapperPlayServerKeepAlive(777L));
            assertTrue(channel.writeOutbound(normalBuf));
            assertTrue(postTaskRan.get());
            ByteBuf sent = channel.readOutbound();
            assertNotNull(sent);
            assertEquals(777L, decodeKeepAlivePayload(sent, serverWireVersion));
            sent.release();
            assertEquals(0, sent.refCnt());

            postTaskRan.set(false);
            ByteBuf voidBuf = encodePlayPacket(serverWireVersion, packetId, new WrapperPlayServerKeepAlive(888L));
            channel.writeAndFlush(voidBuf, channel.voidPromise());
            channel.runPendingTasks();
            assertTrue(postTaskRan.get(), "tasksAfterSend must still run when Mojang passes a voidPromise");
            ByteBuf sentVoid = channel.readOutbound();
            assertNotNull(sentVoid);
            sentVoid.release();
            assertEquals(0, sentVoid.refCnt());

            cancel.set(true);
            ByteBuf cancelBuf = encodePlayPacket(serverWireVersion, packetId, new WrapperPlayServerKeepAlive(999L));
            ChannelPromise promise = channel.newPromise();
            channel.writeAndFlush(cancelBuf, promise);
            assertTrue(promise.isSuccess());
            assertNull(channel.readOutbound());
            assertEquals(0, cancelBuf.refCnt());
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    @Test
    @DisplayName("PacketEventsEncoder hold queues FIFO and handlerRemoved releases held buffers without leaking")
    public void testPacketEventsEncoderHoldAndRemovalCleanup() throws Exception {
        ClientVersion serverWireVersion = PacketEvents.getAPI().getServerManager().getVersion().toClientVersion();
        EmbeddedChannel channel = new EmbeddedChannel();
        User user = new User(channel, ConnectionState.PLAY, serverWireVersion, new UserProfile(UUID.randomUUID(), "Tester"));
        PacketEventsEncoder encoder = new PacketEventsEncoder(user, PreViaState.NORMAL);
        channel.pipeline().addLast(PacketEvents.ENCODER_NAME, encoder);

        try {
            int packetId = PacketType.Play.Server.KEEP_ALIVE.getId(serverWireVersion);
            encoder.setHold(channel, true);
            ByteBuf first = encodePlayPacket(serverWireVersion, packetId, new WrapperPlayServerKeepAlive(1L));
            ByteBuf second = encodePlayPacket(serverWireVersion, packetId, new WrapperPlayServerKeepAlive(2L));
            channel.write(first);
            channel.write(second);
            channel.flush();
            assertNull(channel.readOutbound(), "Held messages must not be forwarded before setHold(false)");

            encoder.setHold(channel, false);
            channel.flush();
            ByteBuf out1 = channel.readOutbound();
            ByteBuf out2 = channel.readOutbound();
            assertNotNull(out1);
            assertNotNull(out2);
            assertEquals(1L, decodeKeepAlivePayload(out1, serverWireVersion));
            assertEquals(2L, decodeKeepAlivePayload(out2, serverWireVersion));
            out1.release();
            out2.release();
            assertEquals(0, out1.refCnt());
            assertEquals(0, out2.refCnt());

            encoder.setHold(channel, true);
            ByteBuf dropped = Unpooled.buffer(8).writeLong(3L);
            ChannelPromise droppedPromise = channel.newPromise();
            channel.write(dropped, droppedPromise);
            channel.pipeline().remove(encoder);

            assertEquals(0, dropped.refCnt(), "Queued buffers must be released when encoder is removed");
            assertTrue(droppedPromise.isDone());
            assertFalse(droppedPromise.isSuccess());
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    @Test
    @DisplayName("Paper ProtocolManagerImpl.receivePacket routes correctly across via-decoder, decompress, splitter, and closed topologies")
    public void testPaperReceivePacketRoutingMatrix() {
        ProtocolManagerImpl paperProtocol = new ProtocolManagerImpl();

        assertEquals(List.of("decoder"), runReceiveTopology(paperProtocol, List.of("decrypt", "splitter", "decompress", "via-decoder", "decoder")));
        assertEquals(List.of("decoder"), runReceiveTopology(paperProtocol, List.of("decrypt", "splitter", "decompress", "decoder")));
        assertEquals(List.of("decoder"), runReceiveTopology(paperProtocol, List.of("decrypt", "splitter", "decoder")));

        EmbeddedChannel closed = new EmbeddedChannel();
        closed.close();
        ByteBuf buf = Unpooled.buffer(4).writeInt(1);
        paperProtocol.receivePacket(closed, buf);
        assertEquals(0, buf.refCnt());
    }

    @Test
    @DisplayName("ProtocolManagerAbstract silent send/write/receive bypass PE handlers while normal calls pass through them")
    public void testSilentVsNormalPipelineBypass() {
        List<String> events = new ArrayList<>();
        EmbeddedChannel channel = new EmbeddedChannel();
        channel.pipeline()
                .addLast("head-out", new ChannelOutboundHandlerAdapter() {
                    @Override
                    public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
                        events.add("head-out");
                        super.write(ctx, msg, promise);
                    }
                })
                .addLast(PacketEvents.ENCODER_NAME, new ChannelOutboundHandlerAdapter() {
                    @Override
                    public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
                        events.add("pe-encoder");
                        super.write(ctx, msg, promise);
                    }
                })
                .addLast(PacketEvents.DECODER_NAME, new ChannelInboundHandlerAdapter() {
                    @Override
                    public void channelRead(ChannelHandlerContext ctx, Object msg) {
                        events.add("pe-decoder");
                        ctx.fireChannelRead(msg);
                    }
                })
                .addLast("tail-in", new ChannelInboundHandlerAdapter() {
                    @Override
                    public void channelRead(ChannelHandlerContext ctx, Object msg) {
                        events.add("tail-in");
                        ((ByteBuf) msg).release();
                    }
                });

        ProtocolManagerAbstract manager = new ProtocolManagerAbstract() {
            @Override
            public ProtocolVersion getPlatformVersion() {
                return ProtocolVersion.UNKNOWN;
            }
        };

        try {
            ByteBuf normalOut = Unpooled.buffer(4).writeInt(1);
            manager.sendPacket(channel, normalOut);
            assertEquals(List.of("pe-encoder", "head-out"), events);
            ByteBuf out1 = channel.readOutbound();
            assertNotNull(out1);
            out1.release();
            assertEquals(0, out1.refCnt());

            events.clear();
            ByteBuf silentOut = Unpooled.buffer(4).writeInt(2);
            manager.sendPacketSilently(channel, silentOut);
            assertEquals(List.of("head-out"), events);
            ByteBuf out2 = channel.readOutbound();
            assertNotNull(out2);
            out2.release();
            assertEquals(0, out2.refCnt());

            events.clear();
            ByteBuf normalIn = Unpooled.buffer(4).writeInt(3);
            manager.receivePacket(channel, normalIn);
            assertEquals(List.of("pe-decoder", "tail-in"), events);
            assertEquals(0, normalIn.refCnt());

            events.clear();
            ByteBuf silentIn = Unpooled.buffer(4).writeInt(4);
            manager.receivePacketSilently(channel, silentIn);
            assertEquals(List.of("tail-in"), events);
            assertEquals(0, silentIn.refCnt());
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    private static List<String> runReceiveTopology(ProtocolManagerImpl paperProtocol, List<String> handlerNames) {
        List<String> visited = new ArrayList<>();
        EmbeddedChannel channel = new EmbeddedChannel();
        for (String name : handlerNames) {
            boolean isTerminal = name.equals("decoder");
            channel.pipeline().addLast(name, new ChannelInboundHandlerAdapter() {
                @Override
                public void channelRead(ChannelHandlerContext ctx, Object msg) {
                    visited.add(name);
                    if (isTerminal) {
                        ((ByteBuf) msg).release();
                    } else {
                        ctx.fireChannelRead(msg);
                    }
                }
            });
        }
        try {
            ByteBuf buf = Unpooled.buffer(4).writeInt(123);
            paperProtocol.receivePacket(channel, buf);
            assertEquals(0, buf.refCnt(), "Buffer leaked in topology " + handlerNames);
            return visited;
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    private static ByteBuf encodePlayPacket(ClientVersion version, int packetId, PacketWrapper<?> wrapper) {
        ByteBuf buf = Unpooled.buffer();
        PacketWrapper<?> idWriter = PacketWrapper.createUniversalPacketWrapper(buf);
        idWriter.writeVarInt(packetId);
        wrapper.setBuffer(buf);
        wrapper.setServerVersion(version.toServerVersion());
        wrapper.write();
        return buf;
    }

    private static long decodeKeepAlivePayload(ByteBuf buf, ClientVersion version) {
        PacketWrapper<?> reader = PacketWrapper.createUniversalPacketWrapper(buf);
        reader.setServerVersion(version.toServerVersion());
        reader.readVarInt();
        return reader.readLong();
    }
}
