package de.artemis.artemiscore;

import de.artemis.artemiscore.book.BookMacros;
import de.artemis.artemiscore.book.client.BookReloadListener;
import de.artemis.artemiscore.book.client.FloraBookRecipes;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

/** Dist.CLIENT-only, so this class (and everything it touches) is never loaded on a dedicated server. */
@EventBusSubscriber(modid = "artemiscore", value = Dist.CLIENT)
public final class ArtemisCoreClient {
    static {
        BookMacros.setPlayerNameSupplier(() -> {
            var player = Minecraft.getInstance().player;
            return player != null ? player.getGameProfile().getName() : "Player";
        });
    }

    private ArtemisCoreClient() {
    }

    @SubscribeEvent
    public static void onRegisterClientReloadListeners(RegisterClientReloadListenersEvent event) {
        if (ModList.get().isLoaded("floraexpansion")) {
            FloraBookRecipes.register();
        }
        event.registerReloadListener(new BookReloadListener());
    }
}
