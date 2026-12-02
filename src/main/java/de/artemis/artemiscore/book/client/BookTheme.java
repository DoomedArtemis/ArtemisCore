package de.artemis.artemiscore.book.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import de.artemis.artemiscore.book.Book;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

import java.io.IOException;
import java.util.Arrays;

/** The shared artwork and text swatches in the lower half of the 512x512 book atlas. */
final class BookTheme {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int SWATCH_Y = 324;
    private static final int MARKER = 511;

    enum Ink { HEADING, MUTED, BODY, ERROR, ROW_NAME, LOCKED, SEARCH, SEARCH_HINT, ITEM_SHADOW, LOCKED_ICON, PAGE_BG }

    enum Sprite {
        SEARCH(0, 264, 164, 20), SEARCH_FOCUSED(164, 264, 164, 20),
        PIN(328, 264, 13, 13), PIN_HOVER(341, 264, 13, 13), PIN_SELECTED(354, 264, 13, 13),
        LOCK(248, 288, 6, 8), PLUS(256, 288, 5, 5),
        ROW_HOVER(264, 288, 1, 1), IMAGE_FRAME(266, 288, 1, 1),
        ROW_DIVIDER(0, 320, 160, 1);

        private final int u;
        private final int v;
        private final int width;
        private final int height;

        Sprite(int u, int v, int width, int height) {
            this.u = u;
            this.v = v;
            this.width = width;
            this.height = height;
        }
    }

    private final ResourceLocation atlas;
    private final int[] inks;

    private BookTheme(ResourceLocation atlas, int[] inks) {
        this.atlas = atlas;
        this.inks = inks;
    }

    static BookTheme load(ResourceLocation requested) {
        BookTheme theme = read(requested);
        if (theme == null && !requested.equals(Book.DEFAULT_TEXTURE)) {
            theme = read(Book.DEFAULT_TEXTURE);
        }
        if (theme != null) {
            return theme;
        }
        int[] inks = new int[Ink.values().length];
        Arrays.fill(inks, 0xFF000000);
        inks[Ink.ITEM_SHADOW.ordinal()] = 0;
        inks[Ink.PAGE_BG.ordinal()] = 0xFFF4E7C8;
        return new BookTheme(Book.DEFAULT_TEXTURE, inks);
    }

    private static BookTheme read(ResourceLocation atlas) {
        var resource = Minecraft.getInstance().getResourceManager().getResource(atlas);
        if (resource.isEmpty()) {
            return null;
        }
        try (var stream = resource.get().open(); NativeImage image = NativeImage.read(stream)) {
            if (image.getWidth() <= MARKER || image.getHeight() <= MARKER || image.getLuminanceOrAlpha(MARKER, MARKER) == 0) {
                return null;
            }
            int[] inks = new int[Ink.values().length];
            for (int i = 0; i < inks.length; i++) {
                int abgr = image.getPixelRGBA(i, SWATCH_Y);
                inks[i] = (abgr & 0xFF00FF00) | ((abgr & 0xFF) << 16) | ((abgr >>> 16) & 0xFF);
            }
            return new BookTheme(atlas, inks);
        } catch (IOException e) {
            LOGGER.warn("Could not read guidebook theme {}", atlas, e);
            return null;
        }
    }

    ResourceLocation atlas() {
        return atlas;
    }

    int color(Ink ink) {
        return inks[ink.ordinal()];
    }

    void draw(GuiGraphics graphics, Sprite sprite, int x, int y) {
        draw(graphics, sprite, x, y, sprite.width, sprite.height);
    }

    void draw(GuiGraphics graphics, Sprite sprite, int x, int y, int width, int height) {
        if (width > 0 && height > 0) {
            graphics.blit(atlas, x, y, width, height, sprite.u, sprite.v, sprite.width, sprite.height,
                    BookButton.ATLAS_SIZE, BookButton.ATLAS_SIZE);
        }
    }

    void drawBookmarkTab(GuiGraphics graphics, int color, boolean highlighted, boolean bottom, int length) {
        int u = (color + (highlighted ? 4 : 0)) * BookmarkButton.TAB_WIDTH;
        int v = bottom ? 328 + BookmarkButton.TAB_HEIGHT - length : 288;
        graphics.blit(atlas, 0, 0, u, v, BookmarkButton.TAB_WIDTH, length, BookButton.ATLAS_SIZE, BookButton.ATLAS_SIZE);
    }
}
