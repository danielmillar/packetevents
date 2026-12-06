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
import com.github.retrooper.packetevents.protocol.chat.RemoteChatSession;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.player.GameMode;
import com.github.retrooper.packetevents.protocol.player.TextureProperty;
import com.github.retrooper.packetevents.protocol.player.UserProfile;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

public class WrapperPlayServerPlayerInfoUpdate extends PacketWrapper<WrapperPlayServerPlayerInfoUpdate> {
    //Specify entries using EnumSet.of()
    private EnumSet<Action> actions;
    private List<PlayerInfo> entries;

    public enum Action {
        ADD_PLAYER,
        INITIALIZE_CHAT,
        UPDATE_GAME_MODE,
        UPDATE_LISTED,
        UPDATE_LATENCY,
        UPDATE_DISPLAY_NAME,
        /**
         * Updates the order in which the player is listed in the tablist.<br>
         * Added with 1.21.2
         */
        UPDATE_LIST_ORDER,
        /**
         * Updates whether the outer skin layer (hat) of the player will be shown in tablist.<br>
         * Added with 1.21.4
         */
        UPDATE_HAT;

        public static final WrapperPlayServerPlayerInfoUpdate.Action[] VALUES = values();
    }

    public static class PlayerInfo {
        private UserProfile profile;
        private boolean listed = true;
        private int latency;
        private GameMode gameMode;
        @Nullable
        private Component displayName;
        @Nullable
        private RemoteChatSession chatSession;
        /**
         * Added with 1.21.2
         */
        private int listOrder;
        /**
         * Added with 1.21.4
         */
        private boolean showHat;

        public PlayerInfo(PlayerInfo other) {
            this.profile = other.profile;
            this.listed = other.listed;
            this.latency = other.latency;
            this.gameMode = other.gameMode;
            this.displayName = other.displayName;
            this.chatSession = other.chatSession;
            this.listOrder = other.listOrder;
            this.showHat = other.showHat;
        }

        public PlayerInfo(UUID profileId) {
            this(new UserProfile(profileId, ""));
        }

        public PlayerInfo(UserProfile profile) {
            this.profile = profile;
        }

        public PlayerInfo(
                UserProfile profile, boolean listed,
                int latency, GameMode gameMode,
                @Nullable Component displayName,
                @Nullable RemoteChatSession chatSession
        ) {
            this(profile, listed, latency, gameMode, displayName, chatSession, 0);
        }

        public PlayerInfo(
                UserProfile profile, boolean listed,
                int latency, GameMode gameMode,
                @Nullable Component displayName,
                @Nullable RemoteChatSession chatSession,
                int listOrder
        ) {
            this(profile, listed, latency, gameMode, displayName, chatSession, listOrder, false);
        }

        public PlayerInfo(
                UserProfile profile, boolean listed,
                int latency, GameMode gameMode,
                @Nullable Component displayName,
                @Nullable RemoteChatSession chatSession,
                int listOrder, boolean showHat
        ) {
            this.profile = profile;
            this.listed = listed;
            this.latency = latency;
            this.gameMode = gameMode;
            this.displayName = displayName;
            this.chatSession = chatSession;
            this.listOrder = listOrder;
            this.showHat = showHat;
        }

        public UUID getProfileId() {
            return profile.getUUID();
        }

        public UserProfile getGameProfile() {
            return profile;
        }

        public boolean isListed() {
            return listed;
        }

        public int getLatency() {
            return latency;
        }

        public GameMode getGameMode() {
            return gameMode;
        }

        public @Nullable Component getDisplayName() {
            return displayName;
        }

        public @Nullable RemoteChatSession getChatSession() {
            return chatSession;
        }

        /**
         * Added with 1.21.2
         */
        public int getListOrder() {
            return this.listOrder;
        }

        /**
         * Added with 1.21.4
         */
        public boolean isShowHat() {
            return this.showHat;
        }

        public void setGameProfile(UserProfile gameProfile) {
            this.profile = gameProfile;
        }

        public void setListed(boolean listed) {
            this.listed = listed;
        }

        public void setLatency(int latency) {
            this.latency = latency;
        }

        public void setGameMode(GameMode gameMode) {
            this.gameMode = gameMode;
        }

        public void setDisplayName(@Nullable Component displayName) {
            this.displayName = displayName;
        }

        public void setChatSession(@Nullable RemoteChatSession chatSession) {
            this.chatSession = chatSession;
        }

        /**
         * Added with 1.21.2
         */
        public void setListOrder(int listOrder) {
            this.listOrder = listOrder;
        }

        /**
         * Added with 1.21.4
         */
        public void setShowHat(boolean showHat) {
            this.showHat = showHat;
        }
    }

    public WrapperPlayServerPlayerInfoUpdate(PacketSendEvent event) {
        super(event);
    }

    public WrapperPlayServerPlayerInfoUpdate(EnumSet<Action> actions, List<PlayerInfo> entries) {
        super(PacketType.Play.Server.PLAYER_INFO_UPDATE);
        this.actions = actions;
        this.entries = entries;
    }

    public WrapperPlayServerPlayerInfoUpdate(EnumSet<Action> actions, PlayerInfo... entries) {
        super(PacketType.Play.Server.PLAYER_INFO_UPDATE);
        this.actions = actions;
        this.entries = new ArrayList<>();
        Collections.addAll(this.entries, entries);
    }

    public WrapperPlayServerPlayerInfoUpdate(Action action, List<PlayerInfo> entries) {
        this(EnumSet.of(action), entries);
    }

    public WrapperPlayServerPlayerInfoUpdate(Action action, PlayerInfo... entries) {
        this(EnumSet.of(action), entries);
    }

    @Override
    public void read() {
        this.actions = readEnumSet(Action.class);
        this.entries = readList(wrapper -> {
            UUID uuid = wrapper.readUUID();
            UserProfile gameProfile = new UserProfile(uuid, null);
            GameMode gameMode = GameMode.defaultGameMode();
            boolean listed = false;
            int latency = 0;
            @Nullable RemoteChatSession chatSession = null;
            @Nullable Component displayName = null;
            int listOrder = 0;
            boolean showHat = false;
            for (Action action : actions) {
                switch (action) {
                    case ADD_PLAYER:
                        gameProfile.setUUID(uuid);
                        gameProfile.setName(wrapper.readString(16));
                        int propertyCount = wrapper.readVarInt();
                        for (int j = 0; j < propertyCount; j++) {
                            String propertyName = wrapper.readString();
                            String propertyValue = wrapper.readString();
                            String propertySignature = wrapper.readOptional(PacketWrapper::readString);
                            TextureProperty textureProperty = new TextureProperty(propertyName, propertyValue, propertySignature);
                            gameProfile.getTextureProperties().add(textureProperty);
                        }
                        break;
                    case INITIALIZE_CHAT:
                        chatSession = wrapper.readOptional(PacketWrapper::readRemoteChatSession);
                        break;
                    case UPDATE_GAME_MODE:
                        gameMode = GameMode.getById(wrapper.readVarInt());
                        break;

                    case UPDATE_LISTED:
                        listed = wrapper.readBoolean();
                        break;
                    case UPDATE_LATENCY:
                        latency = wrapper.readVarInt();
                        break;
                    case UPDATE_DISPLAY_NAME:
                        displayName = wrapper.readOptional(PacketWrapper::readComponent);
                        break;
                    case UPDATE_LIST_ORDER:
                        listOrder = wrapper.readVarInt();
                        break;
                    case UPDATE_HAT:
                        showHat = wrapper.readBoolean();
                        break;
                }
            }
            return new PlayerInfo(gameProfile, listed, latency, gameMode, displayName, chatSession, listOrder, showHat);
        });
    }

    @Override
    public void write() {
        writeEnumSet(this.actions, Action.class);
        writeList(this.entries, (wrapper, playerInfo) -> {
            wrapper.writeUUID(playerInfo.getProfileId());
            for (Action action : actions) {
                switch (action) {
                    case ADD_PLAYER:
                        wrapper.writeString(playerInfo.getGameProfile().getName(), 16);
                        writeList(playerInfo.getGameProfile().getTextureProperties(), (w, textureProperty) -> {
                            w.writeString(textureProperty.getName());
                            w.writeString(textureProperty.getValue());
                            w.writeOptional(textureProperty.getSignature(), PacketWrapper::writeString);
                        });
                        break;
                    case INITIALIZE_CHAT:
                        wrapper.writeOptional(playerInfo.getChatSession(), PacketWrapper::writeRemoteChatSession);
                        break;
                    case UPDATE_GAME_MODE:
                        wrapper.writeVarInt(playerInfo.getGameMode().getId());
                        break;
                    case UPDATE_LISTED:
                        wrapper.writeBoolean(playerInfo.isListed());
                        break;
                    case UPDATE_LATENCY:
                        wrapper.writeVarInt(playerInfo.getLatency());
                        break;
                    case UPDATE_DISPLAY_NAME:
                        wrapper.writeOptional(playerInfo.getDisplayName(), PacketWrapper::writeComponent);
                        break;
                    case UPDATE_LIST_ORDER:
                        wrapper.writeVarInt(playerInfo.getListOrder());
                        break;
                    case UPDATE_HAT:
                        wrapper.writeBoolean(playerInfo.isShowHat());
                        break;
                }
            }
        });
    }

    @Override
    public void copy(WrapperPlayServerPlayerInfoUpdate wrapper) {
        this.actions = wrapper.actions;
        this.entries = wrapper.entries;
    }

    public EnumSet<Action> getActions() {
        return actions;
    }

    public void setActions(EnumSet<Action> actions) {
        this.actions = actions;
    }

    public List<PlayerInfo> getEntries() {
        return entries;
    }

    public void setEntries(List<PlayerInfo> entries) {
        this.entries = entries;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static SingleEntryBuilder addPlayer(UserProfile profile) {
        return new SingleEntryBuilder(profile, true);
    }

    public static SingleEntryBuilder updatePlayer(UUID profileId) {
        return new SingleEntryBuilder(new UserProfile(profileId, ""), false);
    }

    public static final class Builder {
        private final EnumSet<Action> actions = EnumSet.noneOf(Action.class);
        private final List<PlayerInfo> entries = new ArrayList<>();

        private Builder() {
        }

        public Builder addPlayer(UserProfile profile, Consumer<EntryBuilder> customizer) {
            EntryBuilder entry = new EntryBuilder(profile, this.actions);
            this.actions.add(Action.ADD_PLAYER);
            customizer.accept(entry);
            this.entries.add(entry.build());
            return this;
        }

        public Builder updatePlayer(UUID profileId, Consumer<EntryBuilder> customizer) {
            EntryBuilder entry = new EntryBuilder(new UserProfile(profileId, ""), this.actions);
            customizer.accept(entry);
            this.entries.add(entry.build());
            return this;
        }

        public Builder action(Action action) {
            this.actions.add(action);
            return this;
        }

        public WrapperPlayServerPlayerInfoUpdate build() {
            return new WrapperPlayServerPlayerInfoUpdate(EnumSet.copyOf(this.actions), new ArrayList<>(this.entries));
        }
    }

    public static final class EntryBuilder {
        private final UserProfile profile;
        private final EnumSet<Action> actions;
        private boolean listed = true;
        private int latency;
        private GameMode gameMode = GameMode.SURVIVAL;
        private @Nullable Component displayName;
        private @Nullable RemoteChatSession chatSession;
        private int listOrder;
        private boolean showHat = true;

        private EntryBuilder(UserProfile profile, EnumSet<Action> actions) {
            this.profile = profile;
            this.actions = actions;
        }

        public EntryBuilder listed(boolean listed) {
            this.listed = listed;
            this.actions.add(Action.UPDATE_LISTED);
            return this;
        }

        public EntryBuilder latency(int latency) {
            this.latency = latency;
            this.actions.add(Action.UPDATE_LATENCY);
            return this;
        }

        public EntryBuilder gameMode(GameMode gameMode) {
            this.gameMode = gameMode;
            this.actions.add(Action.UPDATE_GAME_MODE);
            return this;
        }

        public EntryBuilder displayName(@Nullable Component displayName) {
            this.displayName = displayName;
            this.actions.add(Action.UPDATE_DISPLAY_NAME);
            return this;
        }

        public EntryBuilder chatSession(@Nullable RemoteChatSession chatSession) {
            this.chatSession = chatSession;
            this.actions.add(Action.INITIALIZE_CHAT);
            return this;
        }

        public EntryBuilder listOrder(int listOrder) {
            this.listOrder = listOrder;
            this.actions.add(Action.UPDATE_LIST_ORDER);
            return this;
        }

        public EntryBuilder showHat(boolean showHat) {
            this.showHat = showHat;
            this.actions.add(Action.UPDATE_HAT);
            return this;
        }

        private PlayerInfo build() {
            return new PlayerInfo(profile, listed, latency, gameMode, displayName, chatSession, listOrder, showHat);
        }
    }

    public static final class SingleEntryBuilder {
        private final EnumSet<Action> actions = EnumSet.noneOf(Action.class);
        private final EntryBuilder entry;

        private SingleEntryBuilder(UserProfile profile, boolean addPlayer) {
            if (addPlayer) {
                this.actions.add(Action.ADD_PLAYER);
            }
            this.entry = new EntryBuilder(profile, this.actions);
        }

        public SingleEntryBuilder listed(boolean listed) {
            this.entry.listed(listed);
            return this;
        }

        public SingleEntryBuilder latency(int latency) {
            this.entry.latency(latency);
            return this;
        }

        public SingleEntryBuilder gameMode(GameMode gameMode) {
            this.entry.gameMode(gameMode);
            return this;
        }

        public SingleEntryBuilder displayName(@Nullable Component displayName) {
            this.entry.displayName(displayName);
            return this;
        }

        public SingleEntryBuilder chatSession(@Nullable RemoteChatSession chatSession) {
            this.entry.chatSession(chatSession);
            return this;
        }

        public SingleEntryBuilder listOrder(int listOrder) {
            this.entry.listOrder(listOrder);
            return this;
        }

        public SingleEntryBuilder showHat(boolean showHat) {
            this.entry.showHat(showHat);
            return this;
        }

        public WrapperPlayServerPlayerInfoUpdate build() {
            return new WrapperPlayServerPlayerInfoUpdate(
                    EnumSet.copyOf(this.actions),
                    Collections.singletonList(this.entry.build())
            );
        }
    }
}
