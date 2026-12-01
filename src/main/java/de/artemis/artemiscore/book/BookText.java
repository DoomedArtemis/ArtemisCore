package de.artemis.artemiscore.book;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;

import java.util.Optional;

/**
 * Resolves a JSON text field. A plain string is a translation key - vanilla's own lang lookup
 * already falls back to printing the key itself if no translation exists, so authors can just as
 * well write literal text there. An object/array is parsed as a full vanilla text component, which
 * gives real color/bold/click/hover support with no bespoke markup language to maintain.
 */
public final class BookText {
    private BookText() {
    }

    public static Component resolve(JsonElement element) {
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
            return Component.translatable(element.getAsString());
        }
        return ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, element)
                .getOrThrow(error -> new IllegalArgumentException("Invalid text component: " + error));
    }

    public static Optional<Component> resolveOptional(JsonObject json, String key) {
        return json.has(key) ? Optional.of(resolve(json.get(key))) : Optional.empty();
    }
}
