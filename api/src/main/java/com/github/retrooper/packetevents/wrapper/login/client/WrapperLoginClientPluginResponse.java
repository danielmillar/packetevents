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

package com.github.retrooper.packetevents.wrapper.login.client;

import com.github.retrooper.packetevents.event.PacketReceiveEvent;
import com.github.retrooper.packetevents.netty.buffer.ByteBufHelper;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;

public class WrapperLoginClientPluginResponse extends PacketWrapper<WrapperLoginClientPluginResponse> {
    private int messageID;
    private boolean successful;
    private byte[] data;

    public WrapperLoginClientPluginResponse(PacketReceiveEvent event) {
        super(event);
    }

    public WrapperLoginClientPluginResponse(ClientVersion clientVersion, int messageID, boolean successful, byte[] data) {
        super(PacketType.Login.Client.LOGIN_PLUGIN_RESPONSE.getId(), clientVersion);
        this.messageID = messageID;
        this.successful = successful;
        this.data = data;
    }

    @Override
    public void read() {
        this.messageID = readVarInt();
        this.successful = readBoolean();
        if (this.successful) {
            this.data = readBytes(ByteBufHelper.readableBytes(buffer));
        } else {
            this.data = new byte[0];
        }
    }

    @Override
    public void write() {
        writeVarInt(messageID);
        writeBoolean(successful);
        if (successful) {
            writeBytes(data);
        }
    }

    @Override
    public void copy(WrapperLoginClientPluginResponse wrapper) {
        this.messageID = wrapper.messageID;
        this.successful = wrapper.successful;
        this.data = wrapper.data;
    }

    public int getMessageId() {
        return this.messageID;
    }

    public void setMessageId(int messageID) {
        this.messageID = messageID;
    }

    public boolean isSuccessful() {
        return this.successful;
    }

    public void setSuccessful(boolean successful) {
        this.successful = successful;
    }

    public byte[] getData() {
        return this.data;
    }

    public void setData(byte[] data) {
        this.data = data;
    }

    public static Builder builder(int messageId) {
        return new Builder(ClientVersion.getLatest(), messageId);
    }

    public static Builder builder(ClientVersion clientVersion, int messageId) {
        return new Builder(clientVersion, messageId);
    }

    public static final class Builder {
        private ClientVersion clientVersion;
        private final int messageId;
        private boolean successful;
        private boolean successfulExplicit;
        private byte[] data = new byte[0];

        private Builder(ClientVersion clientVersion, int messageId) {
            this.clientVersion = clientVersion;
            this.messageId = messageId;
        }

        public Builder clientVersion(ClientVersion clientVersion) {
            this.clientVersion = clientVersion;
            return this;
        }

        public Builder successful(boolean successful) {
            this.successful = successful;
            this.successfulExplicit = true;
            return this;
        }

        public Builder data(byte[] data) {
            this.data = data;
            if (!this.successfulExplicit) {
                this.successful = data != null;
            }
            return this;
        }

        public WrapperLoginClientPluginResponse build() {
            return new WrapperLoginClientPluginResponse(
                    this.clientVersion, this.messageId, this.successful,
                    this.data != null ? this.data : new byte[0]
            );
        }
    }
}
