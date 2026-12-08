package io.github.retrooper.packetevents.it;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.PacketListenerCommon;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.entity.data.builder.BlockDisplayMetadata;
import com.github.retrooper.packetevents.protocol.entity.data.builder.DisplayMetadataBuilder;
import com.github.retrooper.packetevents.protocol.entity.data.builder.TextDisplayMetadata;
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.particle.Particle;
import com.github.retrooper.packetevents.protocol.particle.data.ParticleBlockStateData;
import com.github.retrooper.packetevents.protocol.particle.type.ParticleTypes;
import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.protocol.sound.SoundCategory;
import com.github.retrooper.packetevents.protocol.sound.Sounds;
import com.github.retrooper.packetevents.protocol.world.BlockChangeBatch;
import com.github.retrooper.packetevents.protocol.world.states.WrappedBlockState;
import com.github.retrooper.packetevents.protocol.world.states.type.StateTypes;
import com.github.retrooper.packetevents.util.Vector3i;
import com.github.retrooper.packetevents.util.adventure.AdventureSerializer;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.configuration.server.WrapperConfigServerDeclareCommands;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientKeepAlive;
import com.github.retrooper.packetevents.wrapper.play.client.WrapperPlayClientUseItem;
import com.github.retrooper.packetevents.wrapper.play.server.TitlePacketBuilder;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerBlockAction;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerBlockChange;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerBossBar;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerChunkData;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDeclareCommands;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDisplayScoreboard;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEffect;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerParticle;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerScoreboardObjective;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSoundEffect;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSpawnEntity;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

public final class PeIntegrationTestPlugin extends JavaPlugin implements Listener {

    private PacketListenerCommon packetListener;

    @Override
    public void onEnable() {
        ServerVersion serverVersion = PacketEvents.getAPI().getServerManager().getVersion();
        String gsonOut = AdventureSerializer.serializer().asJson(Component.text("pe-it-ok"));
        String legacyOut = AdventureSerializer.serializer().asLegacy(Component.text("pe-it-ok"));
        if (!gsonOut.contains("pe-it-ok") || !legacyOut.contains("pe-it-ok")) {
            throw new IllegalStateException("Adventure serializer health check failed");
        }

        AtomicBoolean loggedChunk = new AtomicBoolean(false);
        this.packetListener = PacketEvents.getAPI().getEventManager().listener()
                .onReceive(PacketType.Play.Client.KEEP_ALIVE, WrapperPlayClientKeepAlive::new, (event, packet) -> {
                    if (packet.getId() == 424242L) {
                        event.setCancelled(true);
                    }
                    getLogger().info("[PE-IT] RX_KEEP_ALIVE player=" + event.getUser().getName() + " id=" + packet.getId());
                })
                .onReceive(PacketType.Play.Client.USE_ITEM, WrapperPlayClientUseItem::new, (event, packet) -> {
                    event.setCancelled(true);
                    getLogger().info("[PE-IT] RX_USE_ITEM_CANCELLED player=" + event.getUser().getName() + " hand=" + packet.getHand());
                })
                .onSend(PacketType.Play.Server.DECLARE_COMMANDS, WrapperPlayServerDeclareCommands::new, (event, packet) -> {
                    getLogger().info("[PE-IT] TX_DECLARE_COMMANDS nodes=" + packet.getNodes().size());
                })
                .onSend(PacketType.Configuration.Server.DECLARE_COMMANDS, WrapperConfigServerDeclareCommands::new, (event, packet) -> {
                    getLogger().info("[PE-IT] TX_CONFIG_DECLARE_COMMANDS nodes=" + packet.getNodes().size());
                })
                .onSend(PacketType.Play.Server.CHUNK_DATA, WrapperPlayServerChunkData::new, (event, packet) -> {
                    if (loggedChunk.compareAndSet(false, true)) {
                        getLogger().info("[PE-IT] TX_CHUNK_DATA x=" + packet.getColumn().getX()
                                + " z=" + packet.getColumn().getZ()
                                + " sections=" + packet.getColumn().getChunks().length);
                    }
                })
                .register();

        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("[PE-IT] BOOT_OK serverVersion=" + serverVersion.name()
                + " protocol=" + serverVersion.getProtocolVersion()
                + " initialized=" + PacketEvents.getAPI().isInitialized());
    }

    @Override
    public void onDisable() {
        if (this.packetListener != null) {
            PacketEvents.getAPI().getEventManager().unregisterListener(this.packetListener);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(this, () -> sendPacketBattery(player), 5L);
    }

    private void sendPacketBattery(Player player) {
        if (!player.isOnline()) {
            return;
        }
        User user = PacketEvents.getAPI().getPlayerManager().getUser(player);
        if (user == null) {
            getLogger().severe("[PE-IT] BATTERY_ERROR null user for " + player.getName());
            return;
        }
        getLogger().info("[PE-IT] JOIN player=" + player.getName()
                + " clientVersion=" + user.getClientVersion().name());

        WrappedBlockState bulb = WrappedBlockState.getDefaultState(StateTypes.COPPER_BULB);
        UUID bossId = UUID.randomUUID();

        List<PacketWrapper<?>> packets = new ArrayList<>();
        packets.add(WrapperPlayServerBlockChange.of(new Vector3i(0, 80, 0), bulb));
        packets.addAll(BlockChangeBatch.builder()
                .set(1, 80, 1, bulb)
                .set(2, 80, 1, StateTypes.STONE)
                .buildPackets());
        packets.add(WrapperPlayServerSpawnEntity.builder(90001, EntityTypes.TEXT_DISPLAY)
                .position(0.5, 82.0, 0.5)
                .build());
        packets.add(TextDisplayMetadata.builder()
                .glowing(true)
                .billboard(DisplayMetadataBuilder.Billboard.CENTER)
                .scale(1.5f)
                .text(Component.text("PE Integration Test"))
                .toPacket(90001));
        packets.add(WrapperPlayServerSpawnEntity.builder(90002, EntityTypes.BLOCK_DISPLAY)
                .position(1.5, 82.0, 0.5)
                .build());
        packets.add(BlockDisplayMetadata.builder()
                .blockState(bulb)
                .toPacket(90002));
        packets.add(WrapperPlayServerBossBar.add(bossId)
                .title(Component.text("PE Boss"))
                .health(0.5f)
                .color(BossBar.Color.BLUE)
                .overlay(BossBar.Overlay.PROGRESS)
                .build());
        packets.add(WrapperPlayServerBossBar.remove(bossId));
        packets.add(WrapperPlayServerTeams.create("pe_it_team")
                .displayName(Component.text("PE Team"))
                .color(NamedTextColor.GREEN)
                .entities(player.getName())
                .build());
        packets.add(WrapperPlayServerScoreboardObjective.create("pe_it_obj")
                .displayName(Component.text("PE Score"))
                .renderType(WrapperPlayServerScoreboardObjective.RenderType.INTEGER)
                .build());
        packets.add(WrapperPlayServerDisplayScoreboard.sidebar("pe_it_obj"));
        packets.addAll(TitlePacketBuilder.builder()
                .times(5, 20, 5)
                .title(Component.text("PE Live"))
                .subtitle(Component.text("Cross-version"))
                .buildPackets());
        packets.add(WrapperPlayServerParticle.builder(new Particle<>(ParticleTypes.BLOCK, new ParticleBlockStateData(bulb)))
                .position(0.5, 81.0, 0.5)
                .count(4)
                .build());
        packets.add(WrapperPlayServerSoundEffect.builder(Sounds.ENTITY_EXPERIENCE_ORB_PICKUP)
                .position(0, 80, 0)
                .build());
        packets.add(WrapperPlayServerEffect.blockBreak(new Vector3i(0, 80, 0), bulb));
        packets.add(WrapperPlayServerBlockAction.chestOpenCount(new Vector3i(0, 80, 1), StateTypes.COPPER_CHEST, 1));

        for (PacketWrapper<?> packet : packets) {
            user.sendPacket(packet);
        }

        user.sendPacketBundle(List.of(
                WrapperPlayServerBlockChange.of(new Vector3i(3, 80, 3), bulb),
                WrapperPlayServerBlockChange.of(new Vector3i(4, 80, 3), StateTypes.STONE)
        ));

        getLogger().info("[PE-IT] BATTERY_SENT player=" + player.getName() + " count=" + (packets.size() + 2));
    }
}
