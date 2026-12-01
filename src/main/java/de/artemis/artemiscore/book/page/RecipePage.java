package de.artemis.artemiscore.book.page;

import com.google.gson.JsonObject;
import de.artemis.artemiscore.book.BookText;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import java.util.Optional;

/**
 * Shows one or two recipes by id, looked up from the live {@code RecipeManager} at render time.
 * Works for any recipe type (crafting, smelting, blasting, smoking, campfire cooking,
 * stonecutting, smithing, ...) since it only relies on the generic {@code Recipe} ingredients/
 * result accessors rather than a type-specific grid layout.
 */
public record RecipePage(Optional<Component> title, ResourceLocation recipe, Optional<ResourceLocation> recipe2,
                          Optional<Component> text) implements BookPage {
    public static RecipePage parse(JsonObject json) {
        ResourceLocation recipe = ResourceLocation.parse(GsonHelper.getAsString(json, "recipe"));
        Optional<ResourceLocation> recipe2 = json.has("recipe2")
                ? Optional.of(ResourceLocation.parse(json.get("recipe2").getAsString()))
                : Optional.empty();
        return new RecipePage(BookText.resolveOptional(json, "title"), recipe, recipe2, BookText.resolveOptional(json, "text"));
    }
}
