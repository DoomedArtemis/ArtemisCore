package de.artemis.artemiscore.book.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;

/** Optional client recipe previews. The book can still render the vanilla recipe manager on its own. */
public final class BookRecipeDisplays {
    public interface Display {
        Component title();

        int height(int width, int maxHeight);

        default void tick() {}

        void draw(GuiGraphics graphics, int x, int y, int width, int maxHeight, int mouseX, int mouseY,
                  boolean interactive);
    }

    private static final Map<Class<?>, BiFunction<Recipe<?>, ResourceLocation, Display>> NATIVE = new HashMap<>();
    private static BiFunction<ResourceLocation, ResourceLocation, Optional<Display>> lookup = (id, atlas) -> Optional.empty();

    private BookRecipeDisplays() {}

    public static void setLookup(BiFunction<ResourceLocation, ResourceLocation, Optional<Display>> provider) {
        lookup = provider;
    }

    /** Registers a client preview for a synced recipe class. Native previews take priority over optional lookups. */
    public static <R extends Recipe<?>> void register(Class<R> recipeClass, BiFunction<R, ResourceLocation, Display> provider) {
        NATIVE.put(recipeClass, (recipe, atlas) -> provider.apply(recipeClass.cast(recipe), atlas));
    }

    static Optional<Display> find(ResourceLocation id, ResourceLocation atlas) {
        var level = Minecraft.getInstance().level;
        if (level != null) {
            Recipe<?> recipe = level.getRecipeManager().byKey(id).map(RecipeHolder::value).orElse(null);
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
