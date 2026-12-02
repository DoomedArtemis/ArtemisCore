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
 * <p>
 * Only {@code book.json} itself must live in the book id's own namespace; categories and entries
 * are collected from every namespace that mirrors the book's path (e.g. any other mod's resources
 * at {@code assets/<their namespace>/artemiscore/books/<book path>/entries/...}), the same way
 * Patchouli lets an "addon" resource pack extend someone else's book. Each contributed
 * category/entry keeps the id of whichever namespace defined it, so two add-ons picking the same
 * file name can't collide with each other or with the base book.
 * <p>
 * A book's texture defaults to a simple convention rather than requiring every dependent mod to
 * set {@code book_texture} explicitly: if {@code assets/<book id's namespace>/textures/gui/book/book.png}
 * exists, that's used - so a mod just drops in its own re-coloured copy of the atlas (same 512x512
 * layout, different palette) and its book picks it up automatically. {@code book_texture} still
 * wins if set, for a mod that wants a texture outside that convention (a different namespace, or a
 * genuinely different layout).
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
                    : namespaceTexture(manager, bookId.getNamespace());
            boolean centeredTitle = bookJson.has("centered_title") && bookJson.get("centered_title").getAsBoolean();
            boolean centerTitleOnFirstPage = GsonHelper.getAsBoolean(bookJson, "center_title_on_first_page", false);

            Map<ResourceLocation, BookCategory> categories = loadCategories(manager, base);
            Map<ResourceLocation, BookEntry> entries = loadEntries(manager, base);

            return Optional.of(new Book(bookId, name, landingText, texture, categories, entries,
                    centeredTitle, centerTitleOnFirstPage));
        } catch (IOException | RuntimeException e) {
            LOGGER.error("Failed to load guide book {}", bookId, e);
            return Optional.empty();
        }
    }

    private static Map<ResourceLocation, BookCategory> loadCategories(ResourceManager manager, String base) throws IOException {
        Map<ResourceLocation, BookCategory> categories = new LinkedHashMap<>();
        Map<ResourceLocation, Resource> found = manager.listResources(base + "/categories", loc -> loc.getPath().endsWith(".json"));

        for (Map.Entry<ResourceLocation, Resource> entry : found.entrySet()) {
            ResourceLocation categoryId = idFromPath(entry.getKey(), base + "/categories/");
            JsonObject json = readJson(entry.getValue());
            Component name = BookText.resolve(json.get("name"));
            Component description = BookText.resolve(json.get("description"));
            BookIcon icon = BookIcon.parse(GsonHelper.getAsString(json, "icon"));
            int sortNum = json.has("sortnum") ? json.get("sortnum").getAsInt() : 0;
            Optional<ResourceLocation> advancement = json.has("advancement")
                    ? Optional.of(ResourceLocation.parse(json.get("advancement").getAsString()))
                    : Optional.empty();
            boolean secret = json.has("secret") && json.get("secret").getAsBoolean();
            boolean centeredTitle = json.has("centered_title") && json.get("centered_title").getAsBoolean();
            categories.put(categoryId, new BookCategory(categoryId, name, description, icon, sortNum, advancement, secret, centeredTitle));
        }
        return categories;
    }

    private static Map<ResourceLocation, BookEntry> loadEntries(ResourceManager manager, String base) throws IOException {
        Map<ResourceLocation, BookEntry> entries = new LinkedHashMap<>();
        Map<ResourceLocation, Resource> found = manager.listResources(base + "/entries", loc -> loc.getPath().endsWith(".json"));

        for (Map.Entry<ResourceLocation, Resource> entry : found.entrySet()) {
            ResourceLocation entryId = idFromPath(entry.getKey(), base + "/entries/");
            JsonObject json = readJson(entry.getValue());
            Component name = BookText.resolve(json.get("name"));
            ResourceLocation category = ResourceLocation.parse(GsonHelper.getAsString(json, "category"));
            BookIcon icon = BookIcon.parse(GsonHelper.getAsString(json, "icon"));

            List<BookPage> pages = new ArrayList<>();
            json.getAsJsonArray("pages").forEach(pageElement -> pages.add(PageType.parse(pageElement.getAsJsonObject())));
            float textScale = json.has("text_scale") ? json.get("text_scale").getAsFloat() : 1.0f;
            int sortNum = json.has("sortnum") ? json.get("sortnum").getAsInt() : 0;
            Optional<ResourceLocation> advancement = json.has("advancement")
                    ? Optional.of(ResourceLocation.parse(json.get("advancement").getAsString()))
                    : Optional.empty();
            boolean secret = json.has("secret") && json.get("secret").getAsBoolean();

            entries.put(entryId, new BookEntry(entryId, category, name, icon, pages, textScale, sortNum, advancement, secret));
        }
        return entries;
    }

    /** The book's own namespace's re-coloured atlas, if it shipped one, else ArtemisCore's default. */
    private static ResourceLocation namespaceTexture(ResourceManager manager, String namespace) {
        ResourceLocation candidate = ResourceLocation.fromNamespaceAndPath(namespace, "textures/gui/book/book.png");
        return manager.getResource(candidate).isPresent() ? candidate : Book.DEFAULT_TEXTURE;
    }

    /** Keeps the id in the contributing namespace (not the book's own), so an addon pack's
     *  category/entry files never collide with the base book's or another addon's. */
    private static ResourceLocation idFromPath(ResourceLocation fullLocation, String prefix) {
        String path = fullLocation.getPath();
        String trimmed = path.substring(prefix.length(), path.length() - ".json".length());
        return ResourceLocation.fromNamespaceAndPath(fullLocation.getNamespace(), trimmed);
    }

    private static JsonObject readJson(Resource resource) throws IOException {
        try (var reader = resource.openAsReader()) {
            return GsonHelper.parse(reader);
        }
    }
}
