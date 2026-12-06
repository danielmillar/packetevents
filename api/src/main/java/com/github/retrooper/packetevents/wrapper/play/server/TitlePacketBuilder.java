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
package com.github.retrooper.packetevents.wrapper.play.server;

import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NullMarked;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@NullMarked
public final class TitlePacketBuilder {

    private @Nullable Component title;
    private @Nullable Component subtitle;
    private @Nullable Integer fadeInTicks;
    private @Nullable Integer stayTicks;
    private @Nullable Integer fadeOutTicks;

    private TitlePacketBuilder() {
    }

    public static TitlePacketBuilder builder() {
        return new TitlePacketBuilder();
    }

    public static WrapperPlayServerClearTitles clear(boolean reset) {
        return new WrapperPlayServerClearTitles(reset);
    }

    public TitlePacketBuilder title(@Nullable Component title) {
        this.title = title;
        return this;
    }

    public TitlePacketBuilder subtitle(@Nullable Component subtitle) {
        this.subtitle = subtitle;
        return this;
    }

    public TitlePacketBuilder times(int fadeInTicks, int stayTicks, int fadeOutTicks) {
        this.fadeInTicks = fadeInTicks;
        this.stayTicks = stayTicks;
        this.fadeOutTicks = fadeOutTicks;
        return this;
    }

    public List<PacketWrapper<?>> buildPackets() {
        List<PacketWrapper<?>> packets = new ArrayList<>(3);
        if (this.fadeInTicks != null && this.stayTicks != null && this.fadeOutTicks != null) {
            packets.add(new WrapperPlayServerSetTitleTimes(this.fadeInTicks, this.stayTicks, this.fadeOutTicks));
        }
        if (this.subtitle != null) {
            packets.add(new WrapperPlayServerSetTitleSubtitle(this.subtitle));
        }
        if (this.title != null) {
            packets.add(new WrapperPlayServerSetTitleText(this.title));
        }
        return Collections.unmodifiableList(packets);
    }

    public void send(User user) {
        Objects.requireNonNull(user, "user").sendPacketBundle(this.buildPackets());
    }

    public void sendSilently(User user) {
        Objects.requireNonNull(user, "user").sendPacketBundleSilently(this.buildPackets());
    }
}
