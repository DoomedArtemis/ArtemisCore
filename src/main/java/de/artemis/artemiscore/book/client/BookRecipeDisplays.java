package de.artemis.artemiscore.book.client;

import net.fabricmc.fabric.api.recipe.v1.sync.SynchronizedRecipes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.item.crafting.display.SmithingRecipeDisplay;
import net.minecraft.world.item.crafting.display.StonecutterRecipeDisplay;

import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;

/** Recipe data synced from the server with native and optional JEI previews. */
public final class BookRecipeDisplays {
    public interface Display {
        Component title();

        int height(int width, int maxHeight);

        default void tick() {}

        void draw(GuiGraphicsExtractor graphics, int x, int y, int width, int maxHeight, int mouseX, int mouseY,
                  boolean interactive);
    }

    private static final Map<Class<?>, BiFunction<Recipe<?>, Identifier, Display>> NATIVE = new HashMap<>();
    private static BiFunction<Identifier, Identifier, Optional<Display>> lookup = (id, atlas) -> Optional.empty();

    private static @Nullable SynchronizedRecipes recipes;
    private static int revision;

    public static void setRecipes(@Nullable SynchronizedRecipes updated) {
        recipes = updated;
        revision++;
    }

    static int revision() {
        return revision;
    }

    static Optional<RecipeHolder<?>> recipe(Identifier id) {
        return recipes == null ? Optional.empty()
                : Optional.ofNullable(recipes.get(ResourceKey.create(Registries.RECIPE, id)));
    }

    record Grid(int columns, List<List<ItemStack>> ingredients, ItemStack result) {}

    static Optional<Grid> grid(Recipe<?> recipe) {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            return Optional.empty();
        }
        var context = SlotDisplayContext.fromLevel(level);
        return recipe.display().stream().findFirst().map(display -> {
            List<SlotDisplay> slots = switch (display) {
                case ShapedCraftingRecipeDisplay shaped -> shaped.ingredients();
                case ShapelessCraftingRecipeDisplay shapeless -> shapeless.ingredients();
                case FurnaceRecipeDisplay furnace -> List.of(furnace.ingredient());
                case StonecutterRecipeDisplay stonecutter -> List.of(stonecutter.input());
                case SmithingRecipeDisplay smithing -> List.of(smithing.template(), smithing.base(), smithing.addition());
                default -> recipe.placementInfo().ingredients().stream().map(ingredient -> ingredient.display()).toList();
            };
            int columns = display instanceof ShapedCraftingRecipeDisplay shaped
                    ? shaped.width() : Math.clamp(slots.size(), 1, 3);
            return new Grid(columns, slots.stream().map(slot -> slot.resolveForStacks(context)).toList(),
                    display.result().resolveForStacks(context).stream().findFirst().orElse(ItemStack.EMPTY));
        });
    }

    private BookRecipeDisplays() {}

    public static void setLookup(BiFunction<Identifier, Identifier, Optional<Display>> provider) {
        lookup = provider;
        revision++;
    }

    /** Registers a client preview for a synced recipe class. Native previews take priority over optional lookups. */
    public static <R extends Recipe<?>> void register(Class<R> recipeClass, BiFunction<R, Identifier, Display> provider) {
        NATIVE.put(recipeClass, (recipe, atlas) -> provider.apply(recipeClass.cast(recipe), atlas));
    }

    static Optional<Display> find(Identifier id, Identifier atlas) {
        var level = Minecraft.getInstance().level;
        if (level != null) {
            Recipe<?> recipe = recipe(id).map(RecipeHolder::value).orElse(null);
            if (recipe != null) {
                var provider = NATIVE.get(recipe.getClass());
                if (provider != null) {
                    return Optional.of(provider.apply(recipe, atlas));
                }
            }
        }
        return lookup.apply(id, atlas);
    }
}
