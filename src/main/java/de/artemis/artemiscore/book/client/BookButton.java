package de.artemis.artemiscore.book.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * A button drawn entirely from the guide book sprite atlas: either a cloth tab poking out of the
 * cover's right edge, or a dog-eared page corner used to turn pages.
 */
public final class BookButton extends AbstractButton {
    static final int ATLAS_SIZE = 512;

    private static final int TAB_U = 408;
    private static final int TAB_HOVER_U = 440;
    private static final int TAB_SPRITE_WIDTH = 26;
    private static final int TAB_HIDDEN_WIDTH = 10;
    static final int TAB_HEIGHT = 18;
    private static final int TAB_HOVER_SHIFT = 3;

    private static final int CORNER_U = 408;
    private static final int CORNER_HOVER_U = 432;
    private static final int CORNER_PREV_V = 64;
    private static final int CORNER_NEXT_V = 88;
    static final int CORNER_SIZE = 20;

    public enum Tab {
        CLOSE(0), HOME(1), BACK(2);

        private final int v;

        Tab(int row) {
            this.v = row * 20;
        }
    }

    private final Identifier atlas;
    private final int u;
    private final int hoverU;
    private final int v;
    private final int spriteWidth;
    private final int spriteHeight;
    private final int spriteOffsetX;
    private final int hoverShiftX;
    private final Runnable onPress;

    private BookButton(Identifier atlas, int x, int y, int width, int height, Component message,
                       int u, int hoverU, int v, int spriteWidth, int spriteHeight, int spriteOffsetX, int hoverShiftX,
                       Runnable onPress) {
        super(x, y, width, height, message);
        this.atlas = atlas;
        this.u = u;
        this.hoverU = hoverU;
        this.v = v;
        this.spriteWidth = spriteWidth;
        this.spriteHeight = spriteHeight;
        this.spriteOffsetX = spriteOffsetX;
        this.hoverShiftX = hoverShiftX;
        this.onPress = onPress;
        setTooltip(Tooltip.create(message));
    }

    /** A tab whose clickable area is only the part showing past the cover edge at {@code x}. */
    public static BookButton tab(Identifier atlas, int x, int y, Tab tab, Component label, Runnable onPress) {
        return new BookButton(atlas, x, y, TAB_SPRITE_WIDTH - TAB_HIDDEN_WIDTH, TAB_HEIGHT, label,
                TAB_U, TAB_HOVER_U, tab.v, TAB_SPRITE_WIDTH, TAB_HEIGHT, -TAB_HIDDEN_WIDTH, TAB_HOVER_SHIFT, onPress);
    }

    public static BookButton pageCorner(Identifier atlas, int x, int y, boolean next, Component label, Runnable onPress) {
        return new BookButton(atlas, x, y, CORNER_SIZE, CORNER_SIZE, label,
                CORNER_U, CORNER_HOVER_U, next ? CORNER_NEXT_V : CORNER_PREV_V, CORNER_SIZE, CORNER_SIZE, 0, 0, onPress);
    }

    @Override
    public void onPress(InputWithModifiers input) {
        onPress.run();
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }

    @Override
    protected void handleCursor(GuiGraphicsExtractor graphics) {
        // Guidebook controls retain the original mouse cursor.
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        boolean hot = active && isHovered();
        graphics.blit(RenderPipelines.GUI_TEXTURED, atlas, getX() + spriteOffsetX + (hot ? hoverShiftX : 0), getY(),
                hot ? hoverU : u, v, spriteWidth, spriteHeight, ATLAS_SIZE, ATLAS_SIZE);
    }
}
