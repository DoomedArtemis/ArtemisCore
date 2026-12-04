package de.artemis.artemiscore.book.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Reads the real pixel size of an arbitrary book-page texture once (decoding the PNG header
 * through {@link NativeImage}, not uploading it to the GPU), and caches it - so image/spotlight
 * pages can scale a texture of any shape to fit its slot without distorting it, the way
 * {@code GuiGraphicsExtractor.blit} would if told to stretch a non-square source into a non-matching box.
 */
final class BookTextures {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<Identifier, int[]> SIZE_CACHE = new HashMap<>();
    private static final Map<Identifier, PixelBounds> ICON_BOUNDS = new HashMap<>();

    private record PixelBounds(int width, int height, int left, int top, int right, int bottom) {}

    private BookTextures() {
    }

    static void clearCaches() {
        SIZE_CACHE.clear();
        ICON_BOUNDS.clear();
    }

    /** {@code [width, height]} of the texture at {@code location}, or a 16x16 guess if it can't be read. */
    private static int[] sizeOf(Identifier location) {
        return SIZE_CACHE.computeIfAbsent(location, BookTextures::readSize);
    }

    private static int[] readSize(Identifier location) {
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(location);
        if (resource.isPresent()) {
            try (InputStream stream = resource.get().open(); NativeImage image = NativeImage.read(stream)) {
                return new int[] {image.getWidth(), image.getHeight()};
            } catch (IOException e) {
                LOGGER.warn("Failed to read size of book image {}", location, e);
            }
        }
        return new int[] {16, 16};
    }

    /** Draws {@code location} scaled to fit inside the {@code boxWidth x boxHeight} box without
     *  changing its aspect ratio, centered within any leftover space on the narrower axis. */
    static void blitContained(GuiGraphicsExtractor graphics, Identifier location, int boxX, int boxY, int boxWidth, int boxHeight) {
        int[] size = sizeOf(location);
        float scale = Math.min(boxWidth / (float) size[0], boxHeight / (float) size[1]);
        int drawWidth = Math.round(size[0] * scale);
        int drawHeight = Math.round(size[1] * scale);
        int x = boxX + (boxWidth - drawWidth) / 2;
        int y = boxY + (boxHeight - drawHeight) / 2;
        graphics.blit(RenderPipelines.GUI_TEXTURED, location, x, y, 0, 0, drawWidth, drawHeight, drawWidth, drawHeight);
    }

    /** Keeps the original scale and centers the visible part of a texture-backed item icon. */
    static void blitIcon(GuiGraphicsExtractor graphics, Identifier location, int boxX, int boxY, int size) {
        blitIcon(graphics, location, boxX, boxY, size, -1);
    }

    static void blitIcon(GuiGraphicsExtractor graphics, Identifier location, int boxX, int boxY, int size, int tint) {
        PixelBounds bounds = ICON_BOUNDS.computeIfAbsent(location, BookTextures::readIconBounds);
        float scale = Math.min(size / (float) bounds.width(), size / (float) bounds.height());
        int width = bounds.right() - bounds.left();
        int height = bounds.bottom() - bounds.top();
        int drawWidth = Math.max(1, Math.round(width * scale));
        int drawHeight = Math.max(1, Math.round(height * scale));
        graphics.pose().pushMatrix();
        try {
            graphics.pose().translate(boxX + (size - drawWidth) / 2f, boxY + (size - drawHeight) / 2f);
            graphics.blit(RenderPipelines.GUI_TEXTURED, location, 0, 0, bounds.left(), bounds.top(), drawWidth, drawHeight, width, height,
                    bounds.width(), bounds.height(), tint);
        } finally {
            graphics.pose().popMatrix();
        }
    }

    private static PixelBounds readIconBounds(Identifier location) {
        var resource = Minecraft.getInstance().getResourceManager().getResource(location);
        if (resource.isPresent()) {
            try (var stream = resource.get().open(); NativeImage image = NativeImage.read(stream)) {
                int width = image.getWidth();
                int height = image.getHeight();
                int left = width;
                int top = height;
                int right = 0;
                int bottom = 0;
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        if (image.getLuminanceOrAlpha(x, y) != 0) {
                            left = Math.min(left, x);
                            top = Math.min(top, y);
                            right = Math.max(right, x + 1);
                            bottom = Math.max(bottom, y + 1);
                        }
                    }
                }
                return right > left ? new PixelBounds(width, height, left, top, right, bottom)
                        : new PixelBounds(width, height, 0, 0, width, height);
            } catch (IOException e) {
                LOGGER.warn("Failed to read bounds of book icon {}", location, e);
            }
        }
        return new PixelBounds(16, 16, 0, 0, 16, 16);
    }
}
