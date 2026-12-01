package de.artemis.artemiscore;

import de.artemis.artemiscore.book.client.BookReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

/** Dist.CLIENT-only, so this class (and everything it touches) is never loaded on a dedicated server. */
@EventBusSubscriber(modid = "artemiscore", value = Dist.CLIENT)
public final class ArtemisCoreClient {
    private ArtemisCoreClient() {
    }

    @SubscribeEvent
    public static void onRegisterClientReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new BookReloadListener());
    }
}
