package de.artemis.artemiscore.book.client;

import com.mojang.blaze3d.platform.InputConstants;
import de.artemis.artemiscore.book.Book;
import de.artemis.artemiscore.book.BookCategory;
import de.artemis.artemiscore.book.BookEntry;
import de.artemis.artemiscore.book.BookIcon;
import de.artemis.artemiscore.book.BookMacros;
import de.artemis.artemiscore.book.BookText;
import de.artemis.artemiscore.book.page.BookPage;
import de.artemis.artemiscore.book.page.EmptyPage;
import de.artemis.artemiscore.book.page.ImagePage;
import de.artemis.artemiscore.book.page.LinkPage;
import de.artemis.artemiscore.book.page.RecipePage;
import de.artemis.artemiscore.book.page.RelationsPage;
import de.artemis.artemiscore.book.page.SpotlightPage;
import de.artemis.artemiscore.book.page.TextPage;
import de.artemis.artemiscore.book.page.TradePage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.StringJoiner;
import org.jetbrains.annotations.Nullable;

import static de.artemis.artemiscore.book.client.BookTheme.Ink.*;

/**
 * Renders a {@link Book} as an open leather-bound book drawn from ArtemisCore's sprite atlas - a
 * Categories -> Entries -> Page navigation where every piece of content sits on either the left or
 * the right page, never across the spine. All Minecraft-version-sensitive rendering lives in this
 * package; the data model it reads (Book/BookCategory/BookEntry/BookPage) is plain data.
 */
public final class GuideBookScreen extends Screen {
    // Book geometry, in atlas pixels (1 atlas pixel = 1 GUI pixel). Mirrors the texture generator.
    private static final int BOOK_WIDTH = 400;
    private static final int BOOK_HEIGHT = 260;
    // The atlas's book region includes 12 transparent pixels below the cover.
    private static final int COVER_BOTTOM = 248;
    private static final int SPINE_X = 200;
    private static final int PAGE_LEFT = 12;
    private static final int PAGE_RIGHT = 388;
    private static final int PAGE_TOP = 11;
    private static final int PAGE_BOTTOM = 234;

    private static final int LEFT_TEXT_X = 24;
    private static final int RIGHT_TEXT_X = 212;
    private static final int TEXT_WIDTH = 164;
    private static final int HEAD_Y = 16;
    private static final int HEADER_RULE_TOP = 25;
    private static final int HEADER_RULE_BOTTOM = 30;
    private static final int CONTENT_TOP = 33;
    private static final int CONTENT_HEIGHT = 180;
    private static final int CATEGORIES_PER_PAGE = CONTENT_HEIGHT / BookEntryListWidget.ROW_HEIGHT_WITH_DESCRIPTION;
    private static final int BELOW_SEARCH = BookSearchBox.HEIGHT + 8;
    private static final int INDEX_ROWS_PER_PAGE = CONTENT_HEIGHT / BookEntryListWidget.COMPACT_ROW_HEIGHT;
    private static final int FOOTER_Y = 220;
    private static final int LINE_HEIGHT = 9;
    private static final int IMAGE_HEIGHT = 120;
    private static final int IMAGE_HEIGHT_WITH_TEXT = 96;
    private static final int SPOTLIGHT_HEIGHT = 60;
    private static final int RELATIONS_MIN_HEIGHT = 60;

    private static final int TAB_FIRST_Y = 26;
    private static final int TAB_SPACING = 22;
    private static final int TAB_ALLOWANCE = 16;

    private static final int SLOT_U = 408;
    private static final int SLOT_SIZE = BookRecipeArt.SLOT_SIZE;
    private static final int LARGE_SLOT_V = 136;
    private static final int LARGE_SLOT_SIZE = 36;
    private static final int ARROW_WIDTH = BookRecipeArt.ARROW_WIDTH;
    private static final int ARROW_HEIGHT = BookRecipeArt.ARROW_HEIGHT;
    private static final int RECIPE_TOP = 4;
    private static final int RECIPE_TITLE_HEIGHT = 14;
    private static final int RECIPE_DISPLAY_HEIGHT = CONTENT_HEIGHT - RECIPE_TOP - RECIPE_TITLE_HEIGHT - LINE_HEIGHT - 8;
    private static final int RECIPE_GAP = 10;
    private static final int TRADE_ROW_HEIGHT = 24;


    private static final long FLIP_DURATION_MS = 420;
    private static final int BOOKMARKS_PER_ROW = 14;
    private static final int BOOKMARK_CAPACITY = BOOKMARKS_PER_ROW * 2;
    private static final int BOOKMARK_SPACING = 24;
    private static final int BOOKMARK_COLOR_COUNT = 4;

    private static final Component SECRET_NAME = Component.translatableWithFallback("book.artemiscore.secret", "???");

    private enum View { CATEGORIES, ENTRIES, PAGE }

    private record LinkOrigin(View view, BookCategory category, BookEntry entry, int page, boolean fromContents) {}

    private final Book book;
    private final ArrayDeque<LinkOrigin> linkOrigins = new ArrayDeque<>();
    private BookTheme theme;
    private final List<BookCategory> sortedCategories;
    private final List<BookBookmarks.Bookmark> bookmarks;
    private final Map<BookBookmarks.Bookmark, BookmarkButton> bookmarkButtons = new LinkedHashMap<>();
    private final List<BookmarkButton> retiringBookmarkTabs = new ArrayList<>();
    private BookmarkButton leftPin;
    private BookmarkButton rightPin;
    private View view = View.CATEGORIES;
    private BookCategory category;
    private BookEntry entry;
    private int pageIndex;
    private int contentsPageIndex;
    private int searchPageIndex;
    private String searchQuery = "";
    private List<BookEntryListWidget.Row> searchResults = List.of();
    private boolean openedFromContents;
    private List<BookEntry> indexEntries = List.of();

    private BookEntryListWidget listWidget;
    private BookEntryListWidget leftContentsList;
    private BookSearchBox searchBox;
    private BookButton nextCorner;
    private BookButton prevCorner;
    private BookButton closeTab;
    private BookButton backTab;
    private BookButton homeTab;

    private List<PageColumn> columns = List.of();
    private final Map<Identifier, Optional<BookRecipeDisplays.Display>> recipeDisplays = new HashMap<>();
    private int recipeRevision = BookRecipeDisplays.revision();

    private record PageColumn(@Nullable BookPage page, int textOffset, List<FormattedCharSequence> lines,
                              @Nullable BookEntryListWidget relations, List<RecipePlacement> recipes) {
        private PageColumn(@Nullable BookPage page, int textOffset, List<FormattedCharSequence> lines,
                           @Nullable BookEntryListWidget relations) {
            this(page, textOffset, lines, relations, List.of());
        }
    }

    private record RecipePlacement(RecipePage source, Identifier id, int y, Optional<Component> heading) {}

    private boolean flipping;
    private boolean homeRequested;
    private long flipStartMs;
    private int flipDirection;
    private final BookPageTurn pageTurn = new BookPageTurn();
    @Nullable
    private Runnable flipDestination;

    public GuideBookScreen(Book book) {
        super(Component.empty());
        this.book = book;
        this.sortedCategories = book.sortedCategories();
        this.bookmarks = BookBookmarks.load(book.id());
    }

    private int left() {
        return (this.width - BOOK_WIDTH - TAB_ALLOWANCE) / 2;
    }

    private int top() {
        return (this.height - BOOK_HEIGHT) / 2;
    }

    @Override
    protected void init() {
        Runnable pendingTurn = flipDestination;
        flipDestination = null;
        flipping = false;
        pageTurn.close();
        retiringBookmarkTabs.clear();
        int left = left();
        int top = top();
        Identifier atlas = book.texture();
        theme = BookTheme.load(atlas);
        this.listWidget = new BookEntryListWidget(left + RIGHT_TEXT_X, top + CONTENT_TOP, TEXT_WIDTH, CONTENT_HEIGHT, theme);
        this.leftContentsList = new BookEntryListWidget(left + LEFT_TEXT_X, top + CONTENT_TOP, TEXT_WIDTH, CONTENT_HEIGHT, theme);
        Component searchLabel = Component.translatable("book.artemiscore.search");
        this.searchBox = this.addWidget(new BookSearchBox(font, left + LEFT_TEXT_X, top + CONTENT_TOP,
                TEXT_WIDTH, searchLabel, theme));
        searchBox.setValue(searchQuery);
        searchBox.setResponder(query -> {
            searchQuery = query;
            searchPageIndex = 0;
            showCategories();
        });

        int cornerY = top + PAGE_BOTTOM - BookButton.CORNER_SIZE;
        this.prevCorner = this.addWidget(BookButton.pageCorner(atlas, left + PAGE_LEFT, cornerY, false,
                Component.translatable("spectatorMenu.previous_page"), this::pageBack));
        this.nextCorner = this.addWidget(BookButton.pageCorner(atlas, left + PAGE_RIGHT - BookButton.CORNER_SIZE, cornerY, true,
                Component.translatable("spectatorMenu.next_page"), this::pageForward));

        // Tabs are drawn underneath the cover (see extractBackground), so they only take input here.
        int tabX = left + BOOK_WIDTH;
        this.closeTab = this.addWidget(BookButton.tab(atlas, tabX, top + TAB_FIRST_Y, BookButton.Tab.CLOSE,
                CommonComponents.GUI_DONE, this::onClose));
        this.homeTab = this.addWidget(BookButton.tab(atlas, tabX, top + TAB_FIRST_Y + TAB_SPACING, BookButton.Tab.HOME,
                Component.translatableWithFallback("book.artemiscore.contents", "Contents"),
                this::goHome));
        this.backTab = this.addWidget(BookButton.tab(atlas, tabX, top + TAB_FIRST_Y + TAB_SPACING * 2, BookButton.Tab.BACK,
                CommonComponents.GUI_BACK, this::navigateUp));

        leftPin = addWidget(new BookmarkButton(left + LEFT_TEXT_X + TEXT_WIDTH - BookmarkButton.PIN_SIZE,
                top + HEAD_Y - 2, theme, () -> toggleBookmark(0)));
        rightPin = addWidget(new BookmarkButton(left + RIGHT_TEXT_X,
                top + HEAD_Y - 2, theme, () -> toggleBookmark(1)));
        rebuildBookmarkTabs();

        switch (view) {
            case CATEGORIES -> showCategories();
            case ENTRIES -> showEntries(category);
            case PAGE -> showPage(entry, pageIndex);
        }
        if (pendingTurn != null) {
            pendingTurn.run();
        }
    }

    private void showCategories() {
        view = View.CATEGORIES;
        category = null;
        entry = null;
        if (isSearching()) {
            searchResults = findSearchResults();
            searchPageIndex = Math.min(searchPageIndex, Math.max(0, contentsPageCount() - 1));
        } else {
            indexEntries = sortedCategories.stream().filter(c -> BookUnlocks.isUnlocked(c.advancement()))
                    .flatMap(c -> book.entriesIn(c.id()).stream())
                    .sorted(Comparator.comparing(e -> BookUnlocks.isUnlocked(e.advancement())
                            ? BookText.plain(e.name()) : "", String.CASE_INSENSITIVE_ORDER))
                    .toList();
            contentsPageIndex = Math.min(contentsPageIndex, Math.max(0, contentsPageCount() - 1));
        }
        showContentsRows();
    }

    private void showContentsRows() {
        int leftPage = contentsIndex() * 2;
        showContentsColumn(leftContentsList, leftPage);
        showContentsColumn(listWidget, leftPage + 1);
        updateControlVisibility();
    }

    private void showContentsColumn(BookEntryListWidget list, int page) {
        int contentPage = page - 1;
        if (page == 0 || page >= contentsColumnCount()) {
            list.setRows(List.of());
        } else if (isSearching()) {
            int first = contentPage * CATEGORIES_PER_PAGE;
            int end = Math.min(first + CATEGORIES_PER_PAGE, searchResults.size());
            list.setRows(searchResults.subList(first, end));
        } else if (contentPage < categoryPageCount()) {
            int first = contentPage * CATEGORIES_PER_PAGE;
            int end = Math.min(first + CATEGORIES_PER_PAGE, sortedCategories.size());
            list.setRows(sortedCategories.subList(first, end).stream().map(this::categoryRow).toList());
        } else {
            int first = (contentPage - categoryPageCount()) * INDEX_ROWS_PER_PAGE;
            int end = Math.min(first + INDEX_ROWS_PER_PAGE, indexEntries.size());
            list.setRows(indexEntries.subList(first, end).stream().map(this::indexEntryRow).toList(), true);
        }
    }

    private boolean isSearching() {
        return !searchQuery.isBlank();
    }

    private int contentsIndex() {
        return isSearching() ? searchPageIndex : contentsPageIndex;
    }

    private boolean isContentsIntro() {
        return contentsIndex() == 0;
    }

    private int contentsPageCount() {
        return Mth.positiveCeilDiv(contentsColumnCount(), 2);
    }

    private int categoryPageCount() {
        return Mth.positiveCeilDiv(sortedCategories.size(), CATEGORIES_PER_PAGE);
    }

    private int contentsColumnCount() {
        return 1 + (isSearching() ? Math.max(1, Mth.positiveCeilDiv(searchResults.size(), CATEGORIES_PER_PAGE))
                : categoryPageCount() + Mth.positiveCeilDiv(indexEntries.size(), INDEX_ROWS_PER_PAGE));
    }

    private void drawContentsPageNumbers(GuiGraphicsExtractor graphics, int left, int top) {
        int first = contentsIndex() * 2 + 1;
        int count = contentsColumnCount();
        drawPageIndicator(graphics, first, count, left + LEFT_TEXT_X, top);
        if (first < count) {
            drawPageIndicator(graphics, first + 1, count, left + RIGHT_TEXT_X, top);
        }
    }

    private String contentsHeading(int page) {
        if (isSearching()) {
            return "book.artemiscore.search_results";
        }
        return page <= categoryPageCount() ? "book.artemiscore.contents" : "book.artemiscore.all_entries";
    }

    private BookEntryListWidget.Row indexEntryRow(BookEntry result) {
        return entryRow(result, () -> beginFlip(() -> {
            openedFromContents = true;
            showEntryById(result.id());
        }));
    }

    private List<BookEntryListWidget.Row> findSearchResults() {
        String[] terms = searchQuery.strip().toLowerCase(Locale.ROOT).split("\\s+");
        List<BookEntryListWidget.Row> results = new ArrayList<>();
        for (BookCategory candidate : sortedCategories) {
            if (!BookUnlocks.isUnlocked(candidate.advancement())) {
                continue;
            }
            if (matchesSearch(BookText.plain(candidate.name()) + " " + BookText.plain(candidate.description()), terms)) {
                results.add(categoryRow(candidate));
            }
            for (BookEntry candidateEntry : book.entriesIn(candidate.id())) {
                if (!BookUnlocks.isUnlocked(candidateEntry.advancement())) {
                    continue;
                }
                String title = BookText.plain(candidateEntry.name());
                if (matchesSearch(title, terms)) {
                    results.add(searchEntryRow(candidateEntry, candidate, null));
                    continue;
                }
                StringJoiner text = new StringJoiner(" ").add(title);
                BookPage matchedPage = null;
                for (BookPage page : candidateEntry.pages()) {
                    String pageContents = searchText(page);
                    text.add(pageContents);
                    if (matchesSearch(title + " " + pageContents, terms)) {
                        matchedPage = page;
                        break;
                    }
                }
                if (matchedPage != null || matchesSearch(text.toString(), terms)) {
                    results.add(searchEntryRow(candidateEntry, candidate, matchedPage));
                }
            }
        }
        return results;
    }

    private BookEntryListWidget.Row searchEntryRow(BookEntry result, BookCategory resultCategory,
                                                 @Nullable BookPage matchedPage) {
        return new BookEntryListWidget.Row(result.icon(), result.name(), Optional.of(resultCategory.name()), () -> beginFlip(() -> {
            openedFromContents = true;
            category = resultCategory;
            showPage(result, 0);
            if (matchedPage != null) {
                for (int i = 0; i < columns.size(); i++) {
                    PageColumn column = columns.get(i);
                    if (column != null && (column.page() == matchedPage
                            || column.recipes().stream().anyMatch(recipe -> recipe.source() == matchedPage))) {
                        pageIndex = i / 2;
                        updateControlVisibility();
                        break;
                    }
                }
            }
        }));
    }

    private static boolean matchesSearch(String text, String[] terms) {
        String normalized = text.toLowerCase(Locale.ROOT);
        for (String term : terms) {
            if (!normalized.contains(term)) {
                return false;
            }
        }
        return true;
    }

    private String searchText(BookPage page) {
        StringJoiner text = new StringJoiner(" ");
        page.title().ifPresent(title -> text.add(BookText.plain(title)));
        text.add(BookText.plain(pageText(page)));
        if (page instanceof SpotlightPage spotlight && !spotlight.item().item().isEmpty()) {
            text.add(BookText.plain(spotlight.item().item().getHoverName()));
        } else if (page instanceof RecipePage recipe) {
            addRecipeSearchText(text, recipe.recipe());
            recipe.recipe2().ifPresent(id -> addRecipeSearchText(text, id));
        } else if (page instanceof TradePage trade) {
            for (TradePage.Offer offer : trade.offers()) {
                text.add(BookText.plain(offer.cost().getHoverName()));
                offer.secondCost().ifPresent(stack -> text.add(BookText.plain(stack.getHoverName())));
                text.add(BookText.plain(offer.result().getHoverName()));
            }
        }
        return text.toString();
    }

    private void addRecipeSearchText(StringJoiner text, Identifier id) {
        text.add(id.getPath().replace('_', ' ').replace('/', ' '));
        if (minecraft == null || minecraft.level == null) {
            return;
        }
        BookRecipeDisplays.recipe(id).map(RecipeHolder::value).flatMap(BookRecipeDisplays::grid).ifPresent(grid -> {
            text.add(BookText.plain(grid.result().getHoverName()));
            for (List<ItemStack> options : grid.ingredients()) {
                for (ItemStack item : options) {
                    text.add(BookText.plain(item.getHoverName()));
                }
            }
        });
    }

    private BookEntryListWidget.Row categoryRow(BookCategory c) {
        boolean locked = !BookUnlocks.isUnlocked(c.advancement());
        if (locked && c.secret()) {
            return new BookEntryListWidget.Row(BookIcon.EMPTY, SECRET_NAME, Optional.empty(), true, true, Optional.empty(), () -> {
            });
        }
        Runnable onClick = () -> beginFlip(() -> showEntries(c));
        return new BookEntryListWidget.Row(c.icon(), c.name(), textOrEmpty(c.description()), locked, false, c.advancement(), onClick);
    }

    private void showEntries(BookCategory selected) {
        view = View.ENTRIES;
        openedFromContents = false;
        category = selected;
        entry = null;
        listWidget.setRows(book.entriesIn(selected.id()).stream().map(this::entryRow).toList(), true);
        updateControlVisibility();
    }

    private BookEntryListWidget.Row entryRow(BookEntry e) {
        return entryRow(e, () -> beginFlip(() -> showPage(e, 0)));
    }

    /** Shared by the entries list and relations pages, so a secret/locked entry can never leak its
     *  real name or be opened just because it was reached through a relations link instead of the
     *  category list. */
    private BookEntryListWidget.Row entryRow(BookEntry e, Runnable onClick) {
        boolean locked = !BookUnlocks.isUnlocked(e.advancement());
        if (locked && e.secret()) {
            return new BookEntryListWidget.Row(BookIcon.EMPTY, SECRET_NAME, Optional.empty(), true, true, Optional.empty(), () -> {
            });
        }
        return new BookEntryListWidget.Row(e.icon(), e.name(), Optional.empty(), locked, false, e.advancement(), onClick);
    }

    private static Optional<Component> textOrEmpty(Component component) {
        return component == null || BookText.plain(component).isEmpty() ? Optional.empty() : Optional.of(component);
    }

    private void showPage(BookEntry selected, int index) {
        view = View.PAGE;
        entry = selected;
        recipeDisplays.clear();
        columns = layoutEntry(selected);
        pageIndex = Mth.clamp(index, 0, spreadCount() - 1);
        updateControlVisibility();
    }

    private void showEntryById(Identifier entryId) {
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
        turnPage(1);
    }

    private void pageBack() {
        turnPage(-1);
    }

    private void turnPage(int direction) {
        if (flipping) {
            return;
        }
        if (view == View.CATEGORIES) {
            int next = contentsIndex() + direction;
            if (next >= 0 && next < contentsPageCount()) {
                beginFlip(direction, () -> {
                    if (isSearching()) {
                        searchPageIndex = next;
                    } else {
                        contentsPageIndex = next;
                    }
                    showContentsRows();
                });
            }
        } else if (view == View.PAGE && pageIndex + direction >= 0 && pageIndex + direction < spreadCount()) {
            beginFlip(direction, () -> pageIndex += direction);
        }
    }

    private void beginFlip(Runnable destination) {
        beginFlip(1, destination);
    }

    private void beginFlip(int direction, Runnable destination) {
        if (flipping) {
            return;
        }
        flipping = true;
        flipDirection = direction;
        flipDestination = destination;
        setFocused(null);
        updateControlVisibility();
        playPageTurnSound();
    }

    private void playPageTurnSound() {
        if (this.minecraft != null) {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
        }
    }

    private void navigateUp() {
        if (view == View.PAGE && !linkOrigins.isEmpty()) {
            beginFlip(-1, () -> {
                LinkOrigin origin = linkOrigins.pop();
                switch (origin.view()) {
                    case CATEGORIES -> showCategories();
                    case ENTRIES -> showEntries(origin.category());
                    case PAGE -> {
                        category = origin.category();
                        openedFromContents = origin.fromContents();
                        showPage(origin.entry(), origin.page());
                    }
                }
            });
            return;
        }
        switch (view) {
            case PAGE -> {
                if (category != null && !openedFromContents) {
                    beginFlip(-1, () -> showEntries(category));
                } else {
                    beginFlip(-1, this::showCategories);
                }
            }
            case ENTRIES -> beginFlip(-1, this::showCategories);
            case CATEGORIES -> onClose();
        }
    }

    private void goHome() {
        if (flipping) {
            homeRequested = true;
            return;
        }
        if (view == View.CATEGORIES && contentsPageIndex == 0 && searchQuery.isEmpty()) {
            setFocused(null);
            return;
        }
        beginFlip(-1, () -> {
            linkOrigins.clear();
            contentsPageIndex = 0;
            searchPageIndex = 0;
            if (searchQuery.isEmpty()) {
                showCategories();
            } else {
                searchBox.setValue("");
            }
        });
    }

    private void updateControlVisibility() {
        boolean onPage = view == View.PAGE;
        int index = onPage ? pageIndex : contentsIndex();
        int pageCount = switch (view) {
            case CATEGORIES -> contentsPageCount();
            case ENTRIES -> 0;
            case PAGE -> spreadCount();
        };
        nextCorner.visible = index + 1 < pageCount;
        prevCorner.visible = pageCount > 0 && index > 0;
        nextCorner.active = !flipping;
        prevCorner.active = !flipping;
        backTab.visible = view != View.CATEGORIES;
        backTab.active = !flipping;
        boolean showSearch = view == View.CATEGORIES && isContentsIntro();
        searchBox.active = showSearch && !flipping;
        searchBox.setVisible(showSearch);
        if (!showSearch && getFocused() == searchBox) {
            setFocused(null);
        }
        updatePin(leftPin, 0);
        updatePin(rightPin, 1);
        bookmarkButtons.values().forEach(tab -> tab.active = !flipping);
    }

    @Nullable
    private BookBookmarks.Bookmark currentBookmark(int side) {
        if (view != View.PAGE || entry == null) {
            return null;
        }
        int physicalPage = pageIndex * 2 + side;
        if (columnAt(physicalPage) == null) {
            PageColumn facing = side == 1 ? columnAt(physicalPage - 1) : null;
            if (facing == null || !facing.recipes().isEmpty()
                    || !(facing.page() instanceof RecipePage recipe) || recipe.recipe2().isEmpty()) {
                return null;
            }
        }
        return new BookBookmarks.Bookmark(entry.id().toString(), physicalPage);
    }

    private void updatePin(BookmarkButton button, int side) {
        BookBookmarks.Bookmark bookmark = currentBookmark(side);
        boolean pinned = bookmark != null && bookmarks.contains(bookmark);
        boolean available = BookBookmarks.firstEmptySlot(bookmarks, BOOKMARK_CAPACITY) >= 0;
        button.visible = bookmark != null && (pinned || available);
        button.active = button.visible && !flipping;
        if (button.visible) {
            button.setPinned(pinned, Component.translatable(
                    pinned ? "book.artemiscore.unpin_page" : "book.artemiscore.pin_page", bookmark.page() + 1));
        }
    }

    private void toggleBookmark(int side) {
        BookBookmarks.Bookmark bookmark = currentBookmark(side);
        if (bookmark == null) {
            return;
        }
        if (bookmarks.contains(bookmark)) {
            removeBookmark(bookmark);
            return;
        }
        if (!BookBookmarks.addToFirstEmptySlot(bookmarks, bookmark, BOOKMARK_CAPACITY)) {
            return;
        }
        saveBookmarks();
        rebuildBookmarkTabs();
        BookmarkButton added = bookmarkButtons.get(bookmark);
        if (added != null) {
            added.slideIn();
        }
        updateControlVisibility();
    }

    private void removeBookmark(BookBookmarks.Bookmark bookmark) {
        if (BookBookmarks.clearSlot(bookmarks, bookmark)) {
            BookmarkButton removed = bookmarkButtons.remove(bookmark);
            if (removed != null) {
                removeWidget(removed);
                removed.slideOut();
                retiringBookmarkTabs.add(removed);
            }
            saveBookmarks();
            updateControlVisibility();
        }
    }

    private void saveBookmarks() {
        if (!BookBookmarks.save(book.id(), bookmarks) && minecraft != null && minecraft.player != null) {
            minecraft.player.sendSystemMessage(Component.translatable("book.artemiscore.bookmarks_save_failed"));
        }
    }

    @Nullable
    private BookEntry bookmarkEntry(BookBookmarks.Bookmark bookmark) {
        return unlockedEntry(Identifier.tryParse(bookmark.entryId()));
    }

    @Nullable
    private BookEntry unlockedEntry(Identifier id) {
        BookEntry target = id == null ? null : book.entries().get(id);
        if (target == null || !BookUnlocks.isUnlocked(target.advancement())) {
            return null;
        }
        BookCategory targetCategory = book.categories().get(target.category());
        return targetCategory == null || BookUnlocks.isUnlocked(targetCategory.advancement()) ? target : null;
    }

    private void rebuildBookmarkTabs() {
        bookmarkButtons.values().forEach(this::removeWidget);
        Map<BookBookmarks.Bookmark, BookmarkButton> previousButtons = new HashMap<>(bookmarkButtons);
        bookmarkButtons.clear();
        int firstX = left() + (BOOK_WIDTH - BOOKMARKS_PER_ROW * BOOKMARK_SPACING) / 2;
        int tabHeight = Mth.clamp(top() + HEAD_Y - 1, BookmarkButton.MIN_TAB_HEIGHT, BookmarkButton.TAB_HEIGHT);
        int topY = Math.max(0, top() - tabHeight + 5);
        int bottomY = Math.min(height - tabHeight, top() + COVER_BOTTOM - 5);
        for (int i = 0; i < Math.min(BOOKMARK_CAPACITY, bookmarks.size()); i++) {
            BookBookmarks.Bookmark bookmark = bookmarks.get(i);
            if (bookmark == null) {
                continue;
            }
            BookEntry target = bookmarkEntry(bookmark);
            if (target == null) {
                continue;
            }
            boolean bottom = i >= BOOKMARKS_PER_ROW;
            int x = firstX + i % BOOKMARKS_PER_ROW * BOOKMARK_SPACING;
            Component label = Component.translatable("book.artemiscore.bookmark_tab", target.name(), bookmark.page() + 1);
            int color = Math.floorMod(target.id().hashCode(), BOOKMARK_COLOR_COUNT);
            long seed = ((long) target.id().hashCode() << 32) ^ (bookmark.page() * 0x9E3779B97F4A7C15L);
            BookmarkButton button = addWidget(new BookmarkButton(x, bottom ? bottomY : topY, tabHeight, theme, target.icon(), color,
                    bottom, seed, label, () -> openBookmark(bookmark), () -> removeBookmark(bookmark)));
            BookmarkButton previous = previousButtons.get(bookmark);
            if (previous != null) {
                button.continueSlideFrom(previous);
            }
            bookmarkButtons.put(bookmark, button);
        }
    }

    private void openBookmark(BookBookmarks.Bookmark bookmark) {
        BookEntry target = bookmarkEntry(bookmark);
        if (target == null || (view == View.PAGE && entry == target && pageIndex == bookmark.page() / 2)) {
            return;
        }
        int direction = view == View.PAGE && entry == target && bookmark.page() / 2 < pageIndex ? -1 : 1;
        beginFlip(direction, () -> {
            linkOrigins.clear();
            openedFromContents = false;
            category = book.categories().get(target.category());
            showPage(target, bookmark.page() / 2);
        });
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        this.extractTransparentBackground(graphics);
        closeTab.extractRenderState(graphics, mouseX, mouseY, partialTick);
        backTab.extractRenderState(graphics, mouseX, mouseY, partialTick);
        homeTab.extractRenderState(graphics, mouseX, mouseY, partialTick);
        renderBookmarkTabs(graphics, mouseX, mouseY, partialTick, true);
        drawBookAtlas(graphics, left(), top());
        renderBookmarkTabs(graphics, mouseX, mouseY, partialTick, false);
    }

    private void renderBookmarkTabs(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, boolean behindCover) {
        for (BookmarkButton tab : retiringBookmarkTabs) {
            renderBookmarkTab(graphics, tab, -1, -1, partialTick, behindCover);
        }
        for (BookmarkButton tab : bookmarkButtons.values()) {
            renderBookmarkTab(graphics, tab, mouseX, mouseY, partialTick, behindCover);
        }
    }

    private void renderBookmarkTab(GuiGraphicsExtractor graphics, BookmarkButton tab, int mouseX, int mouseY, float partialTick,
                                   boolean behindCover) {
        int coverTop = top();
        int coverBottom = coverTop + COVER_BOTTOM;
        boolean bottom = tab.getY() >= coverBottom - 5;
        boolean canHangOutside = tab.getY() + tab.getHeight() <= coverTop + 5 || bottom;
        if (behindCover != canHangOutside) {
            return;
        }
        if (behindCover) {
            graphics.enableScissor(0, bottom ? coverBottom : 0, width, bottom ? height : coverTop);
        }
        try {
            tab.extractRenderState(graphics, mouseX, mouseY, partialTick);
        } finally {
            if (behindCover) {
                graphics.disableScissor();
            }
        }
    }

    private void drawBookAtlas(GuiGraphicsExtractor graphics, int left, int top) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, book.texture(), left, top, 0, 0, BOOK_WIDTH, BOOK_HEIGHT, BookButton.ATLAS_SIZE, BookButton.ATLAS_SIZE);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (homeRequested && !flipping) {
            homeRequested = false;
            goHome();
        }
        retiringBookmarkTabs.removeIf(BookmarkButton::finishedSlidingOut);
        int left = left();
        int top = top();
        if (flipDestination != null) {
            Runnable destination = flipDestination;
            flipDestination = null;
            java.util.function.Consumer<GuiGraphicsExtractor> drawSpread = capture -> {
                drawBookAtlas(capture, left, top);
                drawBookContent(capture, left, top, -1, -1, partialTick, false);
            };
            pageTurn.capture(drawSpread, capture -> {
                destination.run();
                updateControlVisibility();
                drawSpread.accept(capture);
            });
            flipStartMs = Util.getMillis();
        }
        long elapsed = Util.getMillis() - flipStartMs;
        if (flipping && elapsed >= FLIP_DURATION_MS) {
            flipping = false;
            updateControlVisibility();
        }
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        if (flipping) {
            pageTurn.draw(graphics, left + SPINE_X, top + PAGE_TOP, top + PAGE_BOTTOM, SPINE_X - PAGE_LEFT,
                    flipDirection, elapsed / (float) FLIP_DURATION_MS);
        } else {
            drawBookContent(graphics, left, top, mouseX, mouseY, partialTick, true);
        }
    }

    private void drawBookContent(GuiGraphicsExtractor graphics, int left, int top, int mouseX, int mouseY, float partialTick,
                                 boolean interactive) {
        switch (view) {
            case CATEGORIES -> {
                boolean intro = isContentsIntro();
                int leftPage = contentsIndex() * 2;
                if (intro && (book.centeredTitle() || book.centerTitleOnFirstPage())) {
                    drawCenteredPageTitle(graphics, book.name(), left + LEFT_TEXT_X, top + HEAD_Y);
                } else {
                    drawLeftHead(graphics, intro ? book.name() : Component.translatable(contentsHeading(leftPage)), left, top);
                }
                int rightPage = leftPage + 1;
                if (rightPage < contentsColumnCount() && (intro || !contentsHeading(leftPage).equals(contentsHeading(rightPage)))) {
                    drawRightHead(graphics, Component.translatable(contentsHeading(rightPage)), left, top, theme.color(HEADING));
                } else {
                    coverHeaderRule(graphics, left + RIGHT_TEXT_X, top);
                }
                if (intro) {
                    searchBox.extractRenderState(graphics, mouseX, mouseY, partialTick);
                    drawWrappedWithLinks(graphics, book.landingText(), left + LEFT_TEXT_X,
                            top + CONTENT_TOP + BELOW_SEARCH, mouseX, mouseY, interactive);
                } else {
                    leftContentsList.render(graphics, font, mouseX, mouseY);
                }
                listWidget.render(graphics, this.font, mouseX, mouseY);
                if (isSearching() && searchResults.isEmpty()) {
                    drawWrapped(graphics, Component.translatable("book.artemiscore.search_empty"),
                            left + RIGHT_TEXT_X, top + CONTENT_TOP, theme.color(BODY));
                }
                drawContentsPageNumbers(graphics, left, top);
            }
            case ENTRIES -> {
                if (category.centeredTitle()) {
                    drawCenteredPageTitle(graphics, category.name(), left + LEFT_TEXT_X, top + HEAD_Y);
                } else {
                    drawLeftHead(graphics, category.name(), left, top);
                }
                drawRightHead(graphics, book.name(), left, top, theme.color(MUTED));
                drawWrappedWithLinks(graphics, category.description(), left + LEFT_TEXT_X, top + CONTENT_TOP, mouseX, mouseY, interactive);
                listWidget.render(graphics, this.font, mouseX, mouseY);
            }
            case PAGE -> {
                drawPageContent(graphics, left, top, mouseX, mouseY, pageIndex, interactive);
                leftPin.extractRenderState(graphics, mouseX, mouseY, partialTick);
                rightPin.extractRenderState(graphics, mouseX, mouseY, partialTick);
            }
        }
        prevCorner.extractRenderState(graphics, mouseX, mouseY, partialTick);
        nextCorner.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    private void drawLeftHead(GuiGraphicsExtractor graphics, Component text, int left, int top) {
        int width = view == View.PAGE && leftPin.visible ? TEXT_WIDTH - BookmarkButton.PIN_SIZE - 4 : TEXT_WIDTH;
        BookTheme.drawText(graphics, this.font, BookEntryListWidget.fit(this.font, text, width),
                left + LEFT_TEXT_X, top + HEAD_Y, theme.color(HEADING));
    }

    private void drawPageIndicator(GuiGraphicsExtractor graphics, int page, int count, int pageX, int top) {
        Component text = Component.translatable("book.artemiscore.page_count", page, count);
        int x = pageX + (TEXT_WIDTH - font.width(text)) / 2;
        BookTheme.drawText(graphics, font, text, x, top + FOOTER_Y, theme.color(MUTED));
    }

    /** The header rule under the title is baked into the page background art, not drawn per-frame,
     *  so a genuinely column-less side (no title, no content) needs this painted over it instead -
     *  otherwise the ornament shows up floating above a completely blank half-page. */
    private void coverHeaderRule(GuiGraphicsExtractor graphics, int pageX, int top) {
        graphics.fill(pageX, top + HEADER_RULE_TOP, pageX + TEXT_WIDTH, top + HEADER_RULE_BOTTOM, theme.color(PAGE_BG));
    }

    private void drawRightHead(GuiGraphicsExtractor graphics, Component text, int left, int top, int color) {
        int width = view == View.PAGE && rightPin.visible ? TEXT_WIDTH - BookmarkButton.PIN_SIZE - 4 : TEXT_WIDTH;
        Component fitted = BookEntryListWidget.fit(this.font, text, width);
        BookTheme.drawText(graphics, this.font, fitted, left + RIGHT_TEXT_X + TEXT_WIDTH - this.font.width(fitted), top + HEAD_Y, color);
    }

    /** Wraps {@code text} to one page's width, clipped to that page's content area; returns the y below the last line. */
    private int drawWrapped(GuiGraphicsExtractor graphics, @Nullable Component text, int x, int y, int color) {
        if (text == null) {
            return y;
        }
        int bottom = top() + CONTENT_TOP + CONTENT_HEIGHT;
        for (FormattedCharSequence line : this.font.split(BookText.formatLegacyCodes(text), TEXT_WIDTH)) {
            if (y + LINE_HEIGHT > bottom) {
                break;
            }
            BookTheme.drawText(graphics, this.font, line, x, y, color);
            y += LINE_HEIGHT;
        }
        return y;
    }

    private void drawWrappedWithLinks(GuiGraphicsExtractor graphics, Component text, int x, int y,
                                      int mouseX, int mouseY, boolean interactive) {
        drawWrapped(graphics, text, x, y, theme.color(BODY));
        if (interactive) {
            renderTextHover(graphics, wrappedStyleAtMouse(text, x, y, mouseX, mouseY), mouseX, mouseY);
        }
    }

    @Nullable
    private Style wrappedStyleAtMouse(Component text, int x, int y, double mouseX, double mouseY) {
        if (mouseX < x || mouseX >= x + TEXT_WIDTH || mouseY < y
                || y + (Mth.floor((mouseY - y) / LINE_HEIGHT) + 1) * LINE_HEIGHT > top() + CONTENT_TOP + CONTENT_HEIGHT) {
            return null;
        }
        return styleAtMouse(font.split(BookText.formatLegacyCodes(text), TEXT_WIDTH), 1, x, y, mouseX, mouseY);
    }

    private int spreadCount() {
        return Math.max(1, Mth.positiveCeilDiv(columns.size(), 2));
    }

    private List<PageColumn> layoutEntry(BookEntry selected) {
        List<PageColumn> result = new ArrayList<>();
        List<RecipePage> recipeRun = new ArrayList<>();
        float scale = selected.textScale();
        int wrapWidth = Math.max(1, Mth.floor(TEXT_WIDTH / scale));
        for (BookPage page : selected.pages()) {
            if (page instanceof RecipePage recipe && recipe.text().filter(text -> !BookText.plain(text).isBlank()).isEmpty()) {
                recipeRun.add(recipe);
                continue;
            }
            packRecipes(result, recipeRun);
            recipeRun.clear();
            if (page instanceof EmptyPage empty && !empty.drawFiller()) {
                result.add(null);
                continue;
            }
            if (page instanceof RecipePage recipe && recipe.recipe2().isPresent()) {
                // Keep paired recipes together on facing pages.
                if (result.size() % 2 != 0) {
                    result.add(null);
                }
                result.add(new PageColumn(page, 0, List.of(), null));
                result.add(null);
                continue;
            }

            Component text = pageText(page);
            List<FormattedCharSequence> lines = font.split(BookText.formatLegacyCodes(text), wrapWidth);
            int offset = switch (page) {
                case SpotlightPage ignored -> SPOTLIGHT_HEIGHT;
                case ImagePage image when !image.images().isEmpty() -> imageHeight(image) + 8;
                case RecipePage recipe -> RECIPE_TOP + recipeHeight(recipe.recipe()) + 8;
                case TradePage trade -> trade.offers().size() * TRADE_ROW_HEIGHT;
                default -> 0;
            };
            boolean hasRelations = page instanceof RelationsPage;
            int start = 0;
            boolean first = true;
            do {
                int textOffset = first ? offset : 0;
                int available = CONTENT_HEIGHT - textOffset;
                int end = Math.min(lines.size(), start + Math.max(1, Mth.floor(available / (LINE_HEIGHT * scale))));
                BookEntryListWidget relations = null;
                if (page instanceof RelationsPage related && hasRelations) {
                    int withList = Math.max(0, Mth.floor((available - RELATIONS_MIN_HEIGHT) / (LINE_HEIGHT * scale)));
                    if (lines.size() - start <= withList) {
                        relations = new BookEntryListWidget(0, 0, TEXT_WIDTH, RELATIONS_MIN_HEIGHT, theme);
                        relations.setRows(related.entries().stream().map(book.entries()::get)
                                .filter(java.util.Objects::nonNull).map(this::relatedEntryRow).toList());
                        hasRelations = false;
                    }
                }
                result.add(new PageColumn(first ? page : null, textOffset, lines.subList(start, end), relations));
                start = end;
                first = false;
            } while (start < lines.size() || hasRelations);
        }
        packRecipes(result, recipeRun);
        return result;
    }

    private void packRecipes(List<PageColumn> result, List<RecipePage> pages) {
        List<RecipePlacement> recipes = new ArrayList<>();
        Optional<Component> previousHeading = Optional.empty();
        int bottom = 0;
        for (RecipePage page : pages) {
            List<Identifier> ids = page.recipe2().map(second -> List.of(page.recipe(), second))
                    .orElseGet(() -> List.of(page.recipe()));
            for (Identifier id : ids) {
                int height = recipeHeight(id);
                Optional<Component> heading = page.title().equals(previousHeading) ? Optional.empty() : page.title();
                int y = bottom + RECIPE_GAP + (heading.isPresent() ? RECIPE_TITLE_HEIGHT : 0);
                if (!recipes.isEmpty() && y + height > CONTENT_HEIGHT) {
                    result.add(recipeColumn(recipes));
                    recipes.clear();
                }
                if (recipes.isEmpty()) {
                    y = RECIPE_TOP;
                    heading = Optional.empty();
                }
                recipes.add(new RecipePlacement(page, id, y, heading));
                bottom = y + height;
                previousHeading = page.title();
            }
        }
        if (!recipes.isEmpty()) {
            result.add(recipeColumn(recipes));
        }
    }

    private static PageColumn recipeColumn(List<RecipePlacement> recipes) {
        return new PageColumn(recipes.getFirst().source(), 0, List.of(), null, List.copyOf(recipes));
    }

    private BookEntryListWidget.Row relatedEntryRow(BookEntry related) {
        return entryRow(related, () -> beginFlip(() -> showEntryById(related.id())));
    }

    @Nullable
    private PageColumn columnAt(int index) {
        return index < columns.size() ? columns.get(index) : null;
    }

    private void drawPageContent(GuiGraphicsExtractor graphics, int left, int top, int mouseX, int mouseY,
                                 int pageIdx, boolean interactive) {
        PageColumn leftColumn = columnAt(pageIdx * 2);
        PageColumn rightColumn = columnAt(pageIdx * 2 + 1);
        int leftX = left + LEFT_TEXT_X;
        int rightX = left + RIGHT_TEXT_X;
        int y = top + CONTENT_TOP;
        int leftPageNumber = pageIdx * 2 + 1;
        int pageCount = columns.size();
        // A paired recipe page leaves its right PageColumn null (the pair is drawn together below
        // from the left column's data alone), but still has real content on the right - unlike a
        // genuinely blank trailing right page, which shouldn't get a number or count towards the total.
        boolean pairedRecipe = leftColumn != null && leftColumn.recipes().isEmpty()
                && leftColumn.page() instanceof RecipePage pairedCheck && pairedCheck.recipe2().isPresent();
        if (leftColumn != null) {
            drawPageIndicator(graphics, leftPageNumber, pageCount, leftX, top);
        } else {
            coverHeaderRule(graphics, leftX, top);
        }
        if (rightColumn != null || pairedRecipe) {
            drawPageIndicator(graphics, leftPageNumber + 1, pageCount, rightX, top);
        } else {
            coverHeaderRule(graphics, rightX, top);
        }

        if (pairedRecipe) {
            RecipePage recipe = (RecipePage) leftColumn.page();
            drawLeftHead(graphics, recipe.title().orElse(entry.name()), left, top);
            drawRightHead(graphics, category != null ? category.name() : book.name(), left, top, theme.color(MUTED));
            renderRecipe(graphics, recipe.recipe(), leftX, y + RECIPE_TOP, mouseX, mouseY, interactive);
            renderRecipe(graphics, recipe.recipe2().get(), rightX, y + RECIPE_TOP, mouseX, mouseY, interactive);
            recipe.text().ifPresent(text -> drawWrappedWithLinks(graphics, text, leftX,
                    pairedRecipeTextY(recipe), mouseX, mouseY, interactive));
            return;
        }
        if (leftColumn != null) {
            Component title = leftColumn.page() == null ? entry.name() : leftColumn.page().title().orElse(entry.name());
            drawLeftHead(graphics, title, left, top);
            drawColumn(graphics, leftColumn, leftX, y, mouseX, mouseY, interactive);
        }
        if (rightColumn != null) {
            if (rightColumn.page() != null) {
                drawRightHead(graphics, rightColumn.page().title().orElse(entry.name()), left, top, theme.color(HEADING));
            }
            drawColumn(graphics, rightColumn, rightX, y, mouseX, mouseY, interactive);
        }
    }

    private int pairedRecipeTextY(RecipePage recipe) {
        return top() + CONTENT_TOP + RECIPE_TOP + recipeHeight(recipe.recipe()) + 10;
    }

    private Component pageText(BookPage page) {
        return switch (page) {
            case TextPage text -> text.text();
            case ImagePage image -> image.text().orElse(CommonComponents.EMPTY);
            case SpotlightPage spotlight -> spotlight.text().orElse(CommonComponents.EMPTY);
            case RecipePage recipe -> recipe.text().orElse(CommonComponents.EMPTY);
            case TradePage trade -> trade.text().orElse(CommonComponents.EMPTY);
            case RelationsPage relations -> relations.text().orElse(CommonComponents.EMPTY);
            case LinkPage link -> {
                MutableComponent combined = Component.empty();
                link.text().ifPresent(t -> combined.append(t).append("\n\n"));
                yield combined.append(link.linkText().copy().withStyle(Style.EMPTY.withUnderlined(true)
                        .withClickEvent(new ClickEvent.OpenUrl(java.net.URI.create(link.url())))));
            }
            default -> CommonComponents.EMPTY;
        };
    }

    private void drawColumn(GuiGraphicsExtractor graphics, PageColumn column, int x, int y, int mouseX, int mouseY,
                            boolean interactive) {
        if (!column.recipes().isEmpty()) {
            for (RecipePlacement recipe : column.recipes()) {
                int recipeY = y + recipe.y();
                recipe.heading().ifPresent(heading -> BookTheme.drawText(graphics, font,
                        BookEntryListWidget.fit(font, heading, TEXT_WIDTH), x, recipeY - RECIPE_TITLE_HEIGHT,
                        theme.color(MUTED)));
                renderRecipe(graphics, recipe.id(), x, recipeY, mouseX, mouseY, interactive);
            }
            return;
        }
        if (column.page() instanceof ImagePage image && !image.images().isEmpty()) {
            renderImagePage(graphics, image, x, y);
        } else if (column.page() instanceof SpotlightPage spotlight) {
            renderSpotlightPage(graphics, spotlight, x, y);
        } else if (column.page() instanceof RecipePage recipe) {
            renderRecipe(graphics, recipe.recipe(), x, y + RECIPE_TOP, mouseX, mouseY, interactive);
        } else if (column.page() instanceof TradePage trade) {
            renderTrades(graphics, trade, x, y, mouseX, mouseY, interactive);
        }
        int textY = y + column.textOffset();
        drawLines(graphics, column.lines(), x, textY, entry.textScale());
        if (interactive) {
            renderTextHover(graphics, styleAtMouse(column.lines(), entry.textScale(), x, textY, mouseX, mouseY), mouseX, mouseY);
        }
        if (column.relations() != null) {
            int textHeight = Mth.ceil(column.lines().size() * LINE_HEIGHT * entry.textScale());
            column.relations().setBounds(x, textY + textHeight, TEXT_WIDTH,
                    CONTENT_HEIGHT - column.textOffset() - textHeight);
            column.relations().render(graphics, font, mouseX, mouseY);
        }
    }

    private void drawLines(GuiGraphicsExtractor graphics, List<FormattedCharSequence> lines, int x, int y, float scale) {
        if (lines.isEmpty()) {
            return;
        }
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale, scale);
        for (int line = 0; line < lines.size(); line++) {
            BookTheme.drawText(graphics, this.font, lines.get(line), 0, line * LINE_HEIGHT, theme.color(BODY));
        }
        graphics.pose().popMatrix();
    }

    @Nullable
    private Style styleAtMouse(List<FormattedCharSequence> lines, float scale, int x, int y, double mouseX, double mouseY) {
        double relX = (mouseX - x) / scale;
        double relY = (mouseY - y) / scale;
        if (relX < 0 || relY < 0 || relX >= TEXT_WIDTH / scale) {
            return null;
        }
        int line = Mth.floor(relY / LINE_HEIGHT);
        return line < lines.size()
                ? styleAtWidth(lines.get(line), Mth.floor(relX))
                : null;
    }

    private static int imageHeight(ImagePage page) {
        return page.text().isPresent() ? IMAGE_HEIGHT_WITH_TEXT : IMAGE_HEIGHT;
    }

    private void renderImagePage(GuiGraphicsExtractor graphics, ImagePage page, int leftX, int y) {
        List<Identifier> images = page.images();
        int gap = 4;
        int imageHeight = imageHeight(page);
        int imageWidth = (TEXT_WIDTH - gap * (images.size() - 1)) / images.size();
        for (int i = 0; i < images.size(); i++) {
            int imgX = leftX + i * (imageWidth + gap);
            if (page.border()) {
                theme.draw(graphics, BookTheme.Sprite.IMAGE_FRAME, imgX - 1, y - 1, imageWidth + 2, imageHeight + 2);
            }
            // Each image keeps its own aspect ratio inside this cell instead of being stretched to fill it.
            BookTextures.blitContained(graphics, images.get(i), imgX, y, imageWidth, imageHeight);
        }
    }

    private void renderSpotlightPage(GuiGraphicsExtractor graphics, SpotlightPage page, int leftX, int y) {
        BookIcon icon = page.item();
        int centerX = leftX + TEXT_WIDTH / 2;
        int slotX = centerX - LARGE_SLOT_SIZE / 2;
        int slotY = y + 2;
        blitAtlas(graphics, slotX, slotY, SLOT_U, LARGE_SLOT_V, LARGE_SLOT_SIZE, LARGE_SLOT_SIZE);
        if (icon.isTexture()) {
            BookTextures.blitIcon(graphics, icon.texture(), slotX + 2, slotY + 2, 32);
        } else {
            graphics.pose().pushMatrix();
            graphics.pose().translate(slotX + 2, slotY + 2);
            graphics.pose().scale(2f, 2f);
            BookItemRenderer.render(graphics, icon.item(), 0, 0, theme.color(ITEM_SHADOW));
            graphics.pose().popMatrix();

            Component name = BookEntryListWidget.fit(this.font, icon.item().getHoverName(), TEXT_WIDTH);
            BookTheme.drawText(graphics, this.font, name, centerX - this.font.width(name) / 2, slotY + LARGE_SLOT_SIZE + 8, theme.color(HEADING));
        }
    }

    private int recipeHeight(Identifier id) {
        Optional<BookRecipeDisplays.Display> display = recipeDisplay(id);
        if (display.isPresent()) {
            return RECIPE_TITLE_HEIGHT + display.get().height(TEXT_WIDTH, RECIPE_DISPLAY_HEIGHT);
        }
        if (minecraft == null || minecraft.level == null) {
            return LINE_HEIGHT * 3;
        }
        return BookRecipeDisplays.recipe(id).map(RecipeHolder::value).flatMap(BookRecipeDisplays::grid)
                .map(grid -> RECIPE_TITLE_HEIGHT + recipeGridRows(grid) * SLOT_SIZE).orElse(LINE_HEIGHT * 3);
    }

    private Optional<BookRecipeDisplays.Display> recipeDisplay(Identifier id) {
        return recipeDisplays.computeIfAbsent(id, key -> BookRecipeDisplays.find(key, theme.atlas()));
    }

    @Override
    public void tick() {
        super.tick();
        if (!flipping && recipeRevision != BookRecipeDisplays.revision()) {
            recipeRevision = BookRecipeDisplays.revision();
            switch (view) {
                case PAGE -> showPage(entry, pageIndex);
                case CATEGORIES -> showContentsRows();
                case ENTRIES -> { }
            }
        }
        if (view == View.PAGE && !flipping) {
            recipeDisplays.values().forEach(display -> display.ifPresent(BookRecipeDisplays.Display::tick));
        }
    }

    private void renderTrades(GuiGraphicsExtractor graphics, TradePage page, int x, int y, int mouseX, int mouseY,
                              boolean interactive) {
        ItemStack hovered = ItemStack.EMPTY;
        int center = x + TEXT_WIDTH / 2;
        for (TradePage.Offer offer : page.offers()) {
            boolean twoCosts = offer.secondCost().isPresent();
            int costCenter = twoCosts ? x + 24 : center - 43;
            int arrowCenter = twoCosts ? x + 108 : center;
            int resultCenter = twoCosts ? x + 137 : center + 43;
            // Not a label width anymore (names show in a tooltip on hover, not printed) - just how
            // far either side of each slot's centre still counts as hovering that slot.
            int hitWidth = twoCosts ? 46 : 74;

            renderTradeStack(graphics, offer.cost(), costCenter, y);
            if (twoCosts) {
                renderTradeStack(graphics, offer.secondCost().get(), x + 78, y);
                theme.draw(graphics, BookTheme.Sprite.PLUS, x + 49, y + 8);
            }
            BookRecipeArt.arrow(graphics, book.texture(), arrowCenter - ARROW_WIDTH / 2, y + (SLOT_SIZE - ARROW_HEIGHT) / 2);
            renderTradeStack(graphics, offer.result(), resultCenter, y);

            if (interactive && mouseY >= y && mouseY < y + TRADE_ROW_HEIGHT - 2) {
                if (Math.abs(mouseX - costCenter) < hitWidth / 2) {
                    hovered = offer.cost();
                } else if (twoCosts && Math.abs(mouseX - (x + 78)) < hitWidth / 2) {
                    hovered = offer.secondCost().get();
                } else if (Math.abs(mouseX - resultCenter) < hitWidth / 2) {
                    hovered = offer.result();
                }
            }
            y += TRADE_ROW_HEIGHT;
        }
        if (!hovered.isEmpty()) {
            graphics.setTooltipForNextFrame(font, hovered, mouseX, mouseY);
        }
    }

    private void renderTradeStack(GuiGraphicsExtractor graphics, ItemStack stack, int center, int y) {
        int slotX = center - SLOT_SIZE / 2;
        BookRecipeArt.slot(graphics, book.texture(), slotX, y, SLOT_SIZE);
        BookItemRenderer.render(graphics, stack, slotX + 2, y + 2, theme.color(ITEM_SHADOW));
        graphics.itemDecorations(font, stack, slotX + 2, y + 2);
    }

    private static int recipeGridRows(BookRecipeDisplays.Grid grid) {
        return Math.max(1, Mth.positiveCeilDiv(grid.ingredients().size(), grid.columns()));
    }

    /** Draws a recipe centred on the page starting at {@code pageX}; returns the y below it. */
    private int renderRecipe(GuiGraphicsExtractor graphics, Identifier recipeId, int pageX, int y,
                             int mouseX, int mouseY, boolean interactive) {
        Optional<BookRecipeDisplays.Display> preview = recipeDisplay(recipeId);
        if (preview.isPresent()) {
            BookRecipeDisplays.Display display = preview.get();
            drawCenteredPageTitle(graphics, display.title(), pageX, y);
            int displayY = y + RECIPE_TITLE_HEIGHT;
            display.draw(graphics, pageX, displayY, TEXT_WIDTH, RECIPE_DISPLAY_HEIGHT, mouseX, mouseY, interactive);
            return displayY + display.height(TEXT_WIDTH, RECIPE_DISPLAY_HEIGHT);
        }
        if (this.minecraft == null || this.minecraft.level == null) {
            return drawWrapped(graphics, Component.translatable("book.artemiscore.no_world"), pageX, y, theme.color(ERROR));
        }
        var holder = BookRecipeDisplays.recipe(recipeId).map(RecipeHolder::value).flatMap(BookRecipeDisplays::grid);
        if (holder.isEmpty()) {
            return drawWrapped(graphics, Component.translatable("book.artemiscore.unknown_recipe", recipeId.toString()), pageX, y, theme.color(ERROR));
        }
        var grid = holder.get();
        ItemStack result = grid.result();

        drawCenteredPageTitle(graphics, result.getHoverName(), pageX, y);
        y += RECIPE_TITLE_HEIGHT;

        List<List<ItemStack>> ingredients = grid.ingredients();
        int columns = grid.columns();
        int rows = recipeGridRows(grid);
        int gridWidth = columns * SLOT_SIZE;
        int gridHeight = rows * SLOT_SIZE;
        int totalWidth = gridWidth + 6 + ARROW_WIDTH + 6 + SLOT_SIZE;
        int gridX = pageX + (TEXT_WIDTH - totalWidth) / 2;

        long cycle = Util.getMillis() / 1000;
        ItemStack hovered = ItemStack.EMPTY;
        for (int i = 0; i < ingredients.size(); i++) {
            int slotX = gridX + (i % columns) * SLOT_SIZE;
            int slotY = y + (i / columns) * SLOT_SIZE;
            BookRecipeArt.slot(graphics, book.texture(), slotX, slotY, SLOT_SIZE);
            List<ItemStack> options = ingredients.get(i);
            if (!options.isEmpty()) {
                ItemStack shown = options.get((int) (cycle % options.size()));
                BookItemRenderer.render(graphics, shown, slotX + 2, slotY + 2, theme.color(ITEM_SHADOW));
                if (interactive && isRecipeSlotHovered(slotX, slotY, mouseX, mouseY)) {
                    hovered = shown;
                }
            }
        }

        int arrowX = gridX + gridWidth + 6;
        BookRecipeArt.arrow(graphics, book.texture(), arrowX, y + (gridHeight - ARROW_HEIGHT) / 2);
        int resultX = arrowX + ARROW_WIDTH + 6;
        int resultY = y + (gridHeight - SLOT_SIZE) / 2;
        BookRecipeArt.slot(graphics, book.texture(), resultX, resultY, SLOT_SIZE);
        BookItemRenderer.render(graphics, result, resultX + 2, resultY + 2, theme.color(ITEM_SHADOW));
        graphics.itemDecorations(this.font, result, resultX + 2, resultY + 2);
        if (interactive && isRecipeSlotHovered(resultX, resultY, mouseX, mouseY)) {
            hovered = result;
        }
        if (!hovered.isEmpty()) {
            graphics.setTooltipForNextFrame(font, hovered, mouseX, mouseY);
        }
        return y + gridHeight;
    }

    private void drawCenteredPageTitle(GuiGraphicsExtractor graphics, Component title, int x, int y) {
        Component fitted = BookEntryListWidget.fit(font, title, TEXT_WIDTH);
        BookTheme.drawText(graphics, font, fitted, x + (TEXT_WIDTH - font.width(fitted)) / 2, y, theme.color(HEADING));
    }

    private static boolean isRecipeSlotHovered(int x, int y, int mouseX, int mouseY) {
        return mouseX >= x && mouseX < x + SLOT_SIZE && mouseY >= y && mouseY < y + SLOT_SIZE;
    }

    private Style styleAtWidth(FormattedCharSequence line, int x) {
        float[] width = {0};
        Style[] hit = {null};
        line.accept((index, style, codePoint) -> {
            width[0] += font.getSplitter().stringWidth(FormattedCharSequence.codepoint(codePoint, style));
            if (width[0] > x) {
                hit[0] = style;
                return false;
            }
            return true;
        });
        return hit[0];
    }

    private void blitAtlas(GuiGraphicsExtractor graphics, int x, int y, int u, int v, int width, int height) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, book.texture(), x, y, u, v, width, height, BookButton.ATLAS_SIZE, BookButton.ATLAS_SIZE);
    }

    @Nullable
    private String entryLink(Style style) {
        ClickEvent click = style.getClickEvent();
        return click instanceof ClickEvent.Custom custom && custom.id().equals(BookMacros.ENTRY_LINK)
                && custom.payload().orElse(null) instanceof net.minecraft.nbt.StringTag target
                ? target.value() : null;
    }

    @Nullable
    private Identifier entryLinkId(String target) {
        return target.contains(":") ? Identifier.tryParse(target)
                : Identifier.tryBuild(book.id().getNamespace(), target);
    }

    private boolean handleComponentClicked(@Nullable Style style, MouseButtonEvent event) {
        String link = style == null ? null : entryLink(style);
        if (link == null) {
            if (style == null) {
                return false;
            }
            if (event.hasShiftDown()) {
                if (style.getInsertion() != null) {
                    insertText(style.getInsertion(), false);
                }
                return false;
            }
            if (style.getClickEvent() == null) {
                return false;
            }
            if (style.getClickEvent() instanceof ClickEvent.OpenUrl url) {
                return clickUrlAction(minecraft, this, url.uri());
            }
            defaultHandleGameClickEvent(style.getClickEvent(), minecraft, this);
            return true;
        }
        BookEntry target = unlockedEntry(entryLinkId(link));
        if (!flipping && target != null && (view != View.PAGE || entry != target || pageIndex != 0)) {
            LinkOrigin origin = new LinkOrigin(view, category, entry, pageIndex, openedFromContents);
            beginFlip(() -> {
                linkOrigins.push(origin);
                showEntryById(target.id());
            });
        }
        return true;
    }

    private void renderTextHover(GuiGraphicsExtractor graphics, @Nullable Style style, int mouseX, int mouseY) {
        if (style == null) {
            return;
        }
        String link = entryLink(style);
        if (link == null) {
            graphics.componentHoverEffect(font, style, mouseX, mouseY);
            return;
        }
        BookEntry target = unlockedEntry(entryLinkId(link));
        Component label = target == null ? Component.translatable("book.artemiscore.entry_link_unavailable")
                : Component.translatable("book.artemiscore.entry_link_open", target.name());
        graphics.setTooltipForNextFrame(font, label, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        if (flipping) {
            return clickWidget(event, doubleClick);
        }
        if (button == InputConstants.MOUSE_BUTTON_LEFT) {
            if (view == View.PAGE) {
                int side = mouseX < left() + SPINE_X ? 0 : 1;
                PageColumn column = columnAt(pageIndex * 2 + side);
                if (column != null) {
                    if (column.relations() != null && column.relations().mouseClicked(mouseX, mouseY)) {
                        return true;
                    }
                    int x = left() + (side == 0 ? LEFT_TEXT_X : RIGHT_TEXT_X);
                    int y = top() + CONTENT_TOP;
                    Style style = side == 0 && column.recipes().isEmpty()
                            && column.page() instanceof RecipePage recipe && recipe.recipe2().isPresent() && recipe.text().isPresent()
                            ? wrappedStyleAtMouse(recipe.text().get(), x, pairedRecipeTextY(recipe), mouseX, mouseY)
                            : styleAtMouse(column.lines(), entry.textScale(), x, y + column.textOffset(), mouseX, mouseY);
                    if (handleComponentClicked(style, event)) {
                        return true;
                    }
                }
            } else {
                int x = left() + LEFT_TEXT_X;
                int y = top() + CONTENT_TOP;
                Style style = view == View.ENTRIES ? wrappedStyleAtMouse(category.description(), x, y, mouseX, mouseY)
                        : isContentsIntro() ? wrappedStyleAtMouse(book.landingText(), x, y + BELOW_SEARCH, mouseX, mouseY) : null;
                if (handleComponentClicked(style, event)
                        || view == View.CATEGORIES && !isContentsIntro() && leftContentsList.mouseClicked(mouseX, mouseY)
                        || listWidget.mouseClicked(mouseX, mouseY)) {
                    return true;
                }
            }
        }
        return clickWidget(event, doubleClick);
    }

    private boolean clickWidget(MouseButtonEvent event, boolean doubleClick) {
        for (GuiEventListener widget : children()) {
            if (widget.mouseClicked(event, doubleClick)) {
                setFocused(widget);
                if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                    setDragging(true);
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!flipping) {
            BookEntryListWidget hoveredList = listWidget;
            if (view == View.PAGE) {
                int side = mouseX < left() + SPINE_X ? 0 : 1;
                PageColumn column = columnAt(pageIndex * 2 + side);
                hoveredList = column == null ? null : column.relations();
            } else if (view == View.CATEGORIES && !isContentsIntro() && mouseX < left() + SPINE_X) {
                hoveredList = leftContentsList;
            }
            if (hoveredList != null && hoveredList.isMouseOver(mouseX, mouseY)) {
                return hoveredList.mouseScrolled(scrollY);
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void removed() {
        pageTurn.close();
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
