package de.artemis.artemiscore.book.page;

import com.google.gson.JsonObject;
import de.artemis.artemiscore.book.BookText;
import net.minecraft.network.chat.Component;
import net.minecraft.util.GsonHelper;

import java.util.Optional;

public record LinkPage(Optional<Component> title, String url, Component linkText, Optional<Component> text) implements BookPage {
    public static LinkPage parse(JsonObject json) {
        String url = GsonHelper.getAsString(json, "url");
        Component linkText = json.has("link_text") ? BookText.resolve(json.get("link_text")) : Component.literal(url);
        return new LinkPage(BookText.resolveOptional(json, "title"), url, linkText, BookText.resolveOptional(json, "text"));
    }
}
