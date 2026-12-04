package de.artemis.artemiscore.book.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

final class BookSearchBox extends EditBox {
    static final int HEIGHT = 20;
    private static final int LEFT_INSET = 20;
    private static final int RIGHT_INSET = 6;
    private static final int TEXT_TOP = 6;
    private static final int CURSOR_COLOR = 0xFFD0D0D0;
    private static final int MAX_QUERY_LENGTH = 100;
    private final BookTheme theme;
    private final Font font;
    private final Component hint;

    BookSearchBox(Font font, int x, int y, int width, Component label, BookTheme theme) {
        super(font, x + LEFT_INSET, y + TEXT_TOP, width - LEFT_INSET - RIGHT_INSET, HEIGHT - TEXT_TOP, label);
        this.theme = theme;
        this.font = font;
        this.hint = label;
        setBordered(false);
        setMaxLength(MAX_QUERY_LENGTH);
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return active && visible && overFrame(mouseX, mouseY);
    }

    private boolean overFrame(double mouseX, double mouseY) {
        return mouseX >= getX() - LEFT_INSET && mouseX < getX() + getWidth() + RIGHT_INSET
                && mouseY >= getY() - TEXT_TOP && mouseY < getY() - TEXT_TOP + HEIGHT;
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        super.onClick(new MouseButtonEvent(Math.max(getX(), event.x()), event.y(), event.buttonInfo()), false);
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double deltaX, double deltaY) {
        // Selection follows the legacy click and Shift-click behavior.
    }

    @Override
    public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int x = getX() - LEFT_INSET;
        int y = getY() - TEXT_TOP;
        int right = getX() + getWidth() + RIGHT_INSET;
        theme.draw(graphics, isFocused() ? BookTheme.Sprite.SEARCH_FOCUSED : BookTheme.Sprite.SEARCH,
                x, y, right - x, HEIGHT);
        renderText(graphics);
    }

    private void renderText(GuiGraphicsExtractor graphics) {
        String query = getValue();
        String visible = font.plainSubstrByWidth(query.substring(displayPos), getInnerWidth());
        int textX = getX();
        int textY = getY();
        if (visible.isEmpty() && !isFocused()) {
            BookTheme.drawText(graphics, font, hint, textX, textY, theme.color(BookTheme.Ink.SEARCH_HINT));
            return;
        }

        int color = theme.color(BookTheme.Ink.SEARCH);
        int cursor = getCursorPosition() - displayPos;
        boolean cursorVisible = cursor >= 0 && cursor <= visible.length();
        boolean useBar = getCursorPosition() < query.length() || query.length() >= MAX_QUERY_LENGTH;
        String beforeCursor = cursorVisible ? visible.substring(0, cursor) : visible;
        FormattedCharSequence prefix = FormattedCharSequence.forward(beforeCursor, Style.EMPTY);
        BookTheme.drawText(graphics, font, prefix, textX, textY, color);

        int cursorX = textX + (int) font.getSplitter().stringWidth(prefix);
        if (!cursorVisible) {
            cursorX = cursor > 0 ? textX + getWidth() : textX;
        } else if (useBar) {
            cursorX--;
        }
        if (cursorVisible && cursor < visible.length()) {
            BookTheme.drawText(graphics, font, FormattedCharSequence.forward(visible.substring(cursor), Style.EMPTY),
                    cursorX, textY, color);
        }
        if (cursorVisible && isFocused() && (Util.getMillis() - focusedTime) / 300L % 2L == 0L) {
            if (useBar) {
                graphics.fill(cursorX, textY - 1, cursorX + 1, textY + 10, CURSOR_COLOR);
            } else {
                BookTheme.drawText(graphics, font, "_", cursorX, textY, color);
            }
        }

        int selection = Mth.clamp(highlightPos - displayPos, 0, visible.length());
        if (selection != cursor) {
            int end = textX + font.width(visible.substring(0, selection)) - 1;
            int edge = textX + getWidth();
            graphics.textHighlight(Math.min(cursorX, edge), textY - 1, Math.min(end, edge), textY + 10, true);
        }
    }
}
