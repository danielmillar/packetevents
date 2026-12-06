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

import com.github.retrooper.packetevents.protocol.packettype.PacketTypeCommon;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NullMarked;

import java.util.function.BiConsumer;
import java.util.function.Function;

@NullMarked
@ApiStatus.NonExtendable
public class EventManager {

    protected final EventContainer serverListeners = new Container();
    protected final EventContainer clientListeners = new Container();

    /**
     * @see EventContainer#callEvent(PacketEvent)
     */
    @ApiStatus.Internal
    public final void callEvent(PacketEvent event) {
        this.callEvent(event, null);
    }

    /**
     * @see EventContainer#callEvent(PacketEvent, Runnable)
     */
    @ApiStatus.Internal
    public final void callEvent(PacketEvent event, @Nullable Runnable postCallListenerAction) {
        // call in both containers by default
        this.serverListeners.callEvent(event, postCallListenerAction);
        this.clientListeners.callEvent(event, postCallListenerAction);
    }

    /**
     * @see EventContainer#callEvent(PacketEvent, Runnable)
     */
    @ApiStatus.Internal
    public final void callEvent(PacketEvent event, @Nullable Runnable postCallListenerAction, boolean clientListeners) {
        EventContainer container = clientListeners ? this.clientListeners : this.serverListeners;
        container.callEvent(event, postCallListenerAction);
    }

    public PacketListenerBuilder listener() {
        return PacketListenerBuilder.builder(this);
    }

    public <T extends PacketWrapper<?>> PacketListenerCommon onReceive(
            PacketTypeCommon packetType,
            Function<PacketReceiveEvent, T> decoder,
            BiConsumer<PacketReceiveEvent, T> handler
    ) {
        return this.onReceive(packetType, PacketListenerPriority.NORMAL, decoder, handler);
    }

    public <T extends PacketWrapper<?>> PacketListenerCommon onReceive(
            PacketTypeCommon packetType,
            PacketListenerPriority priority,
            Function<PacketReceiveEvent, T> decoder,
            BiConsumer<PacketReceiveEvent, T> handler
    ) {
        return this.listener()
                .priority(priority)
                .onReceive(packetType, decoder, handler)
                .register();
    }

    public <T extends PacketWrapper<?>> PacketListenerCommon onSend(
            PacketTypeCommon packetType,
            Function<PacketSendEvent, T> decoder,
            BiConsumer<PacketSendEvent, T> handler
    ) {
        return this.onSend(packetType, PacketListenerPriority.NORMAL, decoder, handler);
    }

    public <T extends PacketWrapper<?>> PacketListenerCommon onSend(
            PacketTypeCommon packetType,
            PacketListenerPriority priority,
            Function<PacketSendEvent, T> decoder,
            BiConsumer<PacketSendEvent, T> handler
    ) {
        return this.listener()
                .priority(priority)
                .onSend(packetType, decoder, handler)
                .register();
    }

    /**
     * @see EventContainer#registerListener(PacketListener, PacketListenerPriority)
     */
    public PacketListenerCommon registerListener(PacketListener listener, PacketListenerPriority priority) {
        return this.registerListener(listener.asAbstract(priority));
    }

    /**
     * @see EventContainer#registerListener(PacketListenerCommon)
     */
    public PacketListenerCommon registerListener(PacketListenerCommon listener) {
        EventContainer container = listener.isPreVia() || listener.useClientVersion() ? this.clientListeners : this.serverListeners;
        return container.registerListener(listener);
    }

    /**
     * @see EventContainer#registerListeners(PacketListenerCommon...)
     */
    public PacketListenerCommon[] registerListeners(PacketListenerCommon... listeners) {
        boolean clientMut = false;
        boolean serverMut = false;
        for (PacketListenerCommon listener : listeners) {
            if (listener.isPreVia() || listener.useClientVersion()) {
                this.clientListeners.registerListenerNoRecalculation(listener);
                clientMut = true;
            } else {
                this.serverListeners.registerListenerNoRecalculation(listener);
                serverMut = true;
            }
        }
        if (clientMut) {
            this.clientListeners.recalculateListeners();
        }
        if (serverMut) {
            this.serverListeners.recalculateListeners();
        }
        return listeners;
    }

    /**
     * @see EventContainer#unregisterListener(PacketListenerCommon)
     */
    public void unregisterListener(PacketListenerCommon listener) {
        EventContainer container = listener.isPreVia() || listener.useClientVersion() ? this.clientListeners : this.serverListeners;
        container.unregisterListener(listener);
    }

    /**
     * @see EventContainer#unregisterListeners(PacketListenerCommon...)
     */
    public void unregisterListeners(PacketListenerCommon... listeners) {
        boolean clientMut = false;
        boolean serverMut = false;
        for (PacketListenerCommon listener : listeners) {
            if (listener.isPreVia() || listener.useClientVersion()) {
                this.clientListeners.unregisterListenerNoRecalculation(listener);
                clientMut = true;
            } else {
                this.serverListeners.unregisterListenerNoRecalculation(listener);
                serverMut = true;
            }
        }
        if (clientMut) {
            this.clientListeners.recalculateListeners();
        }
        if (serverMut) {
            this.serverListeners.recalculateListeners();
        }
    }

    @ApiStatus.Internal
    public boolean hasClientVersionedListeners() {
        return !this.clientListeners.isEmpty();
    }

    @ApiStatus.Internal
    public void unregisterAllListeners() {
        this.serverListeners.unregisterAllListeners();
        this.clientListeners.unregisterAllListeners();
    }

    @ApiStatus.OverrideOnly
    protected void handleNewListener(EventContainer container, PacketListenerCommon listener) {
    }

    private final class Container extends EventContainer {

        @Override
        protected void handleNewListener(PacketListenerCommon listener) {
            EventManager.this.handleNewListener(this, listener);
        }
    }
}
