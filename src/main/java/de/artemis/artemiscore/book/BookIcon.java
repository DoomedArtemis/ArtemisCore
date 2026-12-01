package de.artemis.artemiscore.book;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * An icon shown next to a category/entry or inside a spotlight page. Either a real item (rendered
 * the same way inventories render items) or, prefixed with {@code texture:}, a raw 16x16 texture.
 */
public record BookIcon(ItemStack item, ResourceLocation texture) {
    public static final BookIcon EMPTY = new BookIcon(ItemStack.EMPTY, null);
    private static final String TEXTURE_PREFIX = "texture:";

    public static BookIcon parse(String raw) {
        if (raw.startsWith(TEXTURE_PREFIX)) {
            return new BookIcon(ItemStack.EMPTY, ResourceLocation.parse(raw.substring(TEXTURE_PREFIX.length())));
        }
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(raw));
        return new BookIcon(new ItemStack(item), null);
    }

    public boolean isTexture() {
        return texture != null;
    }
}
