package de.artemis.artemiscore;

import de.artemis.artemiscore.book.BookMacros;
import de.artemis.artemiscore.book.client.BookReloadListener;
import de.artemis.artemiscore.book.client.BookUnlocks;
import de.artemis.artemiscore.book.network.AdvancementTitlesPayload;
import de.artemis.artemiscore.book.network.UnlockChangedPayload;
import de.artemis.artemiscore.book.network.UnlockSnapshotPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.PackType;

import java.util.List;
import java.util.Map;

public final class ArtemisCoreClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BookMacros.setPlayerNameSupplier(() -> {
            var player = Minecraft.getInstance().player;
            return player != null ? player.getGameProfile().getName() : "Player";
        });

        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new BookReloadListener());
        ClientPlayNetworking.registerGlobalReceiver(UnlockSnapshotPayload.ID, (client, handler, buffer, sender) -> {
            var payload = UnlockSnapshotPayload.decode(buffer);
            client.execute(() -> BookUnlocks.reset(payload.unlocked()));
        });
        ClientPlayNetworking.registerGlobalReceiver(UnlockChangedPayload.ID, (client, handler, buffer, sender) -> {
            var payload = UnlockChangedPayload.decode(buffer);
            client.execute(() -> BookUnlocks.set(payload.advancement(), payload.unlocked()));
        });
        ClientPlayNetworking.registerGlobalReceiver(AdvancementTitlesPayload.ID, (client, handler, buffer, sender) -> {
            var payload = AdvancementTitlesPayload.decode(buffer);
            client.execute(() -> BookUnlocks.setTitles(payload.titles()));
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            BookUnlocks.reset(List.of());
            BookUnlocks.setTitles(Map.of());
        });
    }
}
