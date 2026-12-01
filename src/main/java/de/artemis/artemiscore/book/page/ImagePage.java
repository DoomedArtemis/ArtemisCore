package de.artemis.artemiscore.book.page;

import com.google.gson.JsonObject;
import de.artemis.artemiscore.book.BookText;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public record ImagePage(Optional<Component> title, List<ResourceLocation> images, Optional<Component> text, boolean border)
        implements BookPage {
    public static ImagePage parse(JsonObject json) {
        List<ResourceLocation> images = new ArrayList<>();
        if (json.get("images").isJsonArray()) {
            json.getAsJsonArray("images").forEach(e -> images.add(ResourceLocation.parse(e.getAsString())));
        } else {
            images.add(ResourceLocation.parse(json.get("images").getAsString()));
        }
        return new ImagePage(BookText.resolveOptional(json, "title"), images, BookText.resolveOptional(json, "text"),
                GsonHelper.getAsBoolean(json, "border", false));
    }
}
