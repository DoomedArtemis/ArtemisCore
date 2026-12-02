package de.artemis.artemiscore.book;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;

/**
 * @param sortNum     lower sorts first; categories tied on this sort by name.
 * @param advancement if present, the category is locked (shown but not enterable) until the
 *                     viewing player has completed this advancement; synced to the client by
 *                     {@code book.network.BookNetworking}.
 * @param secret        if locked and true, the category's name/description/icon are hidden
 *                       entirely (shown as "???") rather than just greyed out.
 * @param centeredTitle centers the category title on the left page of its entries screen.
 */
public record BookCategory(ResourceLocation id, Component name, Component description, BookIcon icon,
                            int sortNum, Optional<ResourceLocation> advancement, boolean secret, boolean centeredTitle) {
}
