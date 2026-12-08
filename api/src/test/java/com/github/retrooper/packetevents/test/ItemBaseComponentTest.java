/*
 * This file is part of packetevents - https://github.com/retrooper/packetevents
 * Copyright (C) 2024 retrooper and contributors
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

import com.github.retrooper.packetevents.protocol.component.ComponentTypes;
import com.github.retrooper.packetevents.protocol.component.StaticComponentMap;
import com.github.retrooper.packetevents.protocol.item.dispense.DispenseBehaviors;
import com.github.retrooper.packetevents.protocol.item.type.ItemTypes;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.test.base.BaseDummyAPITest;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

public class ItemBaseComponentTest extends BaseDummyAPITest {

    @Test
    @DisplayName("Test loading of item component data")
    public void testItemLoading() {
        assertDoesNotThrow(ItemTypes::getRegistry);
    }

    @Test
    @DisplayName("Test loaded item component data")
    public void testItemComponents() {
        StaticComponentMap stoneComponents = ItemTypes.STONE.getComponents(ClientVersion.V_1_21_11);
        assertEquals(64, stoneComponents.get(ComponentTypes.MAX_STACK_SIZE));

        StaticComponentMap oakBoatComponents = ItemTypes.OAK_BOAT.getComponents(ClientVersion.V_1_21_11);
        assertEquals(1, oakBoatComponents.get(ComponentTypes.MAX_STACK_SIZE));

        StaticComponentMap airComponents = ItemTypes.AIR.getComponents(ClientVersion.V_1_21_11);
        assertEquals(Component.translatable("block.minecraft.air"),
                airComponents.get(ComponentTypes.ITEM_NAME));

        StaticComponentMap stoneComponentsLatest = ItemTypes.STONE.getComponents(ClientVersion.V_26_3);
        assertEquals(64, stoneComponentsLatest.get(ComponentTypes.MAX_STACK_SIZE));

        StaticComponentMap stoneComponents264 = ItemTypes.STONE.getComponents(ClientVersion.V_26_4);
        assertEquals(64, stoneComponents264.get(ComponentTypes.MAX_STACK_SIZE));
        assertEquals(DispenseBehaviors.DEFAULT, stoneComponents264.get(ComponentTypes.DISPENSE_BEHAVIOR));
    }

    @Test
    @DisplayName("Item base component mappings deduplicate majority defaults into packetevents:default")
    public void testItemBaseComponentsDeduplicatedIntoDefault() throws IOException {
        Path dir = Path.of("../mappings/item_base_components");
        assertTrue(Files.isDirectory(dir), "Expected mappings/item_base_components directory at " + dir.toAbsolutePath());

        List<Path> mappingFiles;
        try (Stream<Path> paths = Files.list(dir)) {
            mappingFiles = paths
                    .filter(p -> p.getFileName().toString().endsWith(".json"))
                    .sorted()
                    .toList();
        }
        assertTrue(!mappingFiles.isEmpty(), "Expected at least one item_base_components mapping JSON file");

        for (Path file : mappingFiles) {
            JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            JsonObject defaults = root.has("packetevents:default")
                    ? root.getAsJsonObject("packetevents:default")
                    : new JsonObject();

            int itemCount = 0;
            Map<String, Integer> valueCounts = new HashMap<>();

            for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
                if ("packetevents:default".equals(entry.getKey())) {
                    continue;
                }
                itemCount++;
                JsonObject comps = entry.getValue().getAsJsonObject();
                for (Map.Entry<String, JsonElement> comp : comps.entrySet()) {
                    String key = comp.getKey();
                    JsonElement value = comp.getValue();
                    if (defaults.has(key) && defaults.get(key).equals(value)) {
                        fail(file.getFileName() + ": item '" + entry.getKey() + "' repeats component '" + key
                                + "' already set in packetevents:default; remove the duplicate per-item entry.");
                    }
                    String pairKey = key + "=" + value;
                    valueCounts.merge(pairKey, 1, Integer::sum);
                }
            }

            int threshold = itemCount / 2;
            for (Map.Entry<String, Integer> countEntry : valueCounts.entrySet()) {
                if (countEntry.getValue() > threshold) {
                    fail(file.getFileName() + ": component entry '" + countEntry.getKey() + "' is repeated on "
                            + countEntry.getValue() + "/" + itemCount + " items; hoist it into \"packetevents:default\" "
                            + "and remove the per-item duplicates.");
                }
            }
        }
    }
}
