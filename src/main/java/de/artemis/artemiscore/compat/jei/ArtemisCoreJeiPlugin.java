package de.artemis.artemiscore.compat.jei;

import com.mojang.logging.LogUtils;
import de.artemis.artemiscore.book.client.BookRecipeDisplays;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@JeiPlugin
public final class ArtemisCoreJeiPlugin implements IModPlugin {
    private static final Identifier ID = Identifier.fromNamespaceAndPath("artemiscore", "guidebook");
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Method SOURCE_RECIPE_IDS = findSourceRecipeIds();

    private static Method findSourceRecipeIds() {
        try {
            return IRecipeCategory.class.getMethod("getSourceRecipeIds", Object.class);
        } catch (NoSuchMethodException ignored) {
            // The earlier 26.1.x JEI APIs only expose the category's recipe identifier.
            return null;
        }
    }

    private static List<?> sourceRecipeIds(IRecipeCategory<?> category, Object recipe) {
        if (SOURCE_RECIPE_IDS == null) {
            return List.of();
        }
        try {
            return (List<?>) SOURCE_RECIPE_IDS.invoke(category, recipe);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not read JEI source recipe IDs", e);
        }
    }

    @Override
    public Identifier getPluginUid() {
        return ID;
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        BookRecipeDisplays.setLookup(new RecipeLookup(runtime)::find);
    }

    @Override
    public void onRuntimeUnavailable() {
        BookRecipeDisplays.setLookup((id, atlas) -> Optional.empty());
    }

    private static final class RecipeLookup {
        private final IJeiRuntime runtime;
        private Map<Identifier, RegisteredRecipe<?>> recipes;

        private RecipeLookup(IJeiRuntime runtime) {
            this.runtime = runtime;
        }

        private Optional<BookRecipeDisplays.Display> find(Identifier id, Identifier atlas) {
            if (recipes == null) {
                recipes = new HashMap<>();
                runtime.getRecipeManager().createRecipeCategoryLookup().get()
                        .filter(category -> {
                            String namespace = category.getRecipeType().getUid().getNamespace();
                            return !namespace.equals("minecraft") && !namespace.equals("jei");
                        })
                        .forEach(this::index);
            }
            RegisteredRecipe<?> registered = recipes.get(id);
            if (registered == null) {
                return Optional.empty();
            }
            try {
                return registered.createDisplay(runtime, atlas);
            } catch (RuntimeException e) {
                LOGGER.warn("Could not build JEI preview for guidebook recipe {}", id, e);
                return Optional.empty();
            }
        }

        private <T> void index(IRecipeCategory<T> category) {
            try {
                runtime.getRecipeManager().createRecipeLookup(category.getRecipeType()).get().forEach(recipe -> {
                    var registered = new RegisteredRecipe<>(category, recipe);
                    for (Object sourceId : sourceRecipeIds(category, recipe)) {
                        if (sourceId instanceof Identifier id) {
                            recipes.putIfAbsent(id, registered);
                        }
                    }
                    Identifier id = category.getIdentifier(recipe);
                    if (id != null) {
                        recipes.putIfAbsent(id, registered);
                    }
                });
            } catch (RuntimeException e) {
                LOGGER.warn("Could not index JEI recipe category {} for the guidebook", category.getRecipeType().getUid(), e);
            }
        }
    }

    private record RegisteredRecipe<T>(IRecipeCategory<T> category, T recipe) {
        private Optional<BookRecipeDisplays.Display> createDisplay(IJeiRuntime runtime, Identifier atlas) {
            BookJeiTheme theme = new BookJeiTheme(runtime.getJeiHelpers().getGuiHelper(), atlas);
            return runtime.getRecipeManager().createRecipeLayoutDrawable(theme.style(category), recipe,
                            runtime.getJeiHelpers().getFocusFactory().getEmptyFocusGroup(),
                            (graphics, x, y, width, height) -> {}, 0)
                    .filter(layout -> layout.getRect().getWidth() > 0 && layout.getRect().getHeight() > 0)
                    .map(layout -> {
                        Component title = layout.getRecipeSlotsView().getSlotViews().stream()
                                .filter(slot -> slot.getRole() == RecipeIngredientRole.OUTPUT)
                                .flatMap(slot -> slot.getItemStacks())
                                .findFirst().map(ItemStack::getHoverName).orElse(category.getTitle());
                        return new JeiDisplay(layout, title);
                    });
        }
    }

    private record JeiDisplay(IRecipeLayoutDrawable<?> layout, Component title) implements BookRecipeDisplays.Display {
        private float scale(int width, int maxHeight) {
            var rect = layout.getRect();
            return Math.min(1f, Math.min((float) width / rect.getWidth(), (float) maxHeight / rect.getHeight()));
        }

        @Override
        public int height(int width, int maxHeight) {
            return Mth.ceil(layout.getRect().getHeight() * scale(width, maxHeight));
        }

        @Override
        public void tick() {
            layout.tick();
        }

        @Override
        public void draw(GuiGraphicsExtractor graphics, int x, int y, int width, int maxHeight, int mouseX, int mouseY,
                         boolean interactive) {
            float scale = scale(width, maxHeight);
            float left = x + (width - layout.getRect().getWidth() * scale) / 2;
            int localX = interactive ? Mth.floor((mouseX - left) / scale) : -1;
            int localY = interactive ? Mth.floor((mouseY - y) / scale) : -1;
            layout.setPosition(0, 0);
            graphics.pose().pushMatrix();
            try {
                graphics.pose().translate(left, y);
                graphics.pose().scale(scale, scale);
                layout.drawRecipe(graphics, localX, localY);
            } finally {
                graphics.pose().popMatrix();
            }
            if (interactive) {
                layout.getSlotUnderMouse(localX, localY)
                        .ifPresent(hit -> hit.slot().drawTooltip(graphics, mouseX, mouseY));
            }
        }
    }
}
