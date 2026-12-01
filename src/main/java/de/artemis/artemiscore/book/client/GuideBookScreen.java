package de.artemis.artemiscore.book.client;

import de.artemis.artemiscore.book.Book;
import de.artemis.artemiscore.book.BookCategory;
import de.artemis.artemiscore.book.BookEntry;
import de.artemis.artemiscore.book.page.BookPage;
import de.artemis.artemiscore.book.page.EmptyPage;
import de.artemis.artemiscore.book.page.ImagePage;
import de.artemis.artemiscore.book.page.LinkPage;
import de.artemis.artemiscore.book.page.RecipePage;
import de.artemis.artemiscore.book.page.RelationsPage;
import de.artemis.artemiscore.book.page.SpotlightPage;
import de.artemis.artemiscore.book.page.TextPage;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Renders a {@link Book}: a vanilla-book-styled screen with a Categories -> Entries -> Page
 * navigation, reusing vanilla's own book texture and page-turn widgets for a book-like feel
 * without inventing new assets. All Minecraft-version-sensitive rendering lives here; the data
 * model it reads (Book/BookCategory/BookEntry/BookPage) is plain data with no version-specific
 * API surface, so porting to a new Minecraft version should only ever mean touching this file.
 */
public final class GuideBookScreen extends Screen {
    private static final ResourceLocation BOOK_LOCATION = ResourceLocation.withDefaultNamespace("textures/gui/book.png");
    private static final int TEXT_WIDTH = 114;
    private static final int TEXT_HEIGHT = 128;
    private static final int IMAGE_SIZE = 192;

    private enum View { CATEGORIES, ENTRIES, PAGE }

    private final Book book;
    private View view = View.CATEGORIES;
    private BookCategory category;
    private BookEntry entry;
    private int pageIndex;

    private BookEntryListWidget listWidget;
    private PageButton forwardButton;
    private PageButton backButton;
    private Button navigateUpButton;

    private int cachedPageIndex = -1;
    private List<FormattedCharSequence> cachedLines = Collections.emptyList();
    private Component pageIndicator = CommonComponents.EMPTY;

    public GuideBookScreen(Book book) {
        super(Component.empty());
        this.book = book;
    }

    @Override
    protected void init() {
        int left = (this.width - IMAGE_SIZE) / 2;
        this.listWidget = new BookEntryListWidget(left + 36, 32, TEXT_WIDTH, TEXT_HEIGHT);
        this.forwardButton = this.addRenderableWidget(new PageButton(left + 116, 159, true, b -> pageForward(), true));
        this.backButton = this.addRenderableWidget(new PageButton(left + 43, 159, false, b -> pageBack(), true));
        this.navigateUpButton = this.addRenderableWidget(
                Button.builder(CommonComponents.GUI_BACK, b -> navigateUp()).bounds(left + 20, 159, 50, 14).build());
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose()).bounds(this.width / 2 - 100, 196, 200, 20).build());
        showCategories();
    }

    private void showCategories() {
        view = View.CATEGORIES;
        category = null;
        entry = null;
        listWidget.setRows(book.sortedCategories().stream()
                .map(c -> new BookEntryListWidget.Row(c.icon(), c.name(), () -> showEntries(c)))
                .toList());
        updateControlVisibility();
    }

    private void showEntries(BookCategory selected) {
        view = View.ENTRIES;
        category = selected;
        entry = null;
        listWidget.setRows(book.entriesIn(selected.id()).stream()
                .map(e -> new BookEntryListWidget.Row(e.icon(), e.name(), () -> showPage(e, 0)))
                .toList());
        updateControlVisibility();
    }

    private void showPage(BookEntry selected, int index) {
        view = View.PAGE;
        entry = selected;
        pageIndex = Mth.clamp(index, 0, selected.pages().size() - 1);
        cachedPageIndex = -1;
        updateControlVisibility();
    }

    private void showEntryById(ResourceLocation entryId) {
        BookEntry target = book.entries().get(entryId);
        if (target == null) {
            return;
        }
        BookCategory targetCategory = book.categories().get(target.category());
        if (targetCategory != null) {
            category = targetCategory;
        }
        showPage(target, 0);
    }

    private void pageForward() {
        if (view == View.PAGE && pageIndex < entry.pages().size() - 1) {
            pageIndex++;
            cachedPageIndex = -1;
            updateControlVisibility();
        }
    }

    private void pageBack() {
        if (view == View.PAGE && pageIndex > 0) {
            pageIndex--;
            cachedPageIndex = -1;
            updateControlVisibility();
        }
    }

    private void navigateUp() {
        switch (view) {
            case PAGE -> showEntries(category);
            case ENTRIES -> showCategories();
            case CATEGORIES -> onClose();
        }
    }

    private void updateControlVisibility() {
        boolean onPage = view == View.PAGE;
        forwardButton.visible = onPage && pageIndex < entry.pages().size() - 1;
        backButton.visible = onPage && pageIndex > 0;
        navigateUpButton.setMessage(view == View.CATEGORIES ? CommonComponents.GUI_CANCEL : CommonComponents.GUI_BACK);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderTransparentBackground(graphics);
        graphics.blit(BOOK_LOCATION, (this.width - IMAGE_SIZE) / 2, 2, 0, 0, IMAGE_SIZE, IMAGE_SIZE);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int left = (this.width - IMAGE_SIZE) / 2;

        switch (view) {
            case CATEGORIES -> {
                graphics.drawString(this.font, book.name(), left + 36, 18, 0x3F3F3F, false);
                listWidget.render(graphics, this.font, mouseX, mouseY);
            }
            case ENTRIES -> {
                graphics.drawString(this.font, category.name(), left + 36, 18, 0x3F3F3F, false);
                listWidget.render(graphics, this.font, mouseX, mouseY);
            }
            case PAGE -> renderPage(graphics, left, mouseX, mouseY);
        }
    }

    private void renderPage(GuiGraphics graphics, int left, int mouseX, int mouseY) {
        BookPage page = entry.pages().get(pageIndex);
        int textX = left + 36;
        int textY = 32;

        if (cachedPageIndex != pageIndex) {
            cachedLines = this.font.split(pageText(page), TEXT_WIDTH);
            pageIndicator = Component.translatable("book.pageIndicator", pageIndex + 1, entry.pages().size());
            cachedPageIndex = pageIndex;
        }
        graphics.drawString(this.font, pageIndicator, left + IMAGE_SIZE - 44 - this.font.width(pageIndicator), 18, 0x3F3F3F, false);

        if (page instanceof ImagePage imagePage) {
            renderImagePage(graphics, imagePage, textX, textY);
        } else if (page instanceof SpotlightPage spotlightPage) {
            renderSpotlightPage(graphics, spotlightPage, textX, textY);
        } else if (page instanceof RecipePage recipePage) {
            renderRecipePage(graphics, recipePage, textX, textY);
        } else if (page instanceof RelationsPage relationsPage) {
            renderRelationsPage(graphics, relationsPage, textX, textY);
        } else if (page instanceof EmptyPage) {
            // nothing to draw
        } else {
            renderLines(graphics, textX, textY, mouseX, mouseY);
        }
    }

    private Component pageText(BookPage page) {
        MutableComponent combined = Component.empty();
        page.title().ifPresent(title -> combined.append(title.copy().withStyle(net.minecraft.ChatFormatting.BOLD)).append("\n\n"));
        if (page instanceof TextPage textPage) {
            combined.append(textPage.text());
        } else if (page instanceof LinkPage linkPage) {
            linkPage.text().ifPresent(t -> combined.append(t).append("\n\n"));
            combined.append(linkPage.linkText().copy().withStyle(
                    Style.EMPTY.withUnderlined(true).withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, linkPage.url()))));
        }
        return combined;
    }

    private void renderLines(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
        int maxLines = Math.min(TEXT_HEIGHT / 9, cachedLines.size());
        for (int line = 0; line < maxLines; line++) {
            graphics.drawString(this.font, cachedLines.get(line), x, y + line * 9, 0, false);
        }
        Style hovered = getClickedStyleAt(mouseX, mouseY, x, y);
        if (hovered != null) {
            graphics.renderComponentHoverEffect(this.font, hovered, mouseX, mouseY);
        }
    }

    private void renderImagePage(GuiGraphics graphics, ImagePage page, int x, int y) {
        ResourceLocation image = page.images().get(0);
        graphics.blit(image, x, y, 0, 0, TEXT_WIDTH, 64, TEXT_WIDTH, 64);
        page.title().ifPresent(title -> graphics.drawString(this.font, title, x, y - 12, 0x3F3F3F, false));
        page.text().ifPresent(text -> {
            List<FormattedCharSequence> lines = this.font.split(text, TEXT_WIDTH);
            for (int i = 0; i < lines.size() && i * 9 < TEXT_HEIGHT - 70; i++) {
                graphics.drawString(this.font, lines.get(i), x, y + 70 + i * 9, 0, false);
            }
        });
    }

    private void renderSpotlightPage(GuiGraphics graphics, SpotlightPage page, int x, int y) {
        int centerX = x + TEXT_WIDTH / 2 - 8;
        page.title().ifPresent(title -> graphics.drawString(this.font, title, x, y, 0x3F3F3F, false));
        graphics.renderFakeItem(page.item().item(), centerX, y + 16);
        page.text().ifPresent(text -> {
            List<FormattedCharSequence> lines = this.font.split(text, TEXT_WIDTH);
            for (int i = 0; i < lines.size() && i * 9 < TEXT_HEIGHT - 40; i++) {
                graphics.drawString(this.font, lines.get(i), x, y + 40 + i * 9, 0, false);
            }
        });
    }

    private void renderRecipePage(GuiGraphics graphics, RecipePage page, int x, int y) {
        page.title().ifPresent(title -> graphics.drawString(this.font, title, x, y, 0x3F3F3F, false));
        int rowY = y + 16;
        renderRecipeRow(graphics, page.recipe(), x, rowY);
        int secondRowY = rowY + 20;
        page.recipe2().ifPresent(r -> renderRecipeRow(graphics, r, x, secondRowY));
    }

    private int renderRecipeRow(GuiGraphics graphics, ResourceLocation recipeId, int x, int y) {
        if (this.minecraft == null || this.minecraft.level == null) {
            graphics.drawString(this.font, Component.translatable("book.artemiscore.no_world"), x, y, 0x771111, false);
            return y;
        }
        Optional<RecipeHolder<?>> holder = this.minecraft.level.getRecipeManager().byKey(recipeId);
        if (holder.isEmpty()) {
            graphics.drawString(this.font, Component.translatable("book.artemiscore.unknown_recipe", recipeId.toString()), x, y, 0x771111, false);
            return y;
        }
        Recipe<?> recipe = holder.get().value();
        HolderLookup.Provider registries = this.minecraft.level.registryAccess();

        int ingredientX = x;
        for (var ingredient : recipe.getIngredients()) {
            var items = ingredient.getItems();
            if (items.length > 0) {
                graphics.renderFakeItem(items[0], ingredientX, y);
            }
            ingredientX += 18;
        }
        graphics.drawString(this.font, "->", ingredientX + 2, y + 4, 0x3F3F3F, false);
        graphics.renderFakeItem(recipe.getResultItem(registries), ingredientX + 20, y);
        return y;
    }

    private void renderRelationsPage(GuiGraphics graphics, RelationsPage page, int x, int y) {
        page.title().ifPresent(title -> graphics.drawString(this.font, title, x, y, 0x3F3F3F, false));
        List<BookEntryListWidget.Row> rows = page.entries().stream()
                .map(book.entries()::get)
                .filter(java.util.Objects::nonNull)
                .map(e -> new BookEntryListWidget.Row(e.icon(), e.name(), () -> showEntryById(e.id())))
                .toList();
        listWidget.setRows(rows);
        listWidget.render(graphics, this.font, 0, 0);
    }

    @Nullable
    private Style getClickedStyleAt(double mouseX, double mouseY, int textX, int textY) {
        if (cachedLines.isEmpty()) {
            return null;
        }
        int relX = Mth.floor(mouseX - textX);
        int relY = Mth.floor(mouseY - textY);
        if (relX < 0 || relY < 0 || relX > TEXT_WIDTH) {
            return null;
        }
        int maxLines = Math.min(TEXT_HEIGHT / 9, cachedLines.size());
        int line = relY / 9;
        if (line < 0 || line >= maxLines) {
            return null;
        }
        return this.minecraft.font.getSplitter().componentStyleAtWidth(cachedLines.get(line), relX);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (view == View.PAGE) {
            BookPage page = entry.pages().get(pageIndex);
            if (page instanceof RelationsPage) {
                if (listWidget.mouseClicked(mouseX, mouseY)) {
                    return true;
                }
            } else if (button == 0) {
                int left = (this.width - IMAGE_SIZE) / 2;
                Style style = getClickedStyleAt(mouseX, mouseY, left + 36, 32);
                if (style != null && this.handleComponentClicked(style)) {
                    return true;
                }
            }
        } else if (listWidget.mouseClicked(mouseX, mouseY)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (view != View.PAGE) {
            return listWidget.mouseScrolled(scrollY);
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
