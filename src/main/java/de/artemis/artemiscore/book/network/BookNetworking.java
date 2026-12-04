package de.artemis.artemiscore.book.network;

import de.artemis.artemiscore.book.client.BookUnlocks;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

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
    private BookNetworking() {
    }

    @SubscribeEvent
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(UnlockSnapshotPayload.TYPE, UnlockSnapshotPayload.STREAM_CODEC,
                (payload, context) -> BookUnlocks.reset(payload.unlocked()));
        registrar.playToClient(UnlockChangedPayload.TYPE, UnlockChangedPayload.STREAM_CODEC,
                (payload, context) -> BookUnlocks.set(payload.advancement(), payload.unlocked()));
        registrar.playToClient(AdvancementTitlesPayload.TYPE, AdvancementTitlesPayload.STREAM_CODEC,
                (payload, context) -> BookUnlocks.setTitles(payload.titles()));
    }

    @SubscribeEvent
    public static void syncRecipes(OnDatapackSyncEvent event) {
        event.sendRecipes(BuiltInRegistries.RECIPE_TYPE);
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            List<Identifier> unlocked = new ArrayList<>();
            Map<Identifier, Component> titles = new HashMap<>();
            for (AdvancementHolder advancement : player.level().getServer().getAdvancements().getAllAdvancements()) {
                if (player.getAdvancements().getOrStartProgress(advancement).isDone()) {
                    unlocked.add(advancement.id());
                }
                advancement.value().display().ifPresent(display -> titles.put(advancement.id(), display.getTitle()));
            }
            PacketDistributor.sendToPlayer(player, new UnlockSnapshotPayload(unlocked));
            PacketDistributor.sendToPlayer(player, new AdvancementTitlesPayload(titles));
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

    private static void syncAdvancement(Player player, AdvancementHolder advancement) {
        if (player instanceof ServerPlayer serverPlayer) {
            boolean done = serverPlayer.getAdvancements().getOrStartProgress(advancement).isDone();
            PacketDistributor.sendToPlayer(serverPlayer, new UnlockChangedPayload(advancement.id(), done));
        }
    }
}
