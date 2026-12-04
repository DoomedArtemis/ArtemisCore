package de.artemis.artemiscore.book.network;

import de.artemis.artemiscore.book.client.BookUnlocks;
import net.minecraft.advancements.Advancement;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.event.entity.player.AdvancementEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Registers the payloads that keep {@link BookUnlocks} in sync and pushes them on login (a full
 * unlock snapshot, plus every advancement's title regardless of whether it's earned - see
 * {@link AdvancementTitlesPayload} for why that can't just be read off the client), then a
 * single-advancement unlock update whenever a player's progress on one changes. Advancement
 * completion is only ever knowable from the server (vanilla's client-side {@code ClientAdvancements}
 * keeps its progress map private), so this is a small, honest network round trip rather than any
 * client-side reflection into that state.
 */
@EventBusSubscriber(modid = "artemiscore")
public final class BookNetworking {
    private static final String PROTOCOL = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("artemiscore", "book"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private BookNetworking() {
    }

    public static void register() {
        CHANNEL.messageBuilder(UnlockSnapshotPayload.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(UnlockSnapshotPayload::encode)
                .decoder(UnlockSnapshotPayload::decode)
                .consumerMainThread((payload, context) -> BookUnlocks.reset(payload.unlocked()))
                .add();
        CHANNEL.messageBuilder(UnlockChangedPayload.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(UnlockChangedPayload::encode)
                .decoder(UnlockChangedPayload::decode)
                .consumerMainThread((payload, context) -> BookUnlocks.set(payload.advancement(), payload.unlocked()))
                .add();
        CHANNEL.messageBuilder(AdvancementTitlesPayload.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(AdvancementTitlesPayload::encode)
                .decoder(AdvancementTitlesPayload::decode)
                .consumerMainThread((payload, context) -> BookUnlocks.setTitles(payload.titles()))
                .add();
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            List<ResourceLocation> unlocked = new ArrayList<>();
            Map<ResourceLocation, Component> titles = new HashMap<>();
            for (Advancement advancement : player.server.getAdvancements().getAllAdvancements()) {
                if (player.getAdvancements().getOrStartProgress(advancement).isDone()) {
                    unlocked.add(advancement.getId());
                }
                if (advancement.getDisplay() != null) {
                    titles.put(advancement.getId(), advancement.getDisplay().getTitle());
                }
            }
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new UnlockSnapshotPayload(unlocked));
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new AdvancementTitlesPayload(titles));
        }
    }

    @SubscribeEvent
    public static void onAdvancementEarned(AdvancementEvent.AdvancementEarnEvent event) {
        syncAdvancement(event.getEntity(), event.getAdvancement());
    }

    @SubscribeEvent
    public static void onAdvancementProgress(AdvancementEvent.AdvancementProgressEvent event) {
        syncAdvancement(event.getEntity(), event.getAdvancement());
    }

    private static void syncAdvancement(Player player, Advancement advancement) {
        if (player instanceof ServerPlayer serverPlayer) {
            boolean done = serverPlayer.getAdvancements().getOrStartProgress(advancement).isDone();
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> serverPlayer), new UnlockChangedPayload(advancement.getId(), done));
        }
    }
}
