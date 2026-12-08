package com.github.retrooper.packetevents.test;

import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.color.AlphaColor;
import com.github.retrooper.packetevents.protocol.color.Color;
import com.github.retrooper.packetevents.protocol.nbt.NBTFloat;
import com.github.retrooper.packetevents.protocol.nbt.NBTList;
import com.github.retrooper.packetevents.protocol.nbt.NBTType;
import com.github.retrooper.packetevents.protocol.util.NbtCodecException;
import com.github.retrooper.packetevents.protocol.util.NbtCodecs;
import com.github.retrooper.packetevents.protocol.world.chunk.palette.GlobalPalette;
import com.github.retrooper.packetevents.protocol.world.chunk.palette.ListPalette;
import com.github.retrooper.packetevents.protocol.world.chunk.storage.BitStorage;
import com.github.retrooper.packetevents.test.base.BaseDummyAPITest;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class PaletteAndColorCodecTest extends BaseDummyAPITest {

    @Test
    @DisplayName("NbtCodecs RGB_COLOR and ARGB_COLOR decode float lists and reject wrong arity")
    public void testColorFloatListDecoding() {
        PacketWrapper<?> dummy = PacketWrapper.createDummyWrapper(ClientVersion.V_26_4);

        NBTList<NBTFloat> rgbList = new NBTList<>(NBTType.FLOAT, Arrays.asList(
                new NBTFloat(1.0f), new NBTFloat(0.5f), new NBTFloat(0.0f)));
        Color decodedRgb = NbtCodecs.RGB_COLOR.decode(rgbList, dummy);
        assertEquals(new Color(1.0f, 0.5f, 0.0f), decodedRgb);

        NBTList<NBTFloat> argbList = new NBTList<>(NBTType.FLOAT, Arrays.asList(
                new NBTFloat(0.25f), new NBTFloat(0.5f), new NBTFloat(0.75f), new NBTFloat(1.0f)));
        AlphaColor decodedArgb = NbtCodecs.ARGB_COLOR.decode(argbList, dummy);
        assertEquals(new AlphaColor(1.0f, 0.25f, 0.5f, 0.75f), decodedArgb);

        NBTList<NBTFloat> badList = new NBTList<>(NBTType.FLOAT, Arrays.asList(new NBTFloat(1.0f)));
        assertThrows(NbtCodecException.class, () -> NbtCodecs.RGB_COLOR.decode(badList, dummy));
        assertThrows(NbtCodecException.class, () -> NbtCodecs.ARGB_COLOR.decode(badList, dummy));
    }

    @Test
    @DisplayName("BitStorage, ListPalette, and GlobalPalette implement value equality and hashCode")
    public void testStorageAndPaletteEquality() {
        BitStorage s1 = new BitStorage(4, 64);
        BitStorage s2 = new BitStorage(4, 64);
        s1.set(5, 7);
        s2.set(5, 7);
        assertEquals(s1, s2);
        assertEquals(s1.hashCode(), s2.hashCode());
        s2.set(5, 3);
        assertNotEquals(s1, s2);

        ListPalette p1 = new ListPalette(4, new int[]{10, 20, 30});
        ListPalette p2 = new ListPalette(4, new int[]{10, 20, 30});
        ListPalette p3 = new ListPalette(4, new int[]{10, 20, 31});
        assertEquals(p1, p2);
        assertEquals(p1.hashCode(), p2.hashCode());
        assertNotEquals(p1, p3);

        assertEquals(GlobalPalette.INSTANCE, new GlobalPalette());
        assertEquals(GlobalPalette.INSTANCE.hashCode(), new GlobalPalette().hashCode());
    }
}
