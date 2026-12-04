package de.artemis.artemiscore;

import de.artemis.artemiscore.book.BookMacros;
import de.artemis.artemiscore.book.client.BookReloadListener;
import de.artemis.artemiscore.book.client.FloraBookRecipes;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;

/** Dist.CLIENT-only, so this class (and everything it touches) is never loaded on a dedicated server. */
@EventBusSubscriber(modid = "artemiscore", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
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
