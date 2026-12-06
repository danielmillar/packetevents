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
import com.github.retrooper.packetevents.protocol.component.ComponentTypes;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import com.github.retrooper.packetevents.protocol.item.type.ItemTypes;
import com.github.retrooper.packetevents.protocol.nbt.NBTLimiter;
import com.github.retrooper.packetevents.protocol.nbt.NBTType;
import com.github.retrooper.packetevents.protocol.nbt.serializer.DefaultNBTSerializer;
import com.github.retrooper.packetevents.test.base.BaseDummyAPITest;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufInputStream;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.DataInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class WireAndNbtAdversarialTest extends BaseDummyAPITest {

    @Test
    @DisplayName("PacketWrapper.readVarLong rejects overlong >10-byte VarLong streams")
    public void testReadVarLongRejectsOverlong() {
        byte[] elevenBytes = new byte[]{
                (byte) 0x80, (byte) 0x80, (byte) 0x80, (byte) 0x80, (byte) 0x80,
                (byte) 0x80, (byte) 0x80, (byte) 0x80, (byte) 0x80, (byte) 0x80,
                0x01
        };
        ByteBuf buf = Unpooled.wrappedBuffer(elevenBytes);
        try {
            PacketWrapper<?> r = PacketWrapper.createUniversalPacketWrapper(buf);
            assertThrows(RuntimeException.class, r::readVarLong,
                    "readVarLong() must reject VarLongs longer than 10 bytes");
        } finally {
            buf.release();
        }
    }

    @Test
    @DisplayName("PacketWrapper.readString(Integer.MAX_VALUE) does not overflow maxLen * 4")
    public void testReadStringMaxIntDoesNotOverflow() {
        ByteBuf buf = Unpooled.buffer();
        try {
            PacketWrapper<?> w = PacketWrapper.createUniversalPacketWrapper(buf);
            w.writeString("ok");
            PacketWrapper<?> r = PacketWrapper.createUniversalPacketWrapper(buf);
            assertEquals("ok", r.readString(Integer.MAX_VALUE));
        } finally {
            buf.release();
        }
    }

    @Test
    @DisplayName("PacketWrapper.writeLengthPrefixed does not leak its temporary payload ByteBuf")
    public void testWriteLengthPrefixedNoLeak() {
        ByteBuf buf = Unpooled.buffer();
        try {
            PacketWrapper<?> w = PacketWrapper.createUniversalPacketWrapper(buf);
            w.setServerVersion(ServerVersion.V_26_3);
            final ByteBuf[] capturedPayload = new ByteBuf[1];
            w.writeLengthPrefixed(42, (wrapper, val) -> {
                capturedPayload[0] = (ByteBuf) wrapper.getBuffer();
                wrapper.writeVarInt(val);
            });
            assertNotEquals(buf, capturedPayload[0]);
            assertEquals(0, capturedPayload[0].refCnt(),
                    "writeLengthPrefixed leaked its temporary payload ByteBuf (refCnt=" + capturedPayload[0].refCnt() + ")");
        } finally {
            buf.release();
        }
    }

    @Test
    @DisplayName("PacketWrapper rejects negative lengths on arrays and collections cleanly with IllegalArgumentException")
    public void testPacketWrapperRejectsNegativeLengths() {
        ByteBuf buf = Unpooled.buffer();
        try {
            PacketWrapper<?> w = PacketWrapper.createUniversalPacketWrapper(buf);
            w.writeVarInt(-1);
            PacketWrapper<?> r = PacketWrapper.createUniversalPacketWrapper(buf);
            assertThrows(IllegalArgumentException.class, () -> r.readByteArray(16),
                    "readByteArray should reject negative length with IllegalArgumentException, not NegativeArraySizeException");
        } finally {
            buf.release();
        }

        ByteBuf listBuf = Unpooled.buffer();
        try {
            PacketWrapper<?> w = PacketWrapper.createUniversalPacketWrapper(listBuf);
            w.writeVarInt(-5);
            PacketWrapper<?> r = PacketWrapper.createUniversalPacketWrapper(listBuf);
            assertThrows(IllegalArgumentException.class, () -> r.readList(PacketWrapper::readVarInt),
                    "readList should reject negative element count");
        } finally {
            listBuf.release();
        }
    }

    @Test
    @DisplayName("DefaultNBTSerializer rejects integer-overflow NBTList size before allocating memory")
    public void testDefaultNbtSerializerListOverflowDoS() {
        ByteBuf buf = Unpooled.buffer();
        try {
            buf.writeByte(9);
            buf.writeByte(1);
            buf.writeInt(0x40000001);

            NBTLimiter limiter = NBTLimiter.forBuffer(buf, 1024);
            try {
                DefaultNBTSerializer.INSTANCE.deserializeTag(
                        limiter, new DataInputStream(new ByteBufInputStream(buf)), false);
                throw new AssertionError("Expected IllegalArgumentException for overflow NBTList size 0x40000001");
            } catch (IllegalArgumentException expected) {
            } catch (OutOfMemoryError oom) {
                throw new AssertionError("6-byte NBTList payload (size=0x40000001) bypassed NBTLimiter and caused OutOfMemoryError", oom);
            } catch (Exception e) {
                throw new AssertionError("Expected IllegalArgumentException, got " + e, e);
            }
        } finally {
            buf.release();
        }
    }

    @Test
    @DisplayName("DefaultNBTSerializer rejects negative INT_ARRAY length with IllegalArgumentException")
    public void testDefaultNbtSerializerNegativeIntArrayLength() {
        ByteBuf buf = Unpooled.buffer();
        try {
            buf.writeByte(11);
            buf.writeInt(-1073741824);

            NBTLimiter limiter = NBTLimiter.forBuffer(buf, 1024);
            assertThrows(IllegalArgumentException.class, () ->
                            DefaultNBTSerializer.INSTANCE.deserializeTag(
                                    limiter, new DataInputStream(new ByteBufInputStream(buf)), false),
                    "Negative INT_ARRAY length must be rejected before NegativeArraySizeException");
        } finally {
            buf.release();
        }
    }

    @Test
    @DisplayName("ItemStack.split with negative count never dupes items or mutates ItemStack.EMPTY")
    public void testItemStackNegativeSplitAndEmptyImmutability() {
        ItemStack stack = ItemStack.builder().type(ItemTypes.DIAMOND).amount(5).build();
        try {
            ItemStack taken = stack.split(-3);
            assertTrue(stack.getAmount() <= 5,
                    "ItemStack.split(-3) increased stack amount from 5 to " + stack.getAmount());
            assertTrue(taken.getAmount() >= 0,
                    "ItemStack.split(-3) returned negative stack amount: " + taken.getAmount());
        } catch (IllegalArgumentException ignored) {
        }

        int emptyBefore = ItemStack.EMPTY.getAmount();
        try {
            ItemStack.EMPTY.split(-1);
            assertEquals(emptyBefore, ItemStack.EMPTY.getAmount(),
                    "ItemStack.EMPTY.split(-1) mutated the global ItemStack.EMPTY singleton!");
        } catch (IllegalArgumentException ignored) {
        } finally {
            if (ItemStack.EMPTY.getAmount() != emptyBefore) {
                ItemStack.EMPTY.setAmount(emptyBefore);
            }
        }
    }

    @Test
    @DisplayName("ItemStack.equals is unaffected by calling getComponents() lazily")
    public void testItemStackLazyComponentsEquals() {
        ItemStack a = ItemStack.builder().type(ItemTypes.STONE).amount(1).build();
        ItemStack b = ItemStack.builder().type(ItemTypes.STONE).amount(1).build();
        assertEquals(a, b);
        b.getComponents();
        assertEquals(a, b, "Calling getComponents() on an unmodified ItemStack broke equals()");
    }

    @Test
    @DisplayName("ItemStack.Builder preserves component patches regardless of .type() call ordering")
    public void testItemStackBuilderOrdering() {
        ItemStack stack = ItemStack.builder()
                .component(ComponentTypes.DAMAGE, 10)
                .type(ItemTypes.DIAMOND_SWORD)
                .amount(1)
                .build();
        assertEquals(ItemTypes.DIAMOND_SWORD, stack.getType());
        assertEquals(10, stack.getComponentOr(ComponentTypes.DAMAGE, 0));
    }
}
