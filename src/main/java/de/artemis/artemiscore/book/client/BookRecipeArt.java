package de.artemis.artemiscore.book.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Shared recipe ornaments from a guidebook's own texture atlas. */
public final class BookRecipeArt {
    public static final int SLOT_SIZE = 20;
    public static final int ARROW_WIDTH = 11;
    public static final int ARROW_HEIGHT = 7;

    private BookRecipeArt() {}

    public static void slot(GuiGraphics graphics, ResourceLocation atlas, int x, int y, int size) {
        graphics.blit(atlas, x, y, size, size, 408, 112, SLOT_SIZE, SLOT_SIZE,
                BookButton.ATLAS_SIZE, BookButton.ATLAS_SIZE);
    }

    public static void arrow(GuiGraphics graphics, ResourceLocation atlas, int x, int y) {
        graphics.blit(atlas, x, y, 432, 112, ARROW_WIDTH, ARROW_HEIGHT,
                BookButton.ATLAS_SIZE, BookButton.ATLAS_SIZE);
    }

    public static void processInk(GuiGraphics graphics, ResourceLocation atlas, int x1, int y1, int x2, int y2) {
        int width = Math.abs(x2 - x1);
        int height = Math.abs(y2 - y1);
        if (width > 0 && height > 0) {
            graphics.blit(atlas, Math.min(x1, x2), Math.min(y1, y2), width, height, 267, 288, 1, 1,
                    BookButton.ATLAS_SIZE, BookButton.ATLAS_SIZE);
        }
    }
}
