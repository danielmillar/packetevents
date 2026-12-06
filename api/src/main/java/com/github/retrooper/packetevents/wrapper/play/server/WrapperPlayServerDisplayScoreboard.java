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
import com.github.retrooper.packetevents.util.ColorUtil;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import net.kyori.adventure.text.format.NamedTextColor;

public class WrapperPlayServerDisplayScoreboard extends PacketWrapper<WrapperPlayServerDisplayScoreboard> {
    private int position;
    private String scoreName;

    public WrapperPlayServerDisplayScoreboard(PacketSendEvent event) {
        super(event);
    }

    public WrapperPlayServerDisplayScoreboard(int position, String scoreName) {
        super(PacketType.Play.Server.DISPLAY_SCOREBOARD);
        this.position = position;
        this.scoreName = scoreName;
    }

    @Override
    public void read() {
        position = readVarInt();
        scoreName = readString();
    }

    @Override
    public void write() {
        writeVarInt(position);
        writeString(scoreName);
    }

    @Override
    public void copy(WrapperPlayServerDisplayScoreboard wrapper) {
        position = wrapper.position;
        scoreName = wrapper.scoreName;
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
    }

    public String getScoreName() {
        return scoreName;
    }

    public void setScoreName(String scoreName) {
        this.scoreName = scoreName;
    }

    public static final class DisplaySlot {
        public static final int LIST = 0;
        public static final int SIDEBAR = 1;
        public static final int BELOW_NAME = 2;

        private DisplaySlot() {
        }

        public static int sidebarTeam(NamedTextColor color) {
            int colorId = ColorUtil.getId(color);
            if (colorId < 0 || colorId > 15) {
                throw new IllegalArgumentException("Unsupported team sidebar color: " + color);
            }
            return 3 + colorId;
        }
    }

    public static WrapperPlayServerDisplayScoreboard list(String objectiveName) {
        return new WrapperPlayServerDisplayScoreboard(DisplaySlot.LIST, objectiveName);
    }

    public static WrapperPlayServerDisplayScoreboard sidebar(String objectiveName) {
        return new WrapperPlayServerDisplayScoreboard(DisplaySlot.SIDEBAR, objectiveName);
    }

    public static WrapperPlayServerDisplayScoreboard belowName(String objectiveName) {
        return new WrapperPlayServerDisplayScoreboard(DisplaySlot.BELOW_NAME, objectiveName);
    }

    public static WrapperPlayServerDisplayScoreboard sidebarTeam(NamedTextColor color, String objectiveName) {
        return new WrapperPlayServerDisplayScoreboard(DisplaySlot.sidebarTeam(color), objectiveName);
    }

    public static WrapperPlayServerDisplayScoreboard clear(int slot) {
        return new WrapperPlayServerDisplayScoreboard(slot, "");
    }
}
