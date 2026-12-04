package de.artemis.artemiscore;

import de.artemis.artemiscore.book.network.BookNetworking;
import net.minecraftforge.fml.common.Mod;

@Mod("artemiscore")
public final class ArtemisCore {
    public ArtemisCore() {
        BookNetworking.register();
    }
}
