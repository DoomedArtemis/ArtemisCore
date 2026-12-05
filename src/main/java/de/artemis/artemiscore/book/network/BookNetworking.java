package de.artemis.artemiscore.book.network;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.advancements.Advancement;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Synchronizes server-side advancement completion and titles for guidebooks. */
public final class BookNetworking {
    private BookNetworking() {}

    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sendSnapshot(handler.player));
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> {
            if (!joined) {
                sendSnapshot(player);
            }
        });
    }

    private static void sendSnapshot(ServerPlayer player) {
        boolean sendUnlocks = ServerPlayNetworking.canSend(player, UnlockSnapshotPayload.ID);
        boolean sendTitles = ServerPlayNetworking.canSend(player, AdvancementTitlesPayload.ID);
        if (!sendUnlocks && !sendTitles) {
            return;
        }

        List<ResourceLocation> unlocked = new ArrayList<>();
        Map<ResourceLocation, Component> titles = new HashMap<>();
        for (Advancement advancement : player.server.getAdvancements().getAllAdvancements()) {
            if (sendUnlocks && player.getAdvancements().getOrStartProgress(advancement).isDone()) {
                unlocked.add(advancement.getId());
            }
            if (sendTitles) {
                var display = advancement.getDisplay();
                if (display != null) {
                    titles.put(advancement.getId(), display.getTitle());
                }
            }
        }
        if (sendUnlocks) {
            var buffer = PacketByteBufs.create();
            new UnlockSnapshotPayload(unlocked).encode(buffer);
            ServerPlayNetworking.send(player, UnlockSnapshotPayload.ID, buffer);
        }
        if (sendTitles) {
            var buffer = PacketByteBufs.create();
            new AdvancementTitlesPayload(titles).encode(buffer);
            ServerPlayNetworking.send(player, AdvancementTitlesPayload.ID, buffer);
        }
    }

    public static void syncAdvancement(ServerPlayer player, Advancement advancement) {
        if (player.connection != null && ServerPlayNetworking.canSend(player, UnlockChangedPayload.ID)) {
            boolean done = player.getAdvancements().getOrStartProgress(advancement).isDone();
            var buffer = PacketByteBufs.create();
            new UnlockChangedPayload(advancement.getId(), done).encode(buffer);
            ServerPlayNetworking.send(player, UnlockChangedPayload.ID, buffer);
        }
    }
}
