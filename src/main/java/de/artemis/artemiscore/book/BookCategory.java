package de.artemis.artemiscore.book;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public record BookCategory(ResourceLocation id, Component name, Component description, BookIcon icon) {
}
