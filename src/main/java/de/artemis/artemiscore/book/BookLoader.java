package de.artemis.artemiscore.book;

import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import de.artemis.artemiscore.book.page.BookPage;
import de.artemis.artemiscore.book.page.PageType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import org.slf4j.Logger;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Reads one book's JSON tree out of resources, from
 * {@code assets/<namespace>/artemiscore/books/<book path>/...}. Client-asset driven (not
 * {@code data/}) since the book is purely client-rendered, which also means it works unmodified
 * against a vanilla dedicated server, same as lang files and models do.
 */
public final class BookLoader {
    private static final Logger LOGGER = LogUtils.getLogger();

    private BookLoader() {
    }

    public static Optional<Book> load(ResourceManager manager, ResourceLocation bookId) {
        String base = "artemiscore/books/" + bookId.getPath();
        ResourceLocation bookJsonLocation = ResourceLocation.fromNamespaceAndPath(bookId.getNamespace(), base + "/book.json");
        Optional<Resource> bookResource = manager.getResource(bookJsonLocation);
        if (bookResource.isEmpty()) {
            return Optional.empty();
        }

        try {
            JsonObject bookJson = readJson(bookResource.get());
            Component name = BookText.resolve(bookJson.get("name"));
            Component landingText = BookText.resolve(bookJson.get("landing_text"));
            ResourceLocation texture = bookJson.has("book_texture")
                    ? ResourceLocation.parse(bookJson.get("book_texture").getAsString())
                    : Book.VANILLA_TEXTURE;

            Map<ResourceLocation, BookCategory> categories = loadCategories(manager, bookId, base);
            Map<ResourceLocation, BookEntry> entries = loadEntries(manager, bookId, base);

            return Optional.of(new Book(bookId, name, landingText, texture, categories, entries));
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to load guide book {}", bookId, e);
            return Optional.empty();
        }
    }

    private static Map<ResourceLocation, BookCategory> loadCategories(ResourceManager manager, ResourceLocation bookId, String base) throws IOException {
        Map<ResourceLocation, BookCategory> categories = new LinkedHashMap<>();
        Map<ResourceLocation, Resource> found = manager.listResources(base + "/categories",
                loc -> loc.getNamespace().equals(bookId.getNamespace()) && loc.getPath().endsWith(".json"));

        for (Map.Entry<ResourceLocation, Resource> entry : found.entrySet()) {
            ResourceLocation categoryId = idFromPath(bookId.getNamespace(), entry.getKey(), base + "/categories/");
            JsonObject json = readJson(entry.getValue());
            Component name = BookText.resolve(json.get("name"));
            Component description = BookText.resolve(json.get("description"));
            BookIcon icon = BookIcon.parse(GsonHelper.getAsString(json, "icon"));
            categories.put(categoryId, new BookCategory(categoryId, name, description, icon));
        }
        return categories;
    }

    private static Map<ResourceLocation, BookEntry> loadEntries(ResourceManager manager, ResourceLocation bookId, String base) throws IOException {
        Map<ResourceLocation, BookEntry> entries = new LinkedHashMap<>();
        Map<ResourceLocation, Resource> found = manager.listResources(base + "/entries",
                loc -> loc.getNamespace().equals(bookId.getNamespace()) && loc.getPath().endsWith(".json"));

        for (Map.Entry<ResourceLocation, Resource> entry : found.entrySet()) {
            ResourceLocation entryId = idFromPath(bookId.getNamespace(), entry.getKey(), base + "/entries/");
            JsonObject json = readJson(entry.getValue());
            Component name = BookText.resolve(json.get("name"));
            ResourceLocation category = ResourceLocation.parse(GsonHelper.getAsString(json, "category"));
            BookIcon icon = BookIcon.parse(GsonHelper.getAsString(json, "icon"));

            List<BookPage> pages = new ArrayList<>();
            json.getAsJsonArray("pages").forEach(pageElement -> pages.add(PageType.parse(pageElement.getAsJsonObject())));

            entries.put(entryId, new BookEntry(entryId, category, name, icon, pages));
        }
        return entries;
    }

    private static ResourceLocation idFromPath(String namespace, ResourceLocation fullLocation, String prefix) {
        String path = fullLocation.getPath();
        String trimmed = path.substring(prefix.length(), path.length() - ".json".length());
        return ResourceLocation.fromNamespaceAndPath(namespace, trimmed);
    }

    private static JsonObject readJson(Resource resource) throws IOException {
        try (var reader = resource.openAsReader()) {
            return GsonHelper.parse(reader);
        }
    }
}
