package de.artemis.artemiscore.book.network;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Synchronizes server-side advancement completion and titles for guidebooks. */
public final class BookNetworking {
    private BookNetworking() {}

    public static void register() {
        var registry = PayloadTypeRegistry.clientboundPlay();
        registry.register(UnlockSnapshotPayload.TYPE, UnlockSnapshotPayload.STREAM_CODEC);
        registry.register(UnlockChangedPayload.TYPE, UnlockChangedPayload.STREAM_CODEC);
        registry.register(AdvancementTitlesPayload.TYPE, AdvancementTitlesPayload.STREAM_CODEC);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sendSnapshot(handler.player));
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> {
            if (!joined) {
                sendSnapshot(player);
            }
        });
    }

    private static void sendSnapshot(ServerPlayer player) {
        boolean sendUnlocks = ServerPlayNetworking.canSend(player, UnlockSnapshotPayload.TYPE);
        boolean sendTitles = ServerPlayNetworking.canSend(player, AdvancementTitlesPayload.TYPE);
        if (!sendUnlocks && !sendTitles) {
            return;
        }

        List<Identifier> unlocked = new ArrayList<>();
        Map<Identifier, Component> titles = new HashMap<>();
        for (AdvancementHolder advancement : player.level().getServer().getAdvancements().getAllAdvancements()) {
            if (sendUnlocks && player.getAdvancements().getOrStartProgress(advancement).isDone()) {
                unlocked.add(advancement.id());
            }
            if (sendTitles) {
                advancement.value().display().ifPresent(display -> titles.put(advancement.id(), display.getTitle()));
            }
        }
        if (sendUnlocks) {
            ServerPlayNetworking.send(player, new UnlockSnapshotPayload(unlocked));
        }
        if (sendTitles) {
            ServerPlayNetworking.send(player, new AdvancementTitlesPayload(titles));
        }
    }

    public static void syncAdvancement(ServerPlayer player, AdvancementHolder advancement) {
        if (player.connection != null && ServerPlayNetworking.canSend(player, UnlockChangedPayload.TYPE)) {
            boolean done = player.getAdvancements().getOrStartProgress(advancement).isDone();
            ServerPlayNetworking.send(player, new UnlockChangedPayload(advancement.id(), done));
        }
    }
}
