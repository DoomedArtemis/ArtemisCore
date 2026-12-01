package de.artemis.artemiscore.book;

import de.artemis.artemiscore.book.page.BookPage;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public record BookEntry(ResourceLocation id, ResourceLocation category, Component name, BookIcon icon, List<BookPage> pages) {
}
