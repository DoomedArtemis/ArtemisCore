package de.artemis.artemiscore.book;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.ChatFormatting;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.StringDecomposer;

import java.util.Optional;

/**
 * Resolves a JSON text field. A plain string is a translation key - vanilla's own lang lookup
 * already falls back to printing the key itself if no translation exists, so authors can just as
 * well write literal text there. Macros in literal or translated strings are expanded when the
 * component is read, after the active language is available. See {@link BookMacros}. An
 * object/array is always parsed as a full vanilla text component, which gives real
 * color/bold/click/hover support with no bespoke markup language to maintain.
 */
public final class BookText {
    private static final char FORMAT_PREFIX = '\u00a7';

    private BookText() {
    }

    public static Component resolve(JsonElement element) {
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
            return MutableComponent.create(new BookString(element.getAsString()));
        }
        return ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, updateLegacyEvents(element))
                .getOrThrow(error -> new IllegalArgumentException("Invalid text component: " + error));
    }

    private static JsonElement updateLegacyEvents(JsonElement element) {
        if (element.isJsonArray()) {
            JsonArray array = new JsonArray();
            element.getAsJsonArray().forEach(child -> array.add(updateLegacyEvents(child)));
            return array;
        }
        if (!element.isJsonObject()) {
            return element;
        }
        JsonObject object = new JsonObject();
        element.getAsJsonObject().entrySet().forEach(entry ->
                object.add(entry.getKey(), updateLegacyEvents(entry.getValue())));
        if (!object.has("click_event") && object.remove("clickEvent") instanceof JsonObject click
                && click.has("action") && click.has("value")) {
            String action = click.get("action").getAsString();
            String value = click.get("value").getAsString();
            if (action.equals("change_page") && value.startsWith(BookMacros.ENTRY_LINK_PREFIX)) {
                click.addProperty("action", "custom");
                click.addProperty("id", BookMacros.ENTRY_LINK.toString());
                click.addProperty("payload", value.substring(BookMacros.ENTRY_LINK_PREFIX.length()));
            } else {
                String field = switch (action) {
                    case "open_url" -> "url";
                    case "open_file" -> "path";
                    case "run_command", "suggest_command" -> "command";
                    case "change_page" -> "page";
                    default -> "value";
                };
                if (field.equals("page")) {
                    click.addProperty(field, Integer.parseInt(value));
                } else {
                    click.addProperty(field, value);
                }
            }
            object.add("click_event", click);
        }
        if (!object.has("hover_event") && object.remove("hoverEvent") instanceof JsonObject hover
                && hover.has("action") && hover.has("contents")) {
            JsonElement contents = hover.remove("contents");
            switch (hover.get("action").getAsString()) {
                case "show_text" -> hover.add("value", contents);
                case "show_item" -> contents.getAsJsonObject().entrySet().forEach(entry ->
                        hover.add(entry.getKey(), entry.getValue()));
                case "show_entity" -> {
                    JsonObject entity = contents.getAsJsonObject();
                    hover.add("id", entity.get("type"));
                    hover.add("uuid", entity.get("id"));
                    if (entity.has("name")) {
                        hover.add("name", entity.get("name"));
                    }
                }
                default -> { }
            }
            object.add("hover_event", hover);
        }
        return object;
    }

    public static Optional<Component> resolveOptional(JsonObject json, String key) {
        return json.has(key) ? Optional.of(resolve(json.get(key))) : Optional.empty();
    }

    /**
     * Converts legacy codes in resolved text to styled spans before wrapping or trimming.
     * Visiting the component here lets Minecraft resolve translations in the active language.
     */
    public static Component formatLegacyCodes(Component text) {
        if (text.visitUnbounded(part -> part.indexOf(FORMAT_PREFIX) >= 0 ? Optional.of(true) : Optional.empty()).isEmpty()) {
            return text;
        }

        MutableComponent result = Component.empty();
        text.visitUnbounded((baseStyle, part) -> {
            Style style = baseStyle;
            int start = 0;
            for (int code = part.indexOf(FORMAT_PREFIX); code >= 0; code = part.indexOf(FORMAT_PREFIX, start)) {
                if (start < code) {
                    result.append(Component.literal(part.substring(start, code)).withStyle(style));
                }
                if (code + 1 == part.length()) {
                    return Optional.empty();
                }
                ChatFormatting format = ChatFormatting.getByCode(part.charAt(code + 1));
                if (format != null) {
                    style = format == ChatFormatting.RESET ? baseStyle : style.applyLegacyFormat(format);
                }
                start = code + 2;
            }
            if (start < part.length()) {
                result.append(Component.literal(part.substring(start)).withStyle(style));
            }
            return Optional.empty();
        }, Style.EMPTY);
        return result;
    }

    public static String plain(Component text) {
        return StringDecomposer.getPlainText(text);
    }

    private static final class BookString extends TranslatableContents {
        private BookString(String key) {
            super(key, null, NO_ARGS);
        }

        @Override
        public <T> Optional<T> visitUnbounded(FormattedText.StyledContentConsumer<T> visitor, Style style) {
            String text = Language.getInstance().getOrDefault(getKey());
            return BookMacros.hasMacros(text) ? BookMacros.expandText(text).visitUnbounded(visitor, style) : super.visitUnbounded(visitor, style);
        }

        @Override
        public <T> Optional<T> visitUnbounded(FormattedText.ContentConsumer<T> visitor) {
            String text = Language.getInstance().getOrDefault(getKey());
            return BookMacros.hasMacros(text) ? BookMacros.expandText(text).visitUnbounded(visitor) : super.visitUnbounded(visitor);
        }
    }
}
