package de.artemis.artemiscore.book.client;

import de.artemis.artemiscore.book.Book;
import de.artemis.artemiscore.book.BookLoader;
import de.artemis.artemiscore.book.BookRegistry;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Re-parses every book id any {@code GuideBookItem} has requested on every resource reload
 *  (including F3+T), so book content is hot-reloadable like any other asset. */
public final class BookReloadListener extends SimplePreparableReloadListener<Map<ResourceLocation, Book>>
        implements IdentifiableResourceReloadListener {
    @Override
    public ResourceLocation getFabricId() {
        return ResourceLocation.fromNamespaceAndPath("artemiscore", "guidebooks");
    }

    @Override
    protected Map<ResourceLocation, Book> prepare(ResourceManager resourceManager, ProfilerFiller profiler) {
        Map<ResourceLocation, Book> loaded = new LinkedHashMap<>();
        for (ResourceLocation bookId : BookRegistry.requestedBookIds()) {
            Optional<Book> book = BookLoader.load(resourceManager, bookId);
            book.ifPresent(b -> loaded.put(bookId, b));
        }
        return loaded;
    }

    @Override
    protected void apply(Map<ResourceLocation, Book> loaded, ResourceManager resourceManager, ProfilerFiller profiler) {
        BookItemBounds.clear();
        BookTextures.clearCaches();
        BookRegistry.clear();
        loaded.values().forEach(BookRegistry::put);
    }
}
