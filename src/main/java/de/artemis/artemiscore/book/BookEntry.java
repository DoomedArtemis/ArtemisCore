package de.artemis.artemiscore.book;

import de.artemis.artemiscore.book.page.BookPage;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Optional;

/**
 * @param sortNum     lower sorts first; entries tied on this sort by name.
 * @param advancement if present, the entry is locked (shown but not openable) until the viewing
 *                    player has completed this advancement; synced to the client by
 *                    {@code book.network.BookNetworking}.
 * @param secret      if locked and true, the entry's name/icon are hidden entirely (shown as
 *                    "???") rather than just greyed out.
 */
public record BookEntry(ResourceLocation id, ResourceLocation category, Component name, BookIcon icon,
                         List<BookPage> pages, float textScale,
                         int sortNum, Optional<ResourceLocation> advancement, boolean secret) {
}
