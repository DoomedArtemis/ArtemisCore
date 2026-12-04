package de.artemis.artemiscore;

import de.artemis.artemiscore.book.network.BookNetworking;
import net.fabricmc.api.ModInitializer;

public final class ArtemisCore implements ModInitializer {
    @Override
    public void onInitialize() {
        BookNetworking.register();
    }
}
