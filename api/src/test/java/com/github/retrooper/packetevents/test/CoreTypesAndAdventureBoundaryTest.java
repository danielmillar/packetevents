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

import com.github.retrooper.packetevents.protocol.chat.filter.FilterMask;
import com.github.retrooper.packetevents.protocol.color.AlphaColor;
import com.github.retrooper.packetevents.protocol.color.Color;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.resources.ResourceLocation;
import com.github.retrooper.packetevents.test.base.BaseDummyAPITest;
import com.github.retrooper.packetevents.util.Vector3d;
import com.github.retrooper.packetevents.util.Vector3f;
import com.github.retrooper.packetevents.util.Vector3i;
import com.github.retrooper.packetevents.util.adventure.AdventureSerializer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.BitSet;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CoreTypesAndAdventureBoundaryTest extends BaseDummyAPITest {

    @Test
    @DisplayName("AlphaColor float constructor clamps out-of-range alpha and does not divide by zero on blendWith")
    public void testAlphaColorClampingAndBlend() {
        AlphaColor over = new AlphaColor(2.5f, 1.5f, -0.5f, 0.5f);
        assertTrue(over.alpha() >= 0 && over.alpha() <= 255,
                "AlphaColor(float...) did not clamp alpha to [0, 255]: got " + over.alpha());

        AlphaColor under = new AlphaColor(-1.0f, 0.5f, 0.5f, 0.5f);
        assertTrue(under.alpha() >= 0 && under.alpha() <= 255,
                "AlphaColor(float...) did not clamp negative alpha to [0, 255]: got " + under.alpha());

        assertDoesNotThrow(() -> under.blendWith(AlphaColor.WHITE));
        assertDoesNotThrow(() -> AlphaColor.TRANSPARENT.blendWith(AlphaColor.TRANSPARENT));
    }

    @Test
    @DisplayName("Color.BLACK equals AlphaColor.BLACK (opaque) and does not equal AlphaColor.TRANSPARENT")
    public void testColorAndAlphaColorEqualityContract() {
        assertNotEquals(Color.BLACK, AlphaColor.TRANSPARENT,
                "Opaque Color.BLACK must not equal AlphaColor.TRANSPARENT");
        assertEquals(Color.BLACK, AlphaColor.BLACK,
                "Opaque Color.BLACK should equal opaque AlphaColor.BLACK");
    }

    @Test
    @DisplayName("Vector3i / Vector3f / Vector3d equality is symmetric and consistent with hashCode")
    public void testVectorEqualitySymmetryAndHashCode() {
        Vector3i vi = new Vector3i(16_777_217, 0, 0);
        Vector3f vf = new Vector3f(16_777_216f, 0f, 0f);
        assertEquals(vi.equals(vf), vf.equals(vi),
                "Vector3i.equals(Vector3f) and Vector3f.equals(Vector3i) must be symmetric");

        Vector3i oneI = new Vector3i(1, 2, 3);
        Vector3d oneD = new Vector3d(1.0, 2.0, 3.0);
        if (oneI.equals(oneD)) {
            assertEquals(oneI.hashCode(), oneD.hashCode(),
                    "Equal Vector3i and Vector3d must have identical hashCode()");
        }

        Vector3d nanVec = new Vector3d(Double.NaN, 0.0, 0.0);
        assertEquals(nanVec, nanVec, "Vector3d with NaN must be reflexive under equals()");
    }

    @Test
    @DisplayName("FilterMask global singletons cannot be mutated through getMask()")
    public void testFilterMaskSingletonImmutability() {
        BitSet original = (BitSet) FilterMask.FULLY_FILTERED.getMask().clone();
        try {
            FilterMask.FULLY_FILTERED.getMask().set(42);
            assertTrue(FilterMask.FULLY_FILTERED.getMask().isEmpty(),
                    "Mutating FilterMask.FULLY_FILTERED.getMask() corrupted the global singleton");
        } finally {
            FilterMask.FULLY_FILTERED.getMask().clear();
            FilterMask.FULLY_FILTERED.getMask().or(original);
        }
    }

    @Test
    @DisplayName("ResourceLocation normalizes default namespace and preserves custom namespaces")
    public void testResourceLocationBoundaries() {
        ResourceLocation implicit = new ResourceLocation("stone");
        assertEquals("minecraft", implicit.getNamespace());
        assertEquals("stone", implicit.getKey());
        assertEquals("minecraft:stone", implicit.toString());

        ResourceLocation explicit = new ResourceLocation("custom_ns", "nested/path_1.2");
        assertEquals("custom_ns", explicit.getNamespace());
        assertEquals("nested/path_1.2", explicit.getKey());
        assertEquals(new ResourceLocation("custom_ns:nested/path_1.2"), explicit);
    }

    @ParameterizedTest
    @EnumSource(value = ClientVersion.class, names = {"V_1_21_11", "V_26_1", "V_26_2", "V_26_3", "V_26_4"})
    @DisplayName("AdventureSerializer round-trips empty, hex-colored, decorated, and nested components via JSON, NBT, and Legacy")
    public void testAdventureSerializerRoundTrips(ClientVersion version) {
        AdventureSerializer serializer = AdventureSerializer.serializer(version);

        Component empty = Component.empty();
        assertEquals(empty, serializer.fromJson(serializer.asJson(empty)));
        assertEquals(empty, serializer.fromNbtTag(serializer.asNbtTag(empty)));

        Component rich = Component.text("Hello ")
                .color(TextColor.color(0x123456))
                .decorate(TextDecoration.BOLD, TextDecoration.ITALIC)
                .append(Component.text("World 🚀", NamedTextColor.GOLD));
        assertEquals(rich, serializer.fromJson(serializer.asJson(rich)));
        assertEquals(rich, serializer.fromNbtTag(serializer.asNbtTag(rich)));

        String legacy = serializer.asLegacy(rich);
        assertFalse(legacy.isEmpty());
        Component fromLegacy = serializer.fromLegacy(legacy);
        assertTrue(serializer.asLegacy(fromLegacy).contains("World 🚀"));
    }
}
