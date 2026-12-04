package de.artemis.artemiscore;

import de.artemis.artemiscore.book.BookMacros;
import de.artemis.artemiscore.book.BookRegistry;
import de.artemis.artemiscore.book.client.BookItemRenderer;
import de.artemis.artemiscore.book.client.BookRecipeDisplays;
import de.artemis.artemiscore.book.client.BookReloadListener;
import de.artemis.artemiscore.book.client.FloraBookRecipes;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeMap;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;

/** Dist.CLIENT-only, so this class (and everything it touches) is never loaded on a dedicated server. */
@EventBusSubscriber(modid = "artemiscore", value = Dist.CLIENT)
public final class ArtemisCoreClient {
    static {
        BookMacros.setPlayerNameSupplier(() -> {
            var player = Minecraft.getInstance().player;
            return player != null ? player.getGameProfile().name() : "Player";
        });
    }

    private ArtemisCoreClient() {
    }

    @SubscribeEvent
    public static void onRecipesReceived(RecipesReceivedEvent event) {
        BookRecipeDisplays.setRecipes(event.getRecipeMap());
    }

    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        BookReloadListener.reloadWorldBooks(Minecraft.getInstance().getResourceManager());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        BookRecipeDisplays.setRecipes(RecipeMap.EMPTY);
        BookRegistry.clear();
    }

    @SubscribeEvent
    public static void onRegisterRenderers(RegisterPictureInPictureRenderersEvent event) {
        BookItemRenderer.register(event);
    }

    @SubscribeEvent
    public static void onRegisterClientReloadListeners(AddClientReloadListenersEvent event) {
        if (ModList.get().isLoaded("floraexpansion")) {
            FloraBookRecipes.register();
        }
        event.addListener(Identifier.fromNamespaceAndPath("artemiscore", "books"), new BookReloadListener());
    }
}
