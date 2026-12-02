package de.artemis.artemiscore.book;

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
        return ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, element)
                .getOrThrow(error -> new IllegalArgumentException("Invalid text component: " + error));
    }

    public static Optional<Component> resolveOptional(JsonObject json, String key) {
        return json.has(key) ? Optional.of(resolve(json.get(key))) : Optional.empty();
    }

    /**
     * Converts legacy codes in resolved text to styled spans before wrapping or trimming.
     * Visiting the component here lets Minecraft resolve translations in the active language.
     */
    public static Component formatLegacyCodes(Component text) {
        if (text.visit(part -> part.indexOf(FORMAT_PREFIX) >= 0 ? Optional.of(true) : Optional.empty()).isEmpty()) {
            return text;
        }

        MutableComponent result = Component.empty();
        text.visit((baseStyle, part) -> {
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
        public <T> Optional<T> visit(FormattedText.StyledContentConsumer<T> visitor, Style style) {
            String text = Language.getInstance().getOrDefault(getKey());
            return BookMacros.hasMacros(text) ? BookMacros.expandText(text).visit(visitor, style) : super.visit(visitor, style);
        }

        @Override
        public <T> Optional<T> visit(FormattedText.ContentConsumer<T> visitor) {
            String text = Language.getInstance().getOrDefault(getKey());
            return BookMacros.hasMacros(text) ? BookMacros.expandText(text).visit(visitor) : super.visit(visitor);
        }
    }
}
