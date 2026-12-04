package de.artemis.artemiscore.book.client;

import de.artemis.artemiscore.book.Book;
import de.artemis.artemiscore.book.BookLoader;
import de.artemis.artemiscore.book.BookRegistry;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Items;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Re-parses every book id any {@code GuideBookItem} has requested on every resource reload
 *  (including F3+T), so book content is hot-reloadable like any other asset. */
public final class BookReloadListener extends SimplePreparableReloadListener<Map<Identifier, Book>> {
    @Override
    protected Map<Identifier, Book> prepare(ResourceManager resourceManager, ProfilerFiller profiler) {
        return loadBooks(resourceManager);
    }

    public static void reloadWorldBooks(ResourceManager resourceManager) {
        replaceBooks(loadBooks(resourceManager));
    }

    private static Map<Identifier, Book> loadBooks(ResourceManager resourceManager) {
        // Minecraft binds item components when a world connects, after the initial client reload.
        if (!Items.PAPER.builtInRegistryHolder().areComponentsBound()) {
            return Map.of();
        }
        Map<Identifier, Book> loaded = new LinkedHashMap<>();
        for (Identifier bookId : BookRegistry.requestedBookIds()) {
            Optional<Book> book = BookLoader.load(resourceManager, bookId);
            book.ifPresent(b -> loaded.put(bookId, b));
        }
        return loaded;
    }

    @Override
    protected void apply(Map<Identifier, Book> loaded, ResourceManager resourceManager, ProfilerFiller profiler) {
        BookItemBounds.clear();
        BookTextures.clearCaches();
        replaceBooks(loaded);
    }

    private static void replaceBooks(Map<Identifier, Book> loaded) {
        BookRegistry.clear();
        loaded.values().forEach(BookRegistry::put);
    }
}
