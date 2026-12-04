package de.artemis.artemiscore.book.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Shared recipe ornaments from a guidebook's own texture atlas. */
public final class BookRecipeArt {
    public static final int SLOT_SIZE = 20;
    public static final int ARROW_WIDTH = 11;
    public static final int ARROW_HEIGHT = 7;

    private BookRecipeArt() {}

    public static void slot(GuiGraphicsExtractor graphics, Identifier atlas, int x, int y, int size) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, atlas, x, y, 408, 112, size, size, SLOT_SIZE, SLOT_SIZE,
                BookButton.ATLAS_SIZE, BookButton.ATLAS_SIZE);
    }

    public static void arrow(GuiGraphicsExtractor graphics, Identifier atlas, int x, int y) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, atlas, x, y, 432, 112, ARROW_WIDTH, ARROW_HEIGHT,
                BookButton.ATLAS_SIZE, BookButton.ATLAS_SIZE);
    }

    public static void processInk(GuiGraphicsExtractor graphics, Identifier atlas, int x1, int y1, int x2, int y2) {
        int width = Math.abs(x2 - x1);
        int height = Math.abs(y2 - y1);
        if (width > 0 && height > 0) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, atlas, Math.min(x1, x2), Math.min(y1, y2), 267, 288, width, height, 1, 1,
                    BookButton.ATLAS_SIZE, BookButton.ATLAS_SIZE);
        }
    }
}
