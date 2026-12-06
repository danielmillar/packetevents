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

import com.github.retrooper.packetevents.netty.channel.ChannelOperator;
import com.github.retrooper.packetevents.protocol.ProtocolVersion;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.test.base.BaseDummyAPITest;
import io.github.retrooper.packetevents.impl.netty.NettyManagerImpl;
import io.github.retrooper.packetevents.impl.netty.manager.protocol.ProtocolManagerAbstract;
import io.github.retrooper.packetevents.manager.protocol.ProtocolManagerImpl;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

public class NettyCommonTest extends BaseDummyAPITest {

    @Test
    @DisplayName("ChannelOperatorImpl handles null channel and missing pipeline context without leaking buffers")
    public void testChannelOperatorNullAndMissingContext() {
        ChannelOperator operator = new NettyManagerImpl().getChannelOperator();
        assertFalse(operator.isOpen(null));

        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            ByteBuf writeBuf = Unpooled.buffer(4).writeInt(1);
            assertNull(operator.writeInContext(channel, "missing-handler", writeBuf));
            assertEquals(0, writeBuf.refCnt());

            ByteBuf flushBuf = Unpooled.buffer(4).writeInt(2);
            assertNull(operator.writeAndFlushInContext(channel, "missing-handler", flushBuf));
            assertEquals(0, flushBuf.refCnt());

            ByteBuf readBuf = Unpooled.buffer(4).writeInt(3);
            assertNull(operator.fireChannelReadInContext(channel, "missing-handler", readBuf));
            assertEquals(0, readBuf.refCnt());

            assertNull(operator.flushInContext(channel, "missing-handler"));
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    @Test
    @DisplayName("ProtocolManagerAbstract safely releases buffers on closed channels and handles null users")
    public void testProtocolManagerAbstractSafety() {
        ProtocolManagerAbstract protocolManager = new ProtocolManagerAbstract() {
            @Override
            public ProtocolVersion getPlatformVersion() {
                return ProtocolVersion.UNKNOWN;
            }
        };

        EmbeddedChannel closed = new EmbeddedChannel();
        closed.close();

        ByteBuf buf = Unpooled.buffer(4).writeInt(42);
        protocolManager.sendPacket(closed, buf);
        assertEquals(0, buf.refCnt());

        protocolManager.sendPacket(null, buf);
        assertEquals(ClientVersion.UNKNOWN, protocolManager.getClientVersion(closed));
    }

    @Test
    @DisplayName("Paper ProtocolManagerImpl receivePacket skips decrypt and splitter when decompress is absent")
    public void testPaperReceivePacketSkipsSplitterWhenEncrypted() {
        List<String> visited = new ArrayList<>();
        EmbeddedChannel channel = new EmbeddedChannel();
        channel.pipeline()
                .addLast("decrypt", new ChannelInboundHandlerAdapter() {
                    @Override
                    public void channelRead(ChannelHandlerContext ctx, Object msg) {
                        visited.add("decrypt");
                        ctx.fireChannelRead(msg);
                    }
                })
                .addLast("splitter", new ChannelInboundHandlerAdapter() {
                    @Override
                    public void channelRead(ChannelHandlerContext ctx, Object msg) {
                        visited.add("splitter");
                        ctx.fireChannelRead(msg);
                    }
                })
                .addLast("decoder", new ChannelInboundHandlerAdapter() {
                    @Override
                    public void channelRead(ChannelHandlerContext ctx, Object msg) {
                        visited.add("decoder");
                        ((ByteBuf) msg).release();
                    }
                });

        try {
            ProtocolManagerImpl paperProtocol = new ProtocolManagerImpl();
            ByteBuf buf = Unpooled.buffer(4).writeInt(99);
            paperProtocol.receivePacket(channel, buf);

            assertEquals(List.of("decoder"), visited);
            assertEquals(0, buf.refCnt());
        } finally {
            channel.finishAndReleaseAll();
        }
    }
}
