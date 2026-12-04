package de.artemis.artemiscore.book;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A small Patchouli-style {@code $(...)} macro language for the plain-string text path in
 * {@link BookText}, so book authors can add inline formatting, links, commands and item names
 * without hand-writing a full vanilla text component JSON tree. Only {@code net.minecraft.locale}
 * (common to both sides) is used directly here; anything that needs a client-only lookup (the
 * local player's name) goes through a supplier so this class stays safe to reference from either
 * side.
 */
public final class BookMacros {
    public static final Identifier ENTRY_LINK = Identifier.fromNamespaceAndPath("artemiscore", "entry_link");
    public static final String ENTRY_LINK_PREFIX = "entry:";
    private static final Pattern TOKEN = Pattern.compile("\\$\\(([^)]*)\\)");

    private static Supplier<String> playerNameSupplier = () -> "Player";

    private BookMacros() {
    }

    /** Lets client-side glue (see {@code ArtemisCoreClient}) supply the local player's name for {@code $(playername)}. */
    public static void setPlayerNameSupplier(Supplier<String> supplier) {
        playerNameSupplier = supplier;
    }

    public static boolean hasMacros(String raw) {
        return raw.indexOf("$(") >= 0;
    }

    public static Component expand(String translationKey) {
        return expandText(Language.getInstance().getOrDefault(translationKey));
    }

    static Component expandText(String text) {
        MutableComponent result = Component.empty();
        Style style = Style.EMPTY;

        Matcher matcher = TOKEN.matcher(text);
        int last = 0;
        while (matcher.find()) {
            if (matcher.start() > last) {
                result.append(Component.literal(text.substring(last, matcher.start())).withStyle(style));
            }
            style = applyToken(matcher.group(1), style, result);
            last = matcher.end();
        }
        if (last < text.length()) {
            result.append(Component.literal(text.substring(last)).withStyle(style));
        }
        return result;
    }

    /** Applies one {@code $(token)}: either returns the style subsequent literal text should use,
     *  or (for content-producing tokens like line breaks) appends directly to {@code result}. */
    private static Style applyToken(String rawToken, Style style, MutableComponent result) {
        String token = rawToken.trim();
        String lower = token.toLowerCase(Locale.ROOT);
        switch (lower) {
            case "", "reset", "clear" -> {
                return Style.EMPTY;
            }
            case "bold", "b" -> {
                return style.withBold(true);
            }
            case "italic", "i" -> {
                return style.withItalic(true);
            }
            case "underline", "u" -> {
                return style.withUnderlined(true);
            }
            case "strikethrough", "st" -> {
                return style.withStrikethrough(true);
            }
            case "obfuscated", "o" -> {
                return style.withObfuscated(true);
            }
            case "br" -> {
                result.append("\n");
                return style;
            }
            case "p", "br2" -> {
                result.append("\n\n");
                return style;
            }
            case "playername" -> {
                result.append(Component.literal(playerNameSupplier.get()).withStyle(style));
                return style;
            }
            default -> {
                // fall through to the prefixed/colour tokens below
            }
        }

        if (lower.startsWith("#") && token.length() == 7) {
            try {
                return style.withColor(Integer.parseInt(token.substring(1), 16));
            } catch (NumberFormatException ignored) {
                return style;
            }
        }
        if (lower.startsWith("l:")) {
            Style link = style.withUnderlined(true);
            try {
                return link.withClickEvent(new ClickEvent.OpenUrl(java.net.URI.create(token.substring(2))));
            } catch (IllegalArgumentException ignored) {
                return link;
            }
        }
        if (lower.startsWith(ENTRY_LINK_PREFIX)) {
            return style.withUnderlined(true).withColor(ChatFormatting.DARK_AQUA)
                    .withClickEvent(new ClickEvent.Custom(ENTRY_LINK, java.util.Optional.of(
                            net.minecraft.nbt.StringTag.valueOf(token.substring(ENTRY_LINK_PREFIX.length()).trim()))));
        }
        if (lower.startsWith("cmd:")) {
            String command = token.substring(4);
            if (!command.startsWith("/")) {
                command = "/" + command;
            }
            return style.withClickEvent(new ClickEvent.RunCommand(command.substring(1)));
        }
        if (lower.startsWith("item:")) {
            result.append(itemName(token.substring(5)).copy().withStyle(style));
            return style;
        }

        ChatFormatting formatting = chatFormatting(lower);
        if (formatting != null) {
            return style.withColor(formatting);
        }
        return style;
    }

    private static ChatFormatting chatFormatting(String name) {
        String clean = name.replaceAll("[^a-z]", "");
        for (ChatFormatting formatting : ChatFormatting.values()) {
            if (formatting.name().toLowerCase(Locale.ROOT).replace("_", "").equals(clean)) {
                return formatting;
            }
        }
        return null;
    }

    private static Component itemName(String idString) {
        Identifier id = Identifier.tryParse(idString);
        if (id == null) {
            return Component.literal(idString);
        }
        Item item = BuiltInRegistries.ITEM.getValue(id);
        return new ItemStack(item).getHoverName();
    }
}
