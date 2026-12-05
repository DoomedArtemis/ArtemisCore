package de.artemis.artemiscore.book.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

final class BookSearchBox extends EditBox {
    static final int HEIGHT = 20;
    private static final int LEFT_INSET = 20;
    private static final int RIGHT_INSET = 6;
    private static final int TEXT_TOP = 6;
    private final BookTheme theme;

    BookSearchBox(Font font, int x, int y, int width, Component label, BookTheme theme) {
        super(font, x + LEFT_INSET, y + TEXT_TOP, width - LEFT_INSET - RIGHT_INSET, HEIGHT - TEXT_TOP, label);
        this.theme = theme;
        setBordered(false);
        setTextColor(theme.color(BookTheme.Ink.SEARCH));
        setHint(label.copy().withStyle(style -> style.withColor(theme.color(BookTheme.Ink.SEARCH_HINT) & 0xFFFFFF)));
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return active && visible && overFrame(mouseX, mouseY);
    }

    @Override
    protected boolean clicked(double mouseX, double mouseY) {
        return isMouseOver(mouseX, mouseY);
    }

    private boolean overFrame(double mouseX, double mouseY) {
        return mouseX >= getX() - LEFT_INSET && mouseX < getX() + getWidth() + RIGHT_INSET
                && mouseY >= getY() - TEXT_TOP && mouseY < getY() - TEXT_TOP + HEIGHT;
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        super.onClick(Math.max(getX(), mouseX), mouseY);
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int x = getX() - LEFT_INSET;
        int y = getY() - TEXT_TOP;
        int right = getX() + getWidth() + RIGHT_INSET;
        theme.draw(graphics, isFocused() ? BookTheme.Sprite.SEARCH_FOCUSED : BookTheme.Sprite.SEARCH,
                x, y, right - x, HEIGHT);
        super.renderWidget(new NoShadowGraphics(graphics), mouseX, mouseY, partialTick);
    }

    /**
     * 1.20.1's EditBox has no setTextShadow(false) and always draws its text with a drop shadow, which darkens the
     * search text compared to newer versions. EditBox only draws through the calls below, so forward them unshadowed.
     */
    private static final class NoShadowGraphics extends GuiGraphics {
        private final GuiGraphics delegate;

        NoShadowGraphics(GuiGraphics delegate) {
            super(Minecraft.getInstance(), delegate.bufferSource());
            this.delegate = delegate;
        }

        @Override
        public PoseStack pose() {
            return delegate.pose();
        }

        @Override
        public int drawString(Font font, String text, int x, int y, int color) {
            return delegate.drawString(font, text, x, y, color, false);
        }

        @Override
        public int drawString(Font font, FormattedCharSequence text, int x, int y, int color) {
            return delegate.drawString(font, text, x, y, color, false);
        }

        @Override
        public int drawString(Font font, Component text, int x, int y, int color) {
            return delegate.drawString(font, text, x, y, color, false);
        }

        @Override
        public void fill(int minX, int minY, int maxX, int maxY, int color) {
            delegate.fill(minX, minY, maxX, maxY, color);
        }

        @Override
        public void fill(RenderType renderType, int minX, int minY, int maxX, int maxY, int color) {
            delegate.fill(renderType, minX, minY, maxX, maxY, color);
        }
    }
}
