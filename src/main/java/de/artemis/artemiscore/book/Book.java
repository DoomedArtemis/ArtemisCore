package de.artemis.artemiscore.book;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * @param centeredTitle legacy option for centering the title on the left page of the opening spread.
 * @param centerTitleOnFirstPage centers the title on the left page of the opening spread.
 */
public record Book(ResourceLocation id, Component name, Component landingText, ResourceLocation texture,
                    Map<ResourceLocation, BookCategory> categories, Map<ResourceLocation, BookEntry> entries,
                    boolean centeredTitle, boolean centerTitleOnFirstPage) {
    /** ArtemisCore's 512x512 book sprite atlas, used unless a book overrides {@code book_texture} with one of the same layout. */
    public static final ResourceLocation DEFAULT_TEXTURE = ResourceLocation.fromNamespaceAndPath("artemiscore", "textures/gui/book/book.png");

    public Book(ResourceLocation id, Component name, Component landingText, ResourceLocation texture,
                Map<ResourceLocation, BookCategory> categories, Map<ResourceLocation, BookEntry> entries,
                boolean centeredTitle) {
        this(id, name, landingText, texture, categories, entries, centeredTitle, false);
    }

    public List<BookCategory> sortedCategories() {
        return categories.values().stream()
                .sorted(Comparator.comparingInt(BookCategory::sortNum).thenComparing(c -> BookText.plain(c.name())))
                .toList();
    }

    public List<BookEntry> entriesIn(ResourceLocation categoryId) {
        return entries.values().stream()
                .filter(entry -> entry.category().equals(categoryId))
                .sorted(Comparator.comparingInt(BookEntry::sortNum).thenComparing(e -> BookText.plain(e.name())))
                .toList();
    }
}
