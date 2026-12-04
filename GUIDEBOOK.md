# Guidebooks

Artemis Core loads guidebooks from client resources on Minecraft 26.1, 26.1.1, and 26.1.2 with NeoForge. Write the book in JSON, then register an item that opens it. A resource pack can edit or extend a book that a mod already registers.

- [Open and use a book](#open-and-use-a-book)
- [Create a book](#create-a-book)
- [Book, category, and entry fields](#book-category-and-entry-fields)
- [Page types](#page-types)
- [Text, formatting, and links](#text-formatting-and-links)
- [Advancement unlocks](#advancement-unlocks)
- [Resource packs and add-ons](#resource-packs-and-add-ons)
- [Book artwork](#book-artwork)
- [Custom recipe previews](#custom-recipe-previews)
- [Troubleshooting](#troubleshooting)

## Open and use a book

Use the guidebook item to open it. Click the page corners to turn spreads. The blue home tab returns to the opening spread. The back tab returns to the chapter, contents, or exact spread you followed an inline entry link from.

The opening page has a search field. Search checks unlocked chapter names and descriptions, entry names, page titles and text, and item names in spotlights, recipes, and trades. It can jump to the spread containing a match. Turn past the chapters for the compact **All Entries** index.

Click the ribbon at the top of an entry page to pin it. Click a bookmark tab to jump to that page, or right-click it to remove it. The book has 28 bookmark slots, with 14 at the top and 14 at the bottom. Removing a bookmark frees its slot for reuse. Bookmarks are saved by book ID under `config/artemiscore/bookmarks.json` in the client instance. Reordering an entry's pages can change where an existing bookmark lands.

### Try the example

From the Artemis Core checkout, run `.\gradlew.bat runClient` on Windows or `./gradlew runClient` on macOS and Linux with JDK 21. The development run loads the example and its Flora Expansion dependency. In a Creative world, find the book in the **Flora Expansion Field Guide** tab or use `/give @s artemiscore_example:showcase` with commands enabled. The example uses the core atlas, a vanilla item model, and existing Flora Expansion assets. [Example resources](src/exampleBook/resources/assets/artemiscore_example)

## Create a book

Add Artemis Core to your mod's compile and runtime dependencies. Add a required NeoForge dependency in `src/main/resources/META-INF/neoforge.mods.toml`, using your mod ID and the version range you support.

```toml
[[dependencies.example]]
modId = "artemiscore"
type = "required"
versionRange = "[0.1.0,)"
ordering = "AFTER"
side = "BOTH"
```

In your mod constructor, register a `GuideBookItem` on the mod event bus. Its constructor requests the book ID so Artemis Core loads it during the client resource reload. The item registry ID and book ID can differ.

```java
import de.artemis.artemiscore.book.GuideBookItem;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.registries.DeferredRegister;

// Inside the mod constructor, where modBus is the IEventBus
var items = DeferredRegister.createItems("example");
var fieldGuide = items.registerItem("field_guide", properties -> new GuideBookItem(
        Identifier.fromNamespaceAndPath("example", "field_guide"),
        properties.stacksTo(1)));
items.register(modBus);
```

Give the item a model and a language name as with any other registered item. To reuse the vanilla written book icon, put `{"model": {"type": "minecraft:model", "model": "minecraft:item/written_book"}}` in `items/field_guide.json`. Add the item to a creative tab, give it with `/give @s example:field_guide`, or supply it through your mod's recipes or loot. [Working item registration](src/exampleBook/java/de/artemis/artemiscore/example/ExampleBookMod.java)

Create these files under `src/main/resources`.

```text
assets/example/
├── artemiscore/books/field_guide/
│   ├── book.json
│   ├── categories/
│   │   └── starting_out.json
│   └── entries/
│       └── camp.json
├── lang/
│   └── en_us.json
└── models/item/
    └── field_guide.json
```

`book.json`

```json
{
  "name": "Field Guide",
  "landing_text": "Start with $(entry:camp)Setting Up Camp$().",
  "center_title_on_first_page": true
}
```

`categories/starting_out.json`

```json
{
  "name": "Starting Out",
  "description": "Tools for your first day",
  "icon": "minecraft:crafting_table",
  "sortnum": 0
}
```

`entries/camp.json`

```json
{
  "name": "Setting Up Camp",
  "category": "example:starting_out",
  "icon": "minecraft:crafting_table",
  "pages": [
    { "type": "artemiscore:text", "text": "Gather wood and make planks." },
    { "type": "artemiscore:recipe", "recipe": "minecraft:crafting_table" }
  ]
}
```

Open the item in a world to check the book. Press **F3+T** to reload edited client resources, then reopen the book. In a Gradle development run, rebuild or copy the resources into the run's classpath if it uses processed resources.

For a custom client entry point, request the book with `BookRegistry.request(id)` before client resource loading, then call `BookClient.openBook(id)` in game. Keep the screen call in client-only code. A `GuideBookItem` already handles both steps.

## Book, category, and entry fields

### Book

| Field | Default | Meaning |
| --- | --- | --- |
| `name` | Required | Book title. Accepts [formatted text](#text-formatting-and-links). |
| `landing_text` | Required | Introduction on the first page, below search. Accepts formatted text and inline entry links. |
| `center_title_on_first_page` | `false` | Centers the book title within the left page of the opening spread. |
| `centered_title` | `false` | Older key that also centers the opening title within the left page. |
| `book_texture` | Automatic | Optional texture resource ID. See [Book artwork](#book-artwork). |

### Category

| Field | Default | Meaning |
| --- | --- | --- |
| `name` | Required | Chapter name. |
| `description` | Required | Short summary in Contents and the chapter's left-page introduction. Use `""` for an empty summary. |
| `icon` | Required | Item ID or texture-backed icon. |
| `sortnum` | `0` | Lower values appear first. Equal values are ordered by name. |
| `centered_title` | `false` | Centers the chapter title within the left page of the chapter spread. |
| `advancement` | Omitted | Advancement ID required to open the chapter. |
| `secret` | `false` | Shows a locked placeholder until the advancement is earned. |

### Entry

| Field | Default | Meaning |
| --- | --- | --- |
| `name` | Required | Entry name. |
| `category` | Required | Full category ID, such as `example:starting_out`. |
| `icon` | Required | Item ID or texture-backed icon. |
| `pages` | Required | Array of page objects in reading order. |
| `sortnum` | `0` | Lower values appear first inside the chapter. The All Entries index sorts by name. |
| `text_scale` | `1.0` | Positive scale for paginated body text. Keep it close to `1.0` for readability. |
| `advancement` | Omitted | Advancement ID required to open the entry. |
| `secret` | `false` | Shows a locked placeholder until the advancement is earned. |

The IDs of categories and entries come from their file paths. `assets/example/artemiscore/books/field_guide/entries/tools/crate.json` defines `example:tools/crate`. Use lowercase resource IDs. Use item IDs such as `minecraft:oak_log` for inventory-style rendering, or use `texture:example:textures/book/crate.png` for a flat icon. The texture must exist under `assets/example/textures/book/`.

## Page types

Every page object needs a `type`. For page types that accept `title`, it is optional and accepts the same formatting as body text. The renderer uses the entry name where a page needs a heading and has no title. Body text wraps and can continue onto another physical page. A caption on a facing recipe pair uses the remaining space beneath the first recipe, so keep that caption short.

| Type | Required fields | Optional fields | What it shows |
| --- | --- | --- | --- |
| `artemiscore:text` | `text` | `title` | A paragraph or longer body of text. |
| `artemiscore:image` | `images` | `title`, `text`, `border` | One texture ID or an array of IDs. Images sit side by side, keep their aspect ratio, and show text below. Set `border` to `true` for frames. |
| `artemiscore:spotlight` | `item` | `title`, `text` | A rendered item or block with text below. `item` also supports the `texture:` icon form. |
| `artemiscore:recipe` | `recipe` | `title`, `text`, `recipe2` | A live recipe layout. Set `recipe2` and provide a caption for a facing pair. Short consecutive recipes without captions can share a page. |
| `artemiscore:trade` | `offers` | `title`, `text` | One to five example trades. Each offer has `cost` and `result`, with optional `second_cost`. Each stack uses `id` and optional `count` (defaults to `1`). |
| `artemiscore:link` | `url` | `title`, `text`, `link_text` | An external web link under the optional body text. The URL is the default label. Uses Minecraft's link settings. |
| `artemiscore:relations` | `entries` | `title`, `text` | A clickable list of full entry IDs in the same book, placed below the optional text. |
| `artemiscore:empty` | — | `draw_filler` | Reserves a page. Set `draw_filler` to `false` for an entirely blank side. |

These are complete page objects you can put in an entry's `pages` array.

```json
[
  {
    "type": "artemiscore:image",
    "title": "Reading the terrain",
    "images": ["minecraft:textures/block/stone.png", "minecraft:textures/block/calcite.png"],
    "text": "Compare the two rock textures.",
    "border": true
  },
  {
    "type": "artemiscore:spotlight",
    "item": "minecraft:campfire",
    "text": "Cook food at camp."
  },
  {
    "type": "artemiscore:recipe",
    "recipe": "minecraft:crafting_table",
    "recipe2": "minecraft:stick",
    "text": "Make the table first and keep sticks for tools."
  },
  {
    "type": "artemiscore:trade",
    "title": "Example trade",
    "offers": [
      {
        "cost": { "id": "minecraft:emerald" },
        "second_cost": { "id": "minecraft:gravel", "count": 10 },
        "result": { "id": "minecraft:flint", "count": 10 }
      }
    ]
  },
  {
    "type": "artemiscore:link",
    "url": "https://www.minecraft.net/",
    "link_text": "Open the Minecraft website"
  },
  {
    "type": "artemiscore:relations",
    "entries": ["example:camp"]
  },
  {
    "type": "artemiscore:empty",
    "draw_filler": false
  }
]
```

Recipe fields use recipe IDs from the world's recipe manager. A recipe ID can differ from its output item's ID. Recipes show ingredients and output, cycle ingredient alternatives, and provide item tooltips. Trade rows are authored examples, so update them yourself when trades change. Recipe and trade stack tooltips use the items' in-game names.

## Text, formatting, and links

A text field can contain a literal string, a language key, or a vanilla text component object or array. Put language keys in `assets/<namespace>/lang/<locale>.json` to localize your book. Use `{"text": "Literal text"}` when you want an explicit literal component, or `{"translate": "book.example.camp"}` for a standard translated component. String fields support the inline macros below, including in the resolved language entry. Component objects let you supply vanilla style, hover, and click events directly.

```json
{
  "item.example.field_guide": "Field Guide",
  "book.example.camp": "Use a \u00a7eCrafting Table\u00a7r to make tools.\n\nSee $(entry:camp)Setting Up Camp$()."
}
```

Use Minecraft Java's `§` codes directly or write `\u00a7` in JSON. Colors are `0–9` and `a–f`. Styles are `k` for obfuscated, `l` for bold, `m` for strikethrough, `n` for underline, and `o` for italic. Use `§r` to reset. Formatting carries across wrapped lines, and search uses the underlying text.

| Macro | Effect |
| --- | --- |
| `$(bold)`, `$(italic)`, `$(underline)`, `$(strikethrough)`, `$(obfuscated)` | Style the following text. Short forms are `$(b)`, `$(i)`, `$(u)`, `$(st)`, and `$(o)`. |
| `$(dark_green)`, `$(#3a8044)` | Apply a named Minecraft color or a six-digit hex color. |
| `$()`, `$(reset)`, `$(clear)` | Reset macro styling and end the active link. |
| `$(br)`, `$(p)`, `$(br2)` | Insert a line break or a paragraph break. |
| `$(item:minecraft:campfire)` | Insert an item's localized name. |
| `$(playername)` | Insert the local player's name. |
| `$(l:https://www.minecraft.net/)Minecraft$()` | Add an inline web link. |
| `$(cmd:locate biome minecraft:plains)Locate plains$()` | Run a command when clicked, using the player's existing permissions. |
| `$(entry:camp)Setting Up Camp$()` | Open another entry in the same book. |

For an internal link, a short target such as `camp` uses the book's namespace. Use a full ID such as `example:tools/crate` for a nested entry or an entry supplied by another namespace. Links work in the opening text, chapter descriptions, and page paragraphs. Use the back tab to return to the source spread. The target must exist and be unlocked.

To write the same internal link as a component object, use the `artemiscore:entry_link` custom click event with the entry ID as its payload. Existing books can still use the legacy `change_page` form.

```json
{
  "text": "Setting Up Camp",
  "color": "dark_aqua",
  "underlined": true,
  "click_event": { "action": "custom", "id": "artemiscore:entry_link", "payload": "example:camp" }
}
```

## Advancement unlocks

Set `"advancement": "minecraft:story/mine_stone"` on a category or entry to gate it behind an advancement. Keep the full advancement ID. With `"secret": true`, readers see `???` and a lock until they earn it. The ordinary lock can show the advancement requirement in its tooltip. Locked entries and chapters are skipped by search, and internal text links to locked entries are unavailable.

The game server controls advancement progress. Install the mod that defines your advancement on the server, or supply the advancement through a server datapack. Artemis Core syncs advancement unlocks and titles to the client. For singleplayer testing with commands enabled, use `/advancement grant @s only minecraft:story/mine_stone`. Reopen the guidebook to rebuild the visible lists.

## Resource packs and add-ons

A resource pack can override a book's JSON, translations, or textures using the original namespace and paths. Keep the existing book ID so its item still finds it. A new book ID needs an item or code that requests it.

An add-on can contribute chapters and entries to another book. Mirror the book's path under your own namespace. For the Flora example, put add-on entries in `assets/myaddon/artemiscore/books/showcase/entries/`. Use the source book's category ID, such as `artemiscore_example:farming`, or create a category under the add-on's `categories/` directory and reference `myaddon:<category>`. The original namespace supplies `book.json`. The add-on's entries retain its own namespace, so use full IDs to link to them from the original book.

Recipes, items, and advancements referenced by a book must be available in the environment where players read it. Put book JSON and its language files under `assets/`. Supply gameplay recipes and advancements through the appropriate mod or datapack.

## Book artwork

The default atlas is `artemiscore:textures/gui/book/book.png`. To theme one book, supply a 512 × 512 atlas in its namespace at `textures/gui/book/book.png`, or set `book_texture` to a full texture ID in `book.json`. To replace the default atlas for all books that use it, override the default texture in a resource pack. Start from the [bundled atlas](src/main/resources/assets/artemiscore/textures/gui/book/book.png) and keep its dimensions and sprite positions.

Coordinates start at the upper-left pixel. Keep the marker at `(511, 511)` opaque so the client reads the atlas's theme sprites and swatches.

| Atlas coordinates | Artwork |
| --- | --- |
| `(0, 0)` | Open book, cover, pages, and header rules. |
| `x = 408, 440`; `y = 0, 20, 40` | Normal and hovered close, home, and back tabs. |
| `x = 408, 432`; `y = 64, 88` | Normal and hovered previous and next page corners. |
| `(408, 112)`, `(432, 112)`, `(408, 136)` | Recipe slot, arrow, and large spotlight slot. |
| `(0, 264)`, `(164, 264)` | Normal and focused search bars with their magnifying glass. |
| `(328, 264)`, `(341, 264)`, `(354, 264)` | Bookmark button in its normal, hovered, and pinned states. |
| `x = 0–175`, `y = 288–316` | Four top bookmark colors followed by their hover variants. |
| `(248, 288)`, `(256, 288)` | Lock and trade plus sign. |
| `(264, 288)`, `(266, 288)`, `(267, 288)` | Row highlight, image frame, and recipe process ink. |
| `x = 0–159`, `y = 320` | Dotted row divider. |
| `x = 0–10`, `y = 324` | Heading, muted, body, error, row name, locked text, search text, search hint, item shadow, locked icon, and page background swatches, in that order. |
| `x = 0–175`, `y = 328–356` | Four bottom bookmark colors followed by their hover variants. |

Reopen the book after switching or reloading a resource pack. Keeping the stock atlas and reusing existing item models and image textures requires only JSON.

## Custom recipe previews

Artemis Core has native previews for Flora Expansion's animated salting tub and hand mill with no JEI runtime dependency. Other mods can register a client-side renderer for a custom recipe class and use the same `artemiscore:recipe` JSON as for any other recipe.

Call `BookRecipeDisplays.register(MyRecipe.class, (recipe, atlas) -> new MyBookDisplay(recipe, atlas))` during client initialization. The first argument is the concrete class of the synced recipe. The factory receives that recipe and the current book atlas. Implement `BookRecipeDisplays.Display` with a title, a height that fits the supplied bounds, and a draw method that lays out the preview within those bounds. Honor the `interactive` flag when showing hover effects. Reuse `BookRecipeArt.slot`, `arrow`, and `processInk` for book-styled controls. [Flora preview implementation](src/main/java/de/artemis/artemiscore/book/client/FloraBookRecipes.java)

If installed, JEI can provide previews for custom recipes registered with it under resolvable recipe IDs. The book tries a native preview first, then the optional JEI lookup, then the normal ingredient and output layout for a recipe known to the world. If your book must work with a custom preview on a client without JEI, register a native display.

The guidebook's eight page layouts are built into Artemis Core. `PageType.register` can register a JSON parser under another ID for those page classes. A genuinely new page layout requires a core code change, since its page data types and renderer are defined by Artemis Core.

## Troubleshooting

| Symptom | Check |
| --- | --- |
| Item says the guidebook is missing | Match the book ID to the namespace and path of `book.json`. Check the client log for JSON parse errors, then reload resources and reopen the book. |
| An entry is absent | Check its category ID, resource path, and advancement requirement. An entry must point to a category present in the same book. |
| An icon or image is missing | Check the item registry ID or full texture path. For a texture ID, include `textures/` and the `.png` suffix. |
| A recipe is unknown | Check the recipe ID, the loaded world, and its installed mods or datapacks. |
| A link cannot be opened | Check the destination ID and advancement state. For a web link, check Minecraft's link settings. |
| The book still shows old content | Confirm that your edits reached the active resources, reload with **F3+T**, and reopen the item. |
