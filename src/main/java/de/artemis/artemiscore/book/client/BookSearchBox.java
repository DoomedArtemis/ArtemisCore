package de.artemis.artemiscore.book.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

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
        setTextShadow(false);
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
        super.renderWidget(graphics, mouseX, mouseY, partialTick);
    }
}
