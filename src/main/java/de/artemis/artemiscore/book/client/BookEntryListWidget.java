package de.artemis.artemiscore.book.client;

import de.artemis.artemiscore.book.BookIcon;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.List;
import java.util.function.Consumer;

/**
 * A small hand-rolled scrollable row list, shared by the categories and entries views. Deliberately
 * not built on a vanilla selection-list widget, since those have shifted shape across versions and
 * this is simple enough to own outright - keeping version-sensitive code concentrated in this one
 * client package.
 */
public final class BookEntryListWidget {
    private static final int ROW_HEIGHT = 18;

    public record Row(BookIcon icon, Component name, Runnable onClick) {
    }

    private final int x;
    private final int y;
    private final int width;
    private final int height;
    private List<Row> rows = List.of();
    private int scroll;

    public BookEntryListWidget(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public void setRows(List<Row> rows) {
        this.rows = rows;
        this.scroll = 0;
    }

    public void render(GuiGraphics graphics, Font font, int mouseX, int mouseY) {
        graphics.enableScissor(x, y, x + width, y + height);
        int rowY = y - scroll;
        for (Row row : rows) {
            if (rowY + ROW_HEIGHT >= y && rowY <= y + height) {
                boolean hovered = mouseX >= x && mouseX < x + width && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT;
                if (hovered) {
                    graphics.fill(x, rowY, x + width, rowY + ROW_HEIGHT, 0x30000000);
                }
                if (row.icon().isTexture()) {
                    graphics.blit(row.icon().texture(), x, rowY + 1, 0, 0, 16, 16, 16, 16);
                } else {
                    graphics.renderFakeItem(row.icon().item(), x, rowY + 1);
                }
                graphics.drawString(font, row.name(), x + 20, rowY + 5, 0x3F3F3F, false);
            }
            rowY += ROW_HEIGHT;
        }
        graphics.disableScissor();
    }

    public boolean mouseClicked(double mouseX, double mouseY) {
        if (mouseX < x || mouseX >= x + width || mouseY < y || mouseY >= y + height) {
            return false;
        }
        int index = (int) ((mouseY - y + scroll) / ROW_HEIGHT);
        if (index >= 0 && index < rows.size()) {
            rows.get(index).onClick().run();
            return true;
        }
        return false;
    }

    public boolean mouseScrolled(double scrollY) {
        int maxScroll = Math.max(0, rows.size() * ROW_HEIGHT - height);
        scroll = Mth.clamp(scroll - (int) (scrollY * ROW_HEIGHT), 0, maxScroll);
        return true;
    }
}
