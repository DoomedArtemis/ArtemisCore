package de.artemis.artemiscore.book.client;

import de.artemis.artemiscore.book.Book;
import de.artemis.artemiscore.book.BookRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class BookClient {
    private BookClient() {
    }

    public static void openBook(Identifier bookId) {
        Book book = BookRegistry.get(bookId).orElse(null);
        if (book == null) {
            Minecraft.getInstance().player.displayClientMessage(
                    Component.translatable("book.artemiscore.missing", bookId.toString()), true);
            return;
        }
        Minecraft.getInstance().setScreen(new GuideBookScreen(book));
    }
}
