package de.artemis.artemiscore.book.page;

import com.google.gson.JsonObject;
import de.artemis.artemiscore.book.BookText;
import net.minecraft.network.chat.Component;

import java.util.Optional;

public record TextPage(Optional<Component> title, Component text) implements BookPage {
    public static TextPage parse(JsonObject json) {
        return new TextPage(BookText.resolveOptional(json, "title"), BookText.resolve(json.get("text")));
    }
}
