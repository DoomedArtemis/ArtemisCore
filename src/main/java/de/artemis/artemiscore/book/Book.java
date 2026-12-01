package de.artemis.artemiscore.book;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

public record Book(ResourceLocation id, Component name, Component landingText, ResourceLocation texture,
                    Map<ResourceLocation, BookCategory> categories, Map<ResourceLocation, BookEntry> entries) {
    public static final ResourceLocation VANILLA_TEXTURE = ResourceLocation.withDefaultNamespace("textures/gui/book.png");

    public List<BookCategory> sortedCategories() {
        return categories.values().stream().sorted(Comparator.comparing(c -> c.name().getString())).toList();
    }

    public List<BookEntry> entriesIn(ResourceLocation categoryId) {
        return entries.values().stream()
                .filter(entry -> entry.category().equals(categoryId))
                .sorted(Comparator.comparing(e -> e.name().getString()))
                .toList();
    }
}
