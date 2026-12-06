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

import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.data.builder.AreaEffectCloudMetadata;
import com.github.retrooper.packetevents.protocol.entity.data.builder.ArmorStandMetadata;
import com.github.retrooper.packetevents.protocol.entity.data.builder.BlockDisplayMetadata;
import com.github.retrooper.packetevents.protocol.entity.data.builder.DisplayMetadataBuilder;
import com.github.retrooper.packetevents.protocol.entity.data.builder.EntityMetadata;
import com.github.retrooper.packetevents.protocol.entity.data.builder.EntityMetadataBuilder;
import com.github.retrooper.packetevents.protocol.entity.data.builder.FallingBlockMetadata;
import com.github.retrooper.packetevents.protocol.entity.data.builder.InteractionMetadata;
import com.github.retrooper.packetevents.protocol.entity.data.builder.ItemDisplayMetadata;
import com.github.retrooper.packetevents.protocol.entity.data.builder.ItemEntityMetadata;
import com.github.retrooper.packetevents.protocol.entity.data.builder.LivingEntityMetadata;
import com.github.retrooper.packetevents.protocol.entity.data.builder.MobMetadata;
import com.github.retrooper.packetevents.protocol.entity.data.builder.PlayerMetadata;
import com.github.retrooper.packetevents.protocol.entity.data.builder.ShulkerMetadata;
import com.github.retrooper.packetevents.protocol.entity.data.builder.TextDisplayMetadata;
import com.github.retrooper.packetevents.protocol.entity.pose.EntityPose;
import com.github.retrooper.packetevents.protocol.item.ItemStack;
import com.github.retrooper.packetevents.protocol.item.type.ItemTypes;
import com.github.retrooper.packetevents.protocol.particle.type.ParticleTypes;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import com.github.retrooper.packetevents.protocol.player.HumanoidArm;
import com.github.retrooper.packetevents.protocol.player.SkinSection;
import com.github.retrooper.packetevents.protocol.world.BlockFace;
import com.github.retrooper.packetevents.protocol.world.states.WrappedBlockState;
import com.github.retrooper.packetevents.protocol.world.states.type.StateTypes;
import com.github.retrooper.packetevents.test.base.BaseDummyAPITest;
import com.github.retrooper.packetevents.util.Vector3f;
import com.github.retrooper.packetevents.util.Vector3i;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityMetadata;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class EntityMetadataBuildersTest extends BaseDummyAPITest {

    @Test
    @DisplayName("TextDisplayMetadata builds verified indices, bitmasks, brightness, and delta diffs")
    public void testTextDisplayMetadataAndDiff() {
        EntityMetadata initial = TextDisplayMetadata.builder()
                .invisible(false)
                .glowing(true)
                .billboard(DisplayMetadataBuilder.Billboard.CENTER)
                .scale(1.5f)
                .brightness(15, 15)
                .text(Component.text("Wave 1"))
                .lineWidth(200)
                .backgroundColor(0x40000000)
                .shadow(true)
                .seeThrough(true)
                .alignment(TextDisplayMetadata.Alignment.LEFT)
                .build();

        assertEquals((byte) 0x40, initial.asMap().get(0).getValue());
        assertEquals((byte) 3, initial.asMap().get(15).getValue());
        assertEquals((15 << 4) | (15 << 20), initial.asMap().get(16).getValue());
        assertEquals((byte) (0x01 | 0x02 | 0x08), initial.asMap().get(27).getValue());

        EntityMetadata updated = TextDisplayMetadata.from(initial)
                .text(Component.text("Wave 2"))
                .alignment(TextDisplayMetadata.Alignment.RIGHT)
                .build();

        EntityMetadata delta = updated.diff(initial);
        assertEquals(2, delta.size());
        assertTrue(delta.asMap().containsKey(23));
        assertTrue(delta.asMap().containsKey(27));
        assertEquals((byte) (0x01 | 0x02 | 0x10), delta.asMap().get(27).getValue());
    }

    @Test
    @DisplayName("BlockDisplayMetadata resolves block state global ID at write() time across 1.21.11 and 26.3")
    public void testBlockDisplayCrossVersionWrite() {
        WrappedBlockState bulb = WrappedBlockState.getDefaultState(StateTypes.COPPER_BULB);
        WrapperPlayServerEntityMetadata packet = BlockDisplayMetadata.builder()
                .blockState(bulb)
                .scale(2.0f)
                .toPacket(55);

        List<EntityData<?>> v12111 = roundTrip(packet, ServerVersion.V_1_21_11);
        assertEquals(23, v12111.get(0).getIndex());
        assertEquals(bulb.getGlobalId(ClientVersion.V_1_21_11), v12111.get(0).getValue());

        List<EntityData<?>> v263 = roundTrip(packet, ServerVersion.V_26_3);
        assertEquals(23, v263.get(0).getIndex());
        assertEquals(bulb.getGlobalId(ClientVersion.V_26_3), v263.get(0).getValue());
    }

    @Test
    @DisplayName("Remaining EntityMetadata builders emit verified indices and flags")
    public void testOtherEntityMetadataBuilders() {
        EntityMetadata base = EntityMetadataBuilder.builder()
                .onFire(true)
                .invisible(true)
                .customName(Component.text("Tag"))
                .customNameVisible(true)
                .noGravity(true)
                .pose(EntityPose.CROUCHING)
                .build();
        assertEquals((byte) (0x01 | 0x20), base.asMap().get(0).getValue());
        assertEquals(EntityPose.CROUCHING, base.asMap().get(6).getValue());

        EntityMetadata stand = ArmorStandMetadata.builder()
                .invisible(true)
                .small(true)
                .marker(true)
                .headPose(new Vector3f(10f, 20f, 30f))
                .build();
        assertEquals((byte) (0x01 | 0x10), stand.asMap().get(15).getValue());
        assertEquals(new Vector3f(10f, 20f, 30f), stand.asMap().get(16).getValue());

        EntityMetadata player = PlayerMetadata.builder()
                .mainHand(HumanoidArm.LEFT)
                .allSkinSections()
                .skinSection(SkinSection.CAPE, false)
                .absorption(4.0f)
                .build();
        assertEquals(HumanoidArm.LEFT, player.asMap().get(15).getValue());
        assertEquals((byte) (SkinSection.ALL.getMask() & ~SkinSection.CAPE.getMask()), player.asMap().get(16).getValue());
        assertEquals(4.0f, player.asMap().get(17).getValue());

        EntityMetadata itemDisplay = ItemDisplayMetadata.builder()
                .item(ItemStack.builder().type(ItemTypes.DIAMOND).build())
                .displayTransform(ItemDisplayMetadata.DisplayTransform.GUI)
                .build();
        assertEquals((byte) 6, itemDisplay.asMap().get(24).getValue());

        EntityMetadata interaction = InteractionMetadata.builder().width(2f).height(3f).responsive(true).build();
        assertEquals(2f, interaction.asMap().get(8).getValue());
        assertEquals(3f, interaction.asMap().get(9).getValue());
        assertEquals(true, interaction.asMap().get(10).getValue());

        EntityMetadata shulker = ShulkerMetadata.builder().noAi(true).attachFace(BlockFace.UP).peek((byte) 50).build();
        assertEquals((byte) 0x01, shulker.asMap().get(15).getValue());
        assertEquals(BlockFace.UP, shulker.asMap().get(16).getValue());
        assertEquals((byte) 50, shulker.asMap().get(17).getValue());

        assertEquals(18f, LivingEntityMetadata.builder().health(18f).build().asMap().get(9).getValue());
        assertEquals((byte) 0x04, MobMetadata.builder().aggressive(true).build().asMap().get(15).getValue());
        assertTrue(ItemEntityMetadata.builder().item(ItemStack.EMPTY).build().asMap().containsKey(8));
        assertEquals(2.5f, AreaEffectCloudMetadata.builder().radius(2.5f).particle(ParticleTypes.FLAME).build().asMap().get(8).getValue());
        assertEquals(new Vector3i(1, 64, 2), FallingBlockMetadata.builder().startPosition(1, 64, 2).build().asMap().get(8).getValue());
    }

    private static List<EntityData<?>> roundTrip(WrapperPlayServerEntityMetadata packet, ServerVersion version) {
        ByteBuf buf = Unpooled.buffer();
        try {
            packet.setBuffer(buf);
            packet.setServerVersion(version);
            packet.write();

            WrapperPlayServerEntityMetadata reader = new WrapperPlayServerEntityMetadata(0, List.of());
            reader.setBuffer(buf);
            reader.setServerVersion(version);
            reader.read();
            return reader.getEntityMetadata();
        } finally {
            buf.release();
        }
    }
}
