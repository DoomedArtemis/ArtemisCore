package de.artemis.artemiscore.book;

import net.minecraft.resources.Identifier;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** The currently-loaded books, keyed by book id. Repopulated on every resource reload by
 *  {@code book.client.BookReloadListener}. */
public final class BookRegistry {
    private static final Map<Identifier, Book> BOOKS = new LinkedHashMap<>();
    private static final Set<Identifier> REQUESTED = new java.util.LinkedHashSet<>();

    private BookRegistry() {
    }

    /** Called by every {@link GuideBookItem} as it's constructed, so the reload listener knows
     *  which book ids (across every mod using this core) to try loading on each reload. */
    public static void request(Identifier id) {
        REQUESTED.add(id);
    }

    public static Set<Identifier> requestedBookIds() {
        return REQUESTED;
    }

    public static void put(Book book) {
        BOOKS.put(book.id(), book);
    }

    public static Optional<Book> get(Identifier id) {
        return Optional.ofNullable(BOOKS.get(id));
    }

    public static void clear() {
        BOOKS.clear();
    }
}
