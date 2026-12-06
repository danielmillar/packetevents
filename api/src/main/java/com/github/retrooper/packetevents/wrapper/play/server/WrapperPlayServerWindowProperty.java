/*
 * This file is part of packetevents - https://github.com/retrooper/packetevents
 * Copyright (C) 2022 retrooper and contributors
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

package com.github.retrooper.packetevents.wrapper.play.server;

import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;

public class WrapperPlayServerWindowProperty extends PacketWrapper<WrapperPlayServerWindowProperty> {

    private int windowId;
    private int id;
    private int value;

    public WrapperPlayServerWindowProperty(PacketSendEvent event) {
        super(event);
    }

    public WrapperPlayServerWindowProperty(byte windowId, int id, int value) {
        this((int) windowId, id, value);
    }

    public WrapperPlayServerWindowProperty(int windowId, int id, int value) {
        super(PacketType.Play.Server.WINDOW_PROPERTY);
        this.windowId = windowId;
        this.id = id;
        this.value = value;
    }

    @Override
    public void read() {
        this.windowId = this.readContainerId();
        this.id = readShort();
        this.value = readShort();
    }

    @Override
    public void write() {
        this.writeContainerId(this.windowId);
        writeShort(this.id);
        writeShort(this.value);
    }

    @Override
    public void copy(WrapperPlayServerWindowProperty wrapper) {
        this.windowId = wrapper.windowId;
        this.id = wrapper.id;
        this.value = wrapper.value;
    }

    public int getContainerId() {
        return this.windowId;
    }

    public void setContainerId(int windowId) {
        this.windowId = windowId;
    }

    @Deprecated
    public byte getWindowIdB() {
        return (byte) this.getContainerId();
    }

    @Deprecated
    public void setWindowId(byte windowId) {
        this.setContainerId(windowId);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getValue() {
        return value;
    }

    public void setValue(int value) {
        this.value = value;
    }

    public static final class Property {
        public static final int FURNACE_FUEL_LEFT = 0;
        public static final int FURNACE_MAX_FUEL = 1;
        public static final int FURNACE_PROGRESS = 2;
        public static final int FURNACE_MAX_PROGRESS = 3;

        public static final int BREWING_TIME = 0;
        public static final int BREWING_FUEL = 1;

        public static final int ENCHANT_LEVEL_1 = 0;
        public static final int ENCHANT_LEVEL_2 = 1;
        public static final int ENCHANT_LEVEL_3 = 2;
        public static final int ENCHANT_SEED = 3;
        public static final int ENCHANT_ID_1 = 4;
        public static final int ENCHANT_ID_2 = 5;
        public static final int ENCHANT_ID_3 = 6;
        public static final int ENCHANT_HINT_1 = 7;
        public static final int ENCHANT_HINT_2 = 8;
        public static final int ENCHANT_HINT_3 = 9;

        public static final int BEACON_POWER_LEVEL = 0;
        public static final int BEACON_FIRST_EFFECT = 1;
        public static final int BEACON_SECOND_EFFECT = 2;

        public static final int ANVIL_REPAIR_COST = 0;
        public static final int LECTERN_PAGE = 0;
        public static final int STONECUTTER_RECIPE = 0;
        public static final int LOOM_PATTERN = 0;

        private Property() {
        }
    }
}
