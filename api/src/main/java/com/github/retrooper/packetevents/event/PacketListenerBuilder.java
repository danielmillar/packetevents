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
package com.github.retrooper.packetevents.event;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.protocol.packettype.PacketTypeCommon;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NullMarked;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

@NullMarked
public final class PacketListenerBuilder {

    private final @Nullable EventManager eventManager;
    private PacketListenerPriority priority = PacketListenerPriority.NORMAL;
    private final Map<PacketTypeCommon, List<Consumer<PacketReceiveEvent>>> receiveHandlers = new HashMap<>();
    private final Map<PacketTypeCommon, List<Consumer<PacketSendEvent>>> sendHandlers = new HashMap<>();
    private final List<Consumer<UserConnectEvent>> connectHandlers = new ArrayList<>();
    private final List<Consumer<UserLoginEvent>> loginHandlers = new ArrayList<>();
    private final List<Consumer<UserDisconnectEvent>> disconnectHandlers = new ArrayList<>();

    private PacketListenerBuilder(@Nullable EventManager eventManager) {
        this.eventManager = eventManager;
    }

    public static PacketListenerBuilder builder() {
        return new PacketListenerBuilder(null);
    }

    public static PacketListenerBuilder builder(EventManager eventManager) {
        return new PacketListenerBuilder(Objects.requireNonNull(eventManager, "eventManager"));
    }

    public PacketListenerBuilder priority(PacketListenerPriority priority) {
        this.priority = Objects.requireNonNull(priority, "priority");
        return this;
    }

    public PacketListenerBuilder onReceive(PacketTypeCommon packetType, Consumer<PacketReceiveEvent> handler) {
        Objects.requireNonNull(packetType, "packetType");
        Objects.requireNonNull(handler, "handler");
        this.receiveHandlers.computeIfAbsent(packetType, ignored -> new ArrayList<>()).add(handler);
        return this;
    }

    public <T extends PacketWrapper<?>> PacketListenerBuilder onReceive(
            PacketTypeCommon packetType,
            Function<PacketReceiveEvent, T> decoder,
            BiConsumer<PacketReceiveEvent, T> handler
    ) {
        Objects.requireNonNull(decoder, "decoder");
        Objects.requireNonNull(handler, "handler");
        return this.onReceive(packetType, event -> handler.accept(event, decoder.apply(event)));
    }

    public PacketListenerBuilder onSend(PacketTypeCommon packetType, Consumer<PacketSendEvent> handler) {
        Objects.requireNonNull(packetType, "packetType");
        Objects.requireNonNull(handler, "handler");
        this.sendHandlers.computeIfAbsent(packetType, ignored -> new ArrayList<>()).add(handler);
        return this;
    }

    public <T extends PacketWrapper<?>> PacketListenerBuilder onSend(
            PacketTypeCommon packetType,
            Function<PacketSendEvent, T> decoder,
            BiConsumer<PacketSendEvent, T> handler
    ) {
        Objects.requireNonNull(decoder, "decoder");
        Objects.requireNonNull(handler, "handler");
        return this.onSend(packetType, event -> handler.accept(event, decoder.apply(event)));
    }

    public PacketListenerBuilder onUserConnect(Consumer<UserConnectEvent> handler) {
        this.connectHandlers.add(Objects.requireNonNull(handler, "handler"));
        return this;
    }

    public PacketListenerBuilder onUserLogin(Consumer<UserLoginEvent> handler) {
        this.loginHandlers.add(Objects.requireNonNull(handler, "handler"));
        return this;
    }

    public PacketListenerBuilder onUserDisconnect(Consumer<UserDisconnectEvent> handler) {
        this.disconnectHandlers.add(Objects.requireNonNull(handler, "handler"));
        return this;
    }

    public PacketListenerAbstract build() {
        Map<PacketTypeCommon, List<Consumer<PacketReceiveEvent>>> receiveSnapshot = snapshotMap(this.receiveHandlers);
        Map<PacketTypeCommon, List<Consumer<PacketSendEvent>>> sendSnapshot = snapshotMap(this.sendHandlers);
        List<Consumer<UserConnectEvent>> connectSnapshot = List.copyOf(this.connectHandlers);
        List<Consumer<UserLoginEvent>> loginSnapshot = List.copyOf(this.loginHandlers);
        List<Consumer<UserDisconnectEvent>> disconnectSnapshot = List.copyOf(this.disconnectHandlers);

        return new PacketListenerAbstract(this.priority) {
            @Override
            public void onPacketReceive(PacketReceiveEvent event) {
                List<Consumer<PacketReceiveEvent>> handlers = receiveSnapshot.get(event.getPacketType());
                if (handlers != null) {
                    for (Consumer<PacketReceiveEvent> handler : handlers) {
                        handler.accept(event);
                    }
                }
            }

            @Override
            public void onPacketSend(PacketSendEvent event) {
                List<Consumer<PacketSendEvent>> handlers = sendSnapshot.get(event.getPacketType());
                if (handlers != null) {
                    for (Consumer<PacketSendEvent> handler : handlers) {
                        handler.accept(event);
                    }
                }
            }

            @Override
            public void onUserConnect(UserConnectEvent event) {
                for (Consumer<UserConnectEvent> handler : connectSnapshot) {
                    handler.accept(event);
                }
            }

            @Override
            public void onUserLogin(UserLoginEvent event) {
                for (Consumer<UserLoginEvent> handler : loginSnapshot) {
                    handler.accept(event);
                }
            }

            @Override
            public void onUserDisconnect(UserDisconnectEvent event) {
                for (Consumer<UserDisconnectEvent> handler : disconnectSnapshot) {
                    handler.accept(event);
                }
            }
        };
    }

    public PacketListenerCommon register() {
        EventManager target = this.eventManager != null
                ? this.eventManager
                : PacketEvents.getAPI().getEventManager();
        return target.registerListener(this.build());
    }

    public PacketListenerCommon register(EventManager eventManager) {
        return Objects.requireNonNull(eventManager, "eventManager").registerListener(this.build());
    }

    private static <E> Map<PacketTypeCommon, List<Consumer<E>>> snapshotMap(Map<PacketTypeCommon, List<Consumer<E>>> source) {
        if (source.isEmpty()) {
            return Map.of();
        }
        Map<PacketTypeCommon, List<Consumer<E>>> copy = new HashMap<>(source.size());
        for (Map.Entry<PacketTypeCommon, List<Consumer<E>>> entry : source.entrySet()) {
            copy.put(entry.getKey(), List.copyOf(entry.getValue()));
        }
        return copy;
    }
}
