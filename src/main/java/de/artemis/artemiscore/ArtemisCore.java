package de.artemis.artemiscore;

import de.artemis.artemiscore.book.network.BookNetworking;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ArtemisCore implements ModInitializer {
    @Override
    public void onInitialize() {
        BookNetworking.register();
        BuiltInRegistries.RECIPE_SERIALIZER.entrySet().forEach(entry -> {
            if (entry.getKey().identifier().getNamespace().equals("minecraft")) {
                RecipeSynchronization.synchronizeRecipeSerializer(entry.getValue());
            }
        });
    }
}
