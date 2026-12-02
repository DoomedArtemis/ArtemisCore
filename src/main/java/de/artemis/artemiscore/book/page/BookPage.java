package de.artemis.artemiscore.book.page;

import net.minecraft.network.chat.Component;

import java.util.Optional;

/** A single page inside a {@link de.artemis.artemiscore.book.BookEntry}. Purely data - all
 *  rendering lives client-side in {@code book.client.GuideBookScreen}, so porting this feature to
 *  a new Minecraft version only ever means touching that one rendering class. */
public sealed interface BookPage
        permits TextPage, ImagePage, RecipePage, SpotlightPage, LinkPage, RelationsPage, EmptyPage, TradePage {
    default Optional<Component> title() {
        return Optional.empty();
    }
}
