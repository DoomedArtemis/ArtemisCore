package de.artemis.artemiscore;

import de.artemis.artemiscore.book.BookMacros;
import de.artemis.artemiscore.book.BookRegistry;
import de.artemis.artemiscore.book.client.BookItemRenderer;
import de.artemis.artemiscore.book.client.BookRecipeDisplays;
import de.artemis.artemiscore.book.client.BookReloadListener;
import de.artemis.artemiscore.book.client.BookUnlocks;
import de.artemis.artemiscore.book.network.AdvancementTitlesPayload;
import de.artemis.artemiscore.book.network.UnlockChangedPayload;
import de.artemis.artemiscore.book.network.UnlockSnapshotPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.recipe.v1.sync.ClientRecipeSynchronizedEvent;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.crafting.RecipeMap;

import java.util.List;
import java.util.Map;

public final class ArtemisCoreClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BookMacros.setPlayerNameSupplier(() -> {
            var player = Minecraft.getInstance().player;
            return player != null ? player.getGameProfile().name() : "Player";
        });

        BookItemRenderer.register();
        ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(
                Identifier.fromNamespaceAndPath("artemiscore", "guidebooks"), new BookReloadListener());
        ClientRecipeSynchronizedEvent.EVENT.register((client, recipes) ->
                BookRecipeDisplays.setRecipes(RecipeMap.create(recipes.recipes())));
        ClientPlayNetworking.registerGlobalReceiver(UnlockSnapshotPayload.TYPE,
                (payload, context) -> BookUnlocks.reset(payload.unlocked()));
        ClientPlayNetworking.registerGlobalReceiver(UnlockChangedPayload.TYPE,
                (payload, context) -> BookUnlocks.set(payload.advancement(), payload.unlocked()));
        ClientPlayNetworking.registerGlobalReceiver(AdvancementTitlesPayload.TYPE,
                (payload, context) -> BookUnlocks.setTitles(payload.titles()));
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) ->
                BookReloadListener.reloadWorldBooks(client.getResourceManager()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            BookRegistry.clear();
            BookRecipeDisplays.setRecipes(RecipeMap.EMPTY);
            BookUnlocks.reset(List.of());
            BookUnlocks.setTitles(Map.of());
        });
    }
}
