package de.artemis.artemiscore.book.page;

import com.google.gson.JsonObject;
import de.artemis.artemiscore.book.BookText;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** A clickable list of other entries (by id, resolved within the same book) - the one and only
 *  way to cross-link entries, so inline text never needs a bespoke link syntax. */
public record RelationsPage(Optional<Component> title, List<ResourceLocation> entries, Optional<Component> text)
        implements BookPage {
    public static RelationsPage parse(JsonObject json) {
        List<ResourceLocation> entries = new ArrayList<>();
        json.getAsJsonArray("entries").forEach(e -> entries.add(ResourceLocation.parse(e.getAsString())));
        return new RelationsPage(BookText.resolveOptional(json, "title"), entries, BookText.resolveOptional(json, "text"));
    }
}
