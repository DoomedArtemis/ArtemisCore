package de.artemis.artemiscore.book.page;

import com.google.gson.JsonObject;
import de.artemis.artemiscore.book.BookIcon;
import de.artemis.artemiscore.book.BookText;
import net.minecraft.network.chat.Component;
import net.minecraft.util.GsonHelper;

import java.util.Optional;

public record SpotlightPage(Optional<Component> title, BookIcon item, Optional<Component> text) implements BookPage {
    public static SpotlightPage parse(JsonObject json) {
        BookIcon item = BookIcon.parse(GsonHelper.getAsString(json, "item"));
        return new SpotlightPage(BookText.resolveOptional(json, "title"), item, BookText.resolveOptional(json, "text"));
    }
}
