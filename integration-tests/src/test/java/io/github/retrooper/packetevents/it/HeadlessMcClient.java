package io.github.retrooper.packetevents.it;

import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.handler.codec.ByteToMessageDecoder;
import io.netty.handler.codec.MessageToByteEncoder;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

final class HeadlessMcClient implements AutoCloseable {

    record ProtocolIds(
            int protocolVersion,
            int cfgFinishOut,
            int cfgFinishIn,
            int cfgKnownPacksOut,
            int cfgKnownPacksIn,
            int cfgKeepAliveOut,
            int cfgKeepAliveIn,
            int playKeepAliveOut,
            int playKeepAliveIn,
            int playUseItemIn,
            int playBlockUpdateOut,
            int playAddEntityOut,
            int playEntityDataOut,
            int playBossEventOut,
            int playBundleDelimiterOut,
            int playDisconnectOut
    ) {
        static ProtocolIds forMcVersion(String mcVersion) {
            return switch (mcVersion) {
                case "1.21.11" -> new ProtocolIds(774, 3, 3, 14, 7, 4, 4, 43, 27, 64, 8, 1, 97, 9, 0, 32);
                case "26.1.2" -> new ProtocolIds(775, 3, 3, 14, 7, 4, 4, 44, 28, 67, 8, 1, 99, 9, 0, 32);
                case "26.2" -> new ProtocolIds(776, 3, 3, 14, 7, 4, 4, 44, 28, 67, 8, 1, 99, 9, 0, 32);
                case "26.3" -> new ProtocolIds(777, 3, 3, 15, 7, 4, 4, 45, 28, 67, 8, 1, 101, 9, 0, 32);
                case "26.4-rc-2" -> new ProtocolIds(0x40000161, 3, 3, 15, 7, 4, 4, 46, 28, 67, 9, 1, 102, 10, 0, 33);
                case "26.4" -> new ProtocolIds(778, 3, 3, 15, 7, 4, 4, 46, 28, 67, 9, 1, 102, 10, 0, 33);
                default -> throw new IllegalArgumentException("Unsupported MC version: " + mcVersion);
            };
        }
    }

    private enum State { LOGIN, CONFIGURATION, PLAY }

    private final ProtocolIds ids;
    private final String username;
    private final EventLoopGroup group = new NioEventLoopGroup(1);
    private final AtomicInteger compressionThreshold = new AtomicInteger(-1);
    private final AtomicInteger pendingCompressionThreshold = new AtomicInteger(-1);
    private final CompletableFuture<Void> playReady = new CompletableFuture<>();
    private final Set<Integer> receivedPlayPacketIds = ConcurrentHashMap.newKeySet();
    private final AtomicReference<String> disconnectReason = new AtomicReference<>();
    private volatile State state = State.LOGIN;
    private Channel channel;

    HeadlessMcClient(ProtocolIds ids, String username) {
        this.ids = ids;
        this.username = username;
    }

    void connect(String host, int port) throws InterruptedException {
        Bootstrap bootstrap = new Bootstrap()
                .group(group)
                .channel(NioSocketChannel.class)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 10_000)
                .handler(new ChannelInitializer<SocketChannel>() {
                    @Override
                    protected void initChannel(SocketChannel ch) {
                        ch.pipeline()
                                .addLast("frame-decoder", new VarIntFrameDecoder())
                                .addLast("frame-encoder", new VarIntFrameEncoder())
                                .addLast("compression-decoder", new CompressionDecoder(compressionThreshold))
                                .addLast("compression-encoder", new CompressionEncoder(compressionThreshold))
                                .addLast("handler", new ClientHandler());
                    }
                });

        this.channel = bootstrap.connect(host, port).sync().channel();

        // Handshake (C->S 0x00)
        ByteBuf handshake = Unpooled.buffer();
        writeVarInt(handshake, 0x00);
        writeVarInt(handshake, ids.protocolVersion());
        writeString(handshake, host);
        handshake.writeShort(port);
        writeVarInt(handshake, 2);
        channel.write(handshake);

        // Login Start (C->S 0x00)
        UUID offlineUuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + username).getBytes(StandardCharsets.UTF_8));
        ByteBuf loginStart = Unpooled.buffer();
        writeVarInt(loginStart, 0x00);
        writeString(loginStart, username);
        loginStart.writeLong(offlineUuid.getMostSignificantBits());
        loginStart.writeLong(offlineUuid.getLeastSignificantBits());
        channel.writeAndFlush(loginStart);
    }

    void awaitPlay(Duration timeout) throws Exception {
        playReady.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
    }

    void sendPlayKeepAlive(long keepAliveId) {
        ByteBuf buf = Unpooled.buffer();
        writeVarInt(buf, ids.playKeepAliveIn());
        buf.writeLong(keepAliveId);
        channel.writeAndFlush(buf);
    }

    void sendPlayUseItem(int hand, int sequence, float yaw, float pitch) {
        ByteBuf buf = Unpooled.buffer();
        writeVarInt(buf, ids.playUseItemIn());
        writeVarInt(buf, hand);
        writeVarInt(buf, sequence);
        buf.writeFloat(yaw);
        buf.writeFloat(pitch);
        channel.writeAndFlush(buf);
    }

    Set<Integer> receivedPlayPacketIds() {
        return receivedPlayPacketIds;
    }

    String disconnectReason() {
        return disconnectReason.get();
    }

    boolean isConnected() {
        return channel != null && channel.isActive();
    }

    @Override
    public void close() {
        if (channel != null) {
            channel.close().syncUninterruptibly();
        }
        group.shutdownGracefully(0, 1, TimeUnit.SECONDS).syncUninterruptibly();
    }

    private final class ClientHandler extends SimpleChannelInboundHandler<ByteBuf> {
        @Override
        protected void channelRead0(ChannelHandlerContext ctx, ByteBuf msg) {
            int packetId = readVarInt(msg);
            switch (state) {
                case LOGIN -> handleLogin(ctx, packetId, msg);
                case CONFIGURATION -> handleConfiguration(ctx, packetId, msg);
                case PLAY -> handlePlay(ctx, packetId, msg);
            }
        }

        private void handleLogin(ChannelHandlerContext ctx, int packetId, ByteBuf msg) {
            if (packetId == 0x00) {
                String reason = readString(msg);
                disconnectReason.set("LOGIN_DISCONNECT: " + reason);
                playReady.completeExceptionally(new IllegalStateException(disconnectReason.get()));
            } else if (packetId == 0x03) {
                int threshold = readVarInt(msg);
                if (ids.protocolVersion() >= 778) {
                    pendingCompressionThreshold.set(threshold);
                } else {
                    compressionThreshold.set(threshold);
                }
            } else if (packetId == 0x06 && ids.protocolVersion() >= 778) {
                byte options = msg.readByte();
                ByteBuf applied = Unpooled.buffer();
                writeVarInt(applied, 0x05);
                ctx.writeAndFlush(applied);
                if ((options & 2) != 0) {
                    compressionThreshold.set(pendingCompressionThreshold.get());
                }
            } else if (packetId == 0x02) {
                boolean enableCompression = ids.protocolVersion() >= 778
                        && msg.readableBytes() > 0
                        && (msg.getByte(msg.writerIndex() - 1) & 2) != 0;
                state = State.CONFIGURATION;
                ByteBuf ack = Unpooled.buffer();
                writeVarInt(ack, 0x03);
                ctx.writeAndFlush(ack);
                if (enableCompression) {
                    compressionThreshold.set(pendingCompressionThreshold.get());
                }
            }
        }

        private void handleConfiguration(ChannelHandlerContext ctx, int packetId, ByteBuf msg) {
            if (packetId == 0x02) {
                disconnectReason.set("CONFIG_DISCONNECT");
                playReady.completeExceptionally(new IllegalStateException("Disconnected during CONFIGURATION"));
            } else if (packetId == ids.cfgKeepAliveOut()) {
                long ka = msg.readLong();
                ByteBuf reply = Unpooled.buffer();
                writeVarInt(reply, ids.cfgKeepAliveIn());
                reply.writeLong(ka);
                ctx.writeAndFlush(reply);
            } else if (packetId == ids.cfgKnownPacksOut()) {
                ByteBuf reply = Unpooled.buffer();
                writeVarInt(reply, ids.cfgKnownPacksIn());
                writeVarInt(reply, 0);
                ctx.writeAndFlush(reply);
            } else if (packetId == ids.cfgFinishOut()) {
                state = State.PLAY;
                ByteBuf ack = Unpooled.buffer();
                writeVarInt(ack, ids.cfgFinishIn());
                ctx.writeAndFlush(ack);
                playReady.complete(null);
            }
        }

        private void handlePlay(ChannelHandlerContext ctx, int packetId, ByteBuf msg) {
            receivedPlayPacketIds.add(packetId);
            if (packetId == ids.playDisconnectOut()) {
                disconnectReason.set("PLAY_DISCONNECT");
            } else if (packetId == ids.playKeepAliveOut()) {
                long ka = msg.readLong();
                ByteBuf reply = Unpooled.buffer();
                writeVarInt(reply, ids.playKeepAliveIn());
                reply.writeLong(ka);
                ctx.writeAndFlush(reply);
            }
        }

        @Override
        public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
            disconnectReason.compareAndSet(null, "CLIENT_EXCEPTION: " + cause);
            playReady.completeExceptionally(cause);
            ctx.close();
        }
    }

    private static final class VarIntFrameDecoder extends ByteToMessageDecoder {
        @Override
        protected void decode(ChannelHandlerContext ctx, ByteBuf in, List<Object> out) {
            in.markReaderIndex();
            int len = tryReadVarInt(in);
            if (len < 0) {
                in.resetReaderIndex();
                return;
            }
            if (in.readableBytes() < len) {
                in.resetReaderIndex();
                return;
            }
            out.add(in.readRetainedSlice(len));
        }
    }

    private static final class VarIntFrameEncoder extends MessageToByteEncoder<ByteBuf> {
        @Override
        protected void encode(ChannelHandlerContext ctx, ByteBuf msg, ByteBuf out) {
            writeVarInt(out, msg.readableBytes());
            out.writeBytes(msg);
        }
    }

    private static final class CompressionDecoder extends ByteToMessageDecoder {
        private final AtomicInteger threshold;

        CompressionDecoder(AtomicInteger threshold) {
            this.threshold = threshold;
        }

        @Override
        protected void decode(ChannelHandlerContext ctx, ByteBuf in, List<Object> out) throws Exception {
            if (threshold.get() < 0) {
                out.add(in.readRetainedSlice(in.readableBytes()));
                return;
            }
            int uncompressedLen = readVarInt(in);
            if (uncompressedLen == 0) {
                out.add(in.readRetainedSlice(in.readableBytes()));
                return;
            }
            byte[] compressed = new byte[in.readableBytes()];
            in.readBytes(compressed);
            Inflater inflater = new Inflater();
            try {
                inflater.setInput(compressed);
                byte[] inflated = new byte[uncompressedLen];
                int actual = inflater.inflate(inflated);
                out.add(Unpooled.wrappedBuffer(inflated, 0, actual));
            } finally {
                inflater.end();
            }
        }
    }

    private static final class CompressionEncoder extends MessageToByteEncoder<ByteBuf> {
        private final AtomicInteger threshold;

        CompressionEncoder(AtomicInteger threshold) {
            this.threshold = threshold;
        }

        @Override
        protected void encode(ChannelHandlerContext ctx, ByteBuf msg, ByteBuf out) {
            int t = threshold.get();
            if (t < 0) {
                out.writeBytes(msg);
                return;
            }
            int len = msg.readableBytes();
            if (len < t) {
                writeVarInt(out, 0);
                out.writeBytes(msg);
                return;
            }
            byte[] raw = new byte[len];
            msg.readBytes(raw);
            Deflater deflater = new Deflater();
            try {
                deflater.setInput(raw);
                deflater.finish();
                writeVarInt(out, len);
                byte[] chunk = new byte[4096];
                while (!deflater.finished()) {
                    int count = deflater.deflate(chunk);
                    out.writeBytes(chunk, 0, count);
                }
            } finally {
                deflater.end();
            }
        }
    }

    private static int tryReadVarInt(ByteBuf buf) {
        int numRead = 0;
        int result = 0;
        byte read;
        do {
            if (!buf.isReadable()) {
                return -1;
            }
            read = buf.readByte();
            result |= (read & 0x7F) << (7 * numRead);
            numRead++;
            if (numRead > 5) {
                throw new IllegalArgumentException("VarInt too big");
            }
        } while ((read & 0x80) != 0);
        return result;
    }

    private static int readVarInt(ByteBuf buf) {
        int val = tryReadVarInt(buf);
        if (val < 0) {
            throw new IllegalStateException("Truncated VarInt");
        }
        return val;
    }

    private static void writeVarInt(ByteBuf buf, int value) {
        int v = value;
        while ((v & ~0x7F) != 0) {
            buf.writeByte((v & 0x7F) | 0x80);
            v >>>= 7;
        }
        buf.writeByte(v);
    }

    private static String readString(ByteBuf buf) {
        int len = readVarInt(buf);
        byte[] bytes = new byte[len];
        buf.readBytes(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static void writeString(ByteBuf buf, String s) {
        byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
        writeVarInt(buf, bytes.length);
        buf.writeBytes(bytes);
    }
}
