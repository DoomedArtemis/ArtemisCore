package de.artemis.artemiscore.book.client;

import com.mojang.blaze3d.systems.RenderSystem;
import de.artemis.artemiscore.book.Book;
import de.artemis.artemiscore.book.BookIcon;
import de.artemis.artemiscore.book.BookText;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * A small hand-rolled scrollable row list, shared by the categories and entries views. Deliberately
 * not built on a vanilla selection-list widget, since those have shifted shape across versions and
 * this is simple enough to own outright - keeping version-sensitive code concentrated in this one
 * client package.
 */
public final class BookEntryListWidget {
    private static final int ROW_HEIGHT = 20;
    static final int ROW_HEIGHT_WITH_DESCRIPTION = 30;
    static final int COMPACT_ROW_HEIGHT = 15;

    /** @param locked           true once this row is gated behind an unmet advancement: not
     *                          clickable, shown with a lock mark.
     *  @param secret           if locked and true, {@code name} is already a placeholder like
     *                          "???" - it must be shown as-is, not obfuscated into something else
     *                          unreadable.
     *  @param lockAdvancement  the advancement gating this row, if locked and not secret - its
     *                          title is resolved fresh for the tooltip each time one is shown
     *                          (not baked in when the row was built), so it's correct even if the
     *                          client's advancement tree hadn't synced yet at that point. */
    public record Row(BookIcon icon, Component name, Optional<Component> description, boolean locked, boolean secret,
                      Optional<ResourceLocation> lockAdvancement, Runnable onClick) {
        public Row(BookIcon icon, Component name, Optional<Component> description, Runnable onClick) {
            this(icon, name, description, false, false, Optional.empty(), onClick);
        }

        public Row(BookIcon icon, Component name, Runnable onClick) {
            this(icon, name, Optional.empty(), false, false, Optional.empty(), onClick);
        }

        private int height() {
            return description.isPresent() ? ROW_HEIGHT_WITH_DESCRIPTION : ROW_HEIGHT;
        }

        /** True for a row whose real content should be obscured (black icon, obfuscated text) -
         *  a locked row that isn't already showing a "???" placeholder. */
        private boolean obscured() {
            return locked && !secret;
        }
    }

    private final BookTheme theme;
    private int x;
    private int y;
    private int width;
    private int height;
    private List<Row> rows = List.of();
    private int scroll;
    private boolean compact;

    public BookEntryListWidget(int x, int y, int width, int height) {
        this(x, y, width, height, BookTheme.load(Book.DEFAULT_TEXTURE));
    }

    BookEntryListWidget(int x, int y, int width, int height, BookTheme theme) {
        this.theme = theme;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public void setBounds(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public void setRows(List<Row> rows) {
        setRows(rows, false);
    }

    void setRows(List<Row> rows, boolean compact) {
        this.rows = rows;
        this.compact = compact;
        this.scroll = 0;
    }

    private int rowHeight(Row row) {
        return compact && row.description().isEmpty() ? COMPACT_ROW_HEIGHT : row.height();
    }

    public void render(GuiGraphics graphics, Font font, int mouseX, int mouseY) {
        // The scissor is in screen coordinates, even when a page is turning.
        var transform = graphics.pose().last().pose();
        Vector3f topLeft = transform.transformPosition(x, y, 0, new Vector3f());
        Vector3f bottomRight = transform.transformPosition(x + width, y + height, 0, new Vector3f());
        graphics.enableScissor(Mth.floor(topLeft.x), Mth.floor(topLeft.y),
                Mth.ceil(bottomRight.x), Mth.ceil(bottomRight.y));
        int rowY = y - scroll;
        int textInset = compact ? 19 : 24;
        int textWidth = width - textInset;
        int iconSize = compact ? 12 : 16;
        Optional<Component> hoveredHint = Optional.empty();
        for (Row row : rows) {
            int rowHeight = rowHeight(row);
            if (rowY + rowHeight >= y && rowY <= y + height) {
                boolean hovered = mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height
                        && mouseY >= rowY && mouseY < rowY + rowHeight;
                if (hovered && !row.locked()) {
                    theme.draw(graphics, BookTheme.Sprite.ROW_HOVER, x, rowY, width, rowHeight - 1);
                }
                theme.draw(graphics, BookTheme.Sprite.ROW_DIVIDER, x + 2, rowY + rowHeight - 1, width - 4, 1);
                boolean obscured = row.obscured();
                int iconY = rowY + (rowHeight - 1 - iconSize) / 2;
                drawIcon(graphics, row.icon(), x + 4, iconY, iconSize, obscured);

                Component name = fit(font, row.name(), compact && row.locked() ? textWidth - 10 : textWidth);
                int nameColor = theme.color(row.locked() ? BookTheme.Ink.LOCKED : BookTheme.Ink.ROW_NAME);
                int nameY = rowY + (compact ? (rowHeight - font.lineHeight) / 2 : row.description().isPresent() ? 5 : 6);
                graphics.drawString(font, obscured ? scramble(name) : name, x + textInset, nameY, nameColor, false);
                if (row.description().isPresent()) {
                    Component description = fit(font, row.description().get(), textWidth);
                    int descColor = theme.color(row.locked() ? BookTheme.Ink.LOCKED : BookTheme.Ink.MUTED);
                    graphics.drawString(font, obscured ? scramble(description) : description, x + textInset, rowY + 16, descColor, false);
                }
                if (row.locked()) {
                    int lockY = compact ? (rowHeight - 8) / 2 : (rowHeight - 1) / 2 - 6;
                    theme.draw(graphics, BookTheme.Sprite.LOCK, x + width - 11, rowY + lockY);
                    if (hovered && row.lockAdvancement().isPresent()) {
                        hoveredHint = Optional.of(BookUnlocks.lockHintText(row.lockAdvancement().get()));
                    }
                }
            }
            rowY += rowHeight;
        }
        graphics.disableScissor();
        hoveredHint.ifPresent(hint -> graphics.renderTooltip(font, hint, mouseX, mouseY));
    }

    /** Tints locked icons using the atlas swatch while preserving the original shape. */
    private void drawIcon(GuiGraphics graphics, BookIcon icon, int x, int y, int size, boolean locked) {
        float[] previous = locked ? RenderSystem.getShaderColor().clone() : null;
        if (locked) {
            int color = theme.color(BookTheme.Ink.LOCKED_ICON);
            RenderSystem.setShaderColor(FastColor.ARGB32.red(color) / 255f, FastColor.ARGB32.green(color) / 255f,
                    FastColor.ARGB32.blue(color) / 255f, FastColor.ARGB32.alpha(color) / 255f);
        }
        if (icon.isTexture()) {
            BookTextures.blitIcon(graphics, icon.texture(), x, y, size);
        } else {
            graphics.pose().pushPose();
            graphics.pose().translate(x, y, 0);
            float scale = size / 16f;
            graphics.pose().scale(scale, scale, 1);
            BookItemRenderer.render(graphics, icon.item(), 0, 0, locked ? 0 : theme.color(BookTheme.Ink.ITEM_SHADOW));
            graphics.pose().popPose();
        }
        if (locked) {
            RenderSystem.setShaderColor(previous[0], previous[1], previous[2], previous[3]);
        }
    }

    /** Replaces letters/digits with a fixed, non-animated garble - unlike vanilla's obfuscated
     *  style, which keeps reshuffling every frame - while keeping word lengths, spacing, and
     *  punctuation exactly as in the real text, so a locked row still reads as "a name" and "a
     *  sentence" without revealing what either actually says. Seeded by the real text itself, so
     *  the same entry always garbles the same way instead of re-randomizing on every rebuild. */
    private static Component scramble(Component component) {
        String real = BookText.plain(component);
        Random random = new Random(real.hashCode());
        StringBuilder garbled = new StringBuilder(real.length());
        for (int i = 0; i < real.length(); i++) {
            garbled.append(scrambleChar(real.charAt(i), random));
        }
        return Component.literal(garbled.toString()).withStyle(component.getStyle());
    }

    private static char scrambleChar(char c, Random random) {
        if (Character.isUpperCase(c)) {
            return (char) ('A' + random.nextInt(26));
        }
        if (Character.isLowerCase(c)) {
            return (char) ('a' + random.nextInt(26));
        }
        if (Character.isDigit(c)) {
            return (char) ('0' + random.nextInt(10));
        }
        return c;
    }

    static Component fit(Font font, Component text, int maxWidth) {
        if (font.width(text) <= maxWidth) {
            return text;
        }
        Component ellipsis = Component.literal("...").withStyle(text.getStyle());
        FormattedText trimmed = font.substrByWidth(BookText.formatLegacyCodes(text), maxWidth - font.width(ellipsis));
        MutableComponent fitted = Component.empty();
        trimmed.visit((style, part) -> {
            fitted.append(Component.literal(part).withStyle(style));
            return Optional.empty();
        }, Style.EMPTY);
        return fitted.append(ellipsis);
    }

    public boolean mouseClicked(double mouseX, double mouseY) {
        if (mouseX < x || mouseX >= x + width || mouseY < y || mouseY >= y + height) {
            return false;
        }
        int rowY = y - scroll;
        for (Row row : rows) {
            int rowHeight = rowHeight(row);
            if (mouseY >= rowY && mouseY < rowY + rowHeight) {
                if (!row.locked()) {
                    row.onClick().run();
                }
                return true;
            }
            rowY += rowHeight;
        }
        return false;
    }

    public boolean isMouseOver(double mouseX, double mouseY) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    public boolean mouseScrolled(double scrollY) {
        int maxScroll = Math.max(0, totalHeight() - height);
        scroll = Mth.clamp(scroll - (int) (scrollY * (compact ? COMPACT_ROW_HEIGHT : ROW_HEIGHT)), 0, maxScroll);
        return true;
    }

    private int totalHeight() {
        return rows.stream().mapToInt(this::rowHeight).sum();
    }
}
