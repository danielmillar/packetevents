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

import com.github.retrooper.packetevents.event.PacketReceiveEvent;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.ConnectionState;
import com.github.retrooper.packetevents.protocol.PacketSide;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.packettype.PacketTypeCommon;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.protocol.player.UserProfile;
import com.github.retrooper.packetevents.test.base.BaseDummyAPITest;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

public class AllPacketsVanillaOracleTest extends BaseDummyAPITest {

    private static final HexFormat HEX = HexFormat.of();

    @ParameterizedTest
    @EnumSource(value = ServerVersion.class, names = {"V_1_21_11", "V_26_1", "V_26_2", "V_26_3", "V_26_4"})
    @DisplayName("All synthesized Mojang StreamCodec packets round-trip byte-for-byte through PacketEvents wrappers")
    public void testAllVanillaStreamCodecPackets(ServerVersion version) throws Exception {
        ClientVersion clientVersion = version.toClientVersion();
        String resourcePath = "/wire-oracle/vanilla_packets_" + clientVersion.name() + ".json";
        JsonObject root;
        try (InputStream stream = AllPacketsVanillaOracleTest.class.getResourceAsStream(resourcePath)) {
            assertNotNull(stream, "Missing oracle resource " + resourcePath);
            root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }

        JsonArray packets = root.getAsJsonArray("packets");
        User user = new User(null, ConnectionState.PLAY, clientVersion, new UserProfile(UUID.randomUUID(), "Oracle"));

        int tested = 0;
        int exactMatches = 0;
        List<String> failures = new ArrayList<>();

        for (int i = 0; i < packets.size(); i++) {
            JsonObject p = packets.get(i).getAsJsonObject();
            String phase = p.get("phase").getAsString();
            String direction = p.get("direction").getAsString();
            String name = p.get("name").getAsString();
            int id = p.get("id").getAsInt();
            String expectedHex = p.get("hex").getAsString();
            byte[] expectedBytes = HEX.parseHex(expectedHex);

            ConnectionState state = toConnectionState(phase);
            PacketSide side = direction.equals("clientbound") ? PacketSide.SERVER : PacketSide.CLIENT;
            PacketTypeCommon packetType = PacketType.getById(side, state, clientVersion, id);
            assertNotNull(packetType, "Missing PacketType for " + phase + "/" + direction + "/" + name);

            Class<? extends PacketWrapper<?>> wrapperClass = packetType.getWrapperClass();
            if (wrapperClass == null) {
                continue;
            }

            Constructor<? extends PacketWrapper<?>> eventCtor = findEventConstructor(wrapperClass, side);
            if (eventCtor == null) {
                continue;
            }

            tested++;
            ByteBuf readBuf = Unpooled.wrappedBuffer(expectedBytes);
            try {
                PacketWrapper<?> wrapper;
                if (side == PacketSide.SERVER) {
                    PacketSendEvent event = new PacketSendEvent(
                            id, packetType, version, null, user, null, readBuf) {
                    };
                    wrapper = eventCtor.newInstance(event);
                } else {
                    PacketReceiveEvent event = new PacketReceiveEvent(
                            id, packetType, version, null, user, null, readBuf) {
                    };
                    wrapper = eventCtor.newInstance(event);
                }

                if (readBuf.readableBytes() != 0) {
                    failures.add(label(phase, direction, name, wrapperClass)
                            + " READ trailing=" + readBuf.readableBytes() + " (expectedHex=" + expectedHex + ")");
                    continue;
                }

                ByteBuf writeBuf = Unpooled.buffer();
                try {
                    wrapper.setBuffer(writeBuf);
                    wrapper.setServerVersion(version);
                    wrapper.write();
                    byte[] actualBytes = new byte[writeBuf.readableBytes()];
                    writeBuf.readBytes(actualBytes);
                    String actualHex = HEX.formatHex(actualBytes);
                    if (expectedHex.equals(actualHex)) {
                        exactMatches++;
                    } else {
                        failures.add(label(phase, direction, name, wrapperClass)
                                + " WRITE mismatch: expected=" + expectedHex + " actual=" + actualHex);
                    }
                } finally {
                    writeBuf.release();
                }
            } catch (InvocationTargetException ite) {
                Throwable cause = ite.getCause() != null ? ite.getCause() : ite;
                failures.add(label(phase, direction, name, wrapperClass)
                        + " READ threw " + cause.getClass().getSimpleName() + ": " + cause.getMessage());
            } catch (Throwable t) {
                failures.add(label(phase, direction, name, wrapperClass)
                        + " threw " + t.getClass().getSimpleName() + ": " + t.getMessage());
            } finally {
                readBuf.release();
            }
        }

        assertTrue(tested >= 150, "Expected at least 150 tested wrappers on " + version + ", got " + tested);
        if (!failures.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            sb.append(version).append(": ").append(exactMatches).append("/").append(tested)
                    .append(" exact matches, ").append(failures.size()).append(" failures:\n");
            for (String f : failures) {
                sb.append("  - ").append(f).append('\n');
            }
            fail(sb.toString());
        }
    }

    private static Constructor<? extends PacketWrapper<?>> findEventConstructor(
            Class<? extends PacketWrapper<?>> wrapperClass,
            PacketSide side
    ) {
        Class<?> eventClass = side == PacketSide.SERVER ? PacketSendEvent.class : PacketReceiveEvent.class;
        try {
            return wrapperClass.getConstructor(eventClass);
        } catch (NoSuchMethodException e) {
            return null;
        }
    }

    private static ConnectionState toConnectionState(String phase) {
        return switch (phase) {
            case "handshake" -> ConnectionState.HANDSHAKING;
            case "status" -> ConnectionState.STATUS;
            case "login" -> ConnectionState.LOGIN;
            case "configuration" -> ConnectionState.CONFIGURATION;
            case "play" -> ConnectionState.PLAY;
            default -> throw new IllegalArgumentException("Unknown phase: " + phase);
        };
    }

    private static String label(String phase, String direction, String name, Class<?> wrapperClass) {
        return phase + "/" + direction + "/" + name + " (" + wrapperClass.getSimpleName() + ")";
    }
}
