package de.artemis.artemiscore.book.client;

import com.mojang.blaze3d.platform.InputConstants;
import de.artemis.artemiscore.book.BookIcon;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;

import org.jetbrains.annotations.Nullable;

final class BookmarkButton extends AbstractButton {
    static final int TAB_WIDTH = 22;
    static final int TAB_HEIGHT = 29;
    static final int MIN_TAB_HEIGHT = 21;
    static final int PIN_SIZE = 13;
    private static final long SLIDE_DURATION_MS = 180;

    private final BookTheme theme;
    private final Runnable press;
    @Nullable
    private final Runnable remove;
    @Nullable
    private final BookIcon icon;
    private final int color;
    private final boolean bottom;
    private final int tabLength;
    private final float tilt;
    private boolean pinned;
    private long slideStarted;
    private float fromReveal = 1;
    private float targetReveal = 1;

    BookmarkButton(int x, int y, int height, BookTheme theme, BookIcon icon, int color, boolean bottom, long seed,
                   Component label, Runnable press, Runnable remove) {
        super(x, y, TAB_WIDTH, height, label);
        this.theme = theme;
        this.press = press;
        this.remove = remove;
        this.icon = icon;
        this.color = color;
        this.bottom = bottom;
        RandomSource random = RandomSource.create(seed);
        this.tabLength = Math.max(19, height - random.nextInt(4));
        this.tilt = (random.nextFloat() - 0.5f) * 9f;
        setTooltip(Tooltip.create(label));
    }

    BookmarkButton(int x, int y, BookTheme theme, Runnable press) {
        super(x, y, PIN_SIZE, PIN_SIZE, Component.empty());
        this.theme = theme;
        this.press = press;
        this.remove = null;
        this.icon = null;
        this.color = 0;
        this.bottom = false;
        this.tabLength = 0;
        this.tilt = 0;
    }

    void setPinned(boolean pinned, Component label) {
        this.pinned = pinned;
        setMessage(label);
        setTooltip(Tooltip.create(label));
    }

    void slideIn() {
        fromReveal = 0;
        targetReveal = 1;
        slideStarted = Util.getMillis();
    }

    void continueSlideFrom(BookmarkButton previous) {
        slideStarted = previous.slideStarted;
        fromReveal = previous.fromReveal;
        targetReveal = previous.targetReveal;
    }

    void slideOut() {
        long now = Util.getMillis();
        fromReveal = revealAt(now);
        targetReveal = 0;
        slideStarted = now;
        active = false;
        setFocused(false);
    }

    boolean finishedSlidingOut() {
        return targetReveal == 0 && Util.getMillis() - slideStarted >= SLIDE_DURATION_MS;
    }

    private float revealAt(long now) {
        float progress = Mth.clamp((now - slideStarted) / (float) SLIDE_DURATION_MS, 0, 1);
        float eased = progress * progress * (3 - 2 * progress);
        return Mth.lerp(eased, fromReveal, targetReveal);
    }

    @Override
    public void onPress(InputWithModifiers input) {
        press.run();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT && active && visible && remove != null && isMouseOver(event.x(), event.y())) {
            remove.run();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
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
        int x = getX();
        int y = getY();
        if (icon == null) {
            drawPin(graphics, x, y, isHovered() && active);
            return;
        }
        boolean highlighted = isHoveredOrFocused();
        float reveal = revealAt(Util.getMillis());
        if (reveal <= 0) {
            return;
        }
        boolean sliding = reveal < 1;
        int height = getHeight();
        if (sliding) {
            graphics.enableScissor(x - 2, y - 1, x + TAB_WIDTH + 2, y + height + 1);
        }
        graphics.pose().pushMatrix();
        try {
            float anchorY = bottom ? 0 : height;
            float slide = (bottom ? -1 : 1) * (1 - reveal) * (height + 2);
            graphics.pose().translate(x + TAB_WIDTH / 2f, y + anchorY + slide);
            graphics.pose().rotate(tilt * Mth.DEG_TO_RAD);
            graphics.pose().translate(-TAB_WIDTH / 2f, bottom ? 0 : -tabLength);
            drawTab(graphics, highlighted);
        } finally {
            graphics.pose().popMatrix();
            if (sliding) {
                graphics.disableScissor();
            }
        }
    }

    private void drawPin(GuiGraphicsExtractor graphics, int x, int y, boolean highlighted) {
        BookTheme.Sprite sprite = pinned ? BookTheme.Sprite.PIN_SELECTED
                : highlighted ? BookTheme.Sprite.PIN_HOVER : BookTheme.Sprite.PIN;
        theme.draw(graphics, sprite, x, y);
    }

    private void drawTab(GuiGraphicsExtractor graphics, boolean highlighted) {
        theme.drawBookmarkTab(graphics, color, highlighted, bottom, tabLength);
        int iconSize = 16;
        int iconX = (TAB_WIDTH - iconSize) / 2;
        int inset = Math.min(5, (tabLength - iconSize) / 2);
        int iconY = bottom ? tabLength - iconSize - inset : inset;
        if (icon.isTexture()) {
            BookTextures.blitIcon(graphics, icon.texture(), iconX, iconY, iconSize);
        } else {
            BookItemRenderer.render(graphics, icon.item(), iconX, iconY, 0);
        }
    }

}
