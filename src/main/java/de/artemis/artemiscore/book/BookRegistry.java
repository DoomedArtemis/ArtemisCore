package de.artemis.artemiscore.book;

import net.minecraft.resources.ResourceLocation;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** The currently-loaded books, keyed by book id. Repopulated on every resource reload by
 *  {@code book.client.BookReloadListener}. */
public final class BookRegistry {
    private static final Map<ResourceLocation, Book> BOOKS = new LinkedHashMap<>();
    private static final Set<ResourceLocation> REQUESTED = new java.util.LinkedHashSet<>();

    private BookRegistry() {
    }

    /** Called by every {@link GuideBookItem} as it's constructed, so the reload listener knows
     *  which book ids (across every mod using this core) to try loading on each reload. */
    public static void request(ResourceLocation id) {
        REQUESTED.add(id);
    }

    public static Set<ResourceLocation> requestedBookIds() {
        return REQUESTED;
    }

    public static void put(Book book) {
        BOOKS.put(book.id(), book);
    }

    public static Optional<Book> get(ResourceLocation id) {
        return Optional.ofNullable(BOOKS.get(id));
    }

    public static void clear() {
        BOOKS.clear();
    }
}
