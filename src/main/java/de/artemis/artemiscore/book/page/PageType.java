package de.artemis.artemiscore.book.page;

import com.google.gson.JsonObject;
import net.minecraft.util.GsonHelper;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Open registry of page type id (e.g. {@code "artemiscore:text"}) to a JSON parser. Left open so
 * other Artemis mods (or a future version of this one) can register their own page types without
 * touching this module.
 */
public final class PageType {
    private static final Map<String, Function<JsonObject, BookPage>> TYPES = new LinkedHashMap<>();

    static {
        register("artemiscore:text", TextPage::parse);
        register("artemiscore:image", ImagePage::parse);
        register("artemiscore:recipe", RecipePage::parse);
        register("artemiscore:trade", TradePage::parse);
        register("artemiscore:spotlight", SpotlightPage::parse);
        register("artemiscore:link", LinkPage::parse);
        register("artemiscore:relations", RelationsPage::parse);
        register("artemiscore:empty", EmptyPage::parse);
    }

    private PageType() {
    }

    public static void register(String type, Function<JsonObject, BookPage> parser) {
        TYPES.put(type, parser);
    }

    public static BookPage parse(JsonObject json) {
        String type = GsonHelper.getAsString(json, "type");
        Function<JsonObject, BookPage> parser = TYPES.get(type);
        if (parser == null) {
            throw new IllegalArgumentException("Unknown guide book page type: " + type);
        }
        return parser.apply(json);
    }
}
