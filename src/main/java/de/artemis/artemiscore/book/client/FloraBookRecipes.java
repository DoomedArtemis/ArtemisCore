package de.artemis.artemiscore.book.client;

import de.artemis.floraexpansion.client.renderer.SaltingRecipeRenderer;
import de.artemis.floraexpansion.common.recipe.GrindingRecipe;
import de.artemis.floraexpansion.common.recipe.SaltingRecipe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import org.joml.Matrix3x2f;

import java.util.ArrayList;
import java.util.List;

/** Reuses Flora Expansion's renderer with live recipes from the client recipe manager. */
public final class FloraBookRecipes {
    private static final int SLOT = BookRecipeArt.SLOT_SIZE;

    private FloraBookRecipes() {}

    public static void register() {
        BookRecipeDisplays.register(GrindingRecipe.class, FloraBookRecipes::grinding);
        BookRecipeDisplays.register(SaltingRecipe.class, FloraBookRecipes::salting);
    }

    private static Display grinding(GrindingRecipe recipe, Identifier atlas) {
        ItemStack result = recipe.output().create();
        List<Slot> slots = List.of(new Slot(14, 2, items(recipe.input())), Slot.output(98, 2, result));
        return new Display(result.getHoverName(), atlas, 132, 46, slots, (graphics, time, theme) -> {
            BookRecipeArt.arrow(graphics, atlas, 60, 9);
            drawLabel(graphics, Component.translatable("book.artemiscore.grinding_turns", recipe.turns()), 66, 32, theme);
        }, BookTheme.load(atlas));
    }

    private static Display salting(SaltingRecipe recipe, Identifier atlas) {
        ItemStack result = recipe.result().create();
        ItemStack[] food = items(recipe.ingredient());
        ItemStack[] salt = items(recipe.salt());
        List<Slot> slots = new ArrayList<>();
        for (int layer = 0; layer < recipe.layers(); layer++) {
            slots.add(new Slot(2 + layer * SLOT, 14, food));
        }
        slots.add(new Slot(92, 14, salt));
        slots.add(Slot.output(149, 14, result));
        return new Display(result.getHoverName(), atlas, 176, 160, List.copyOf(slots), (graphics, time, theme) -> {
            float animationTime = (time % 12000L) / 1000f;
            graphics.submitPictureInPictureRenderState(new SaltingRecipeRenderer.State(
                    displayed(food, time).copy(), displayed(salt, time).copy(), result.copy(), animationTime, 8, 36, 168, 156, 61,
                    new Matrix3x2f(graphics.pose()), graphics.peekScissorStack()));
            BookRecipeArt.arrow(graphics, atlas, 125, 21);
        }, BookTheme.load(atlas));
    }

    private static void drawLabel(GuiGraphicsExtractor graphics, Component text, int center, int y, BookTheme theme) {
        var font = Minecraft.getInstance().font;
        BookTheme.drawText(graphics, font, text, center - font.width(text) / 2, y, theme.color(BookTheme.Ink.MUTED));
    }

    private static ItemStack[] items(Ingredient ingredient) {
        return ingredient.display().resolveForStacks(SlotDisplayContext.fromLevel(Minecraft.getInstance().level))
                .toArray(ItemStack[]::new);
    }

    private static ItemStack displayed(ItemStack[] items, long time) {
        return items.length == 0 ? ItemStack.EMPTY : items[(int) (time / 1000 % items.length)];
    }

    private record Slot(int x, int y, ItemStack[] alternatives) {
        private static Slot output(int x, int y, ItemStack result) {
            return new Slot(x, y, new ItemStack[]{result});
        }

        private boolean contains(int mouseX, int mouseY) {
            return mouseX >= x && mouseX < x + SLOT && mouseY >= y && mouseY < y + SLOT;
        }
    }

    @FunctionalInterface
    private interface Scene {
        void draw(GuiGraphicsExtractor graphics, long time, BookTheme theme);
    }

    private record Display(Component title, Identifier atlas, int width, int height, List<Slot> slots,
                           Scene scene, BookTheme theme) implements BookRecipeDisplays.Display {
        private float scale(int availableWidth, int maxHeight) {
            return Math.min(1, Math.min(availableWidth / (float) width, maxHeight / (float) height));
        }

        @Override
        public int height(int availableWidth, int maxHeight) {
            return Mth.ceil(height * scale(availableWidth, maxHeight));
        }

        @Override
        public void draw(GuiGraphicsExtractor graphics, int x, int y, int availableWidth, int maxHeight, int mouseX, int mouseY,
                         boolean interactive) {
            float scale = scale(availableWidth, maxHeight);
            float left = x + (availableWidth - width * scale) / 2;
            int localX = Mth.floor((mouseX - left) / scale);
            int localY = Mth.floor((mouseY - y) / scale);
            long time = Util.getMillis();
            ItemStack hovered = ItemStack.EMPTY;
            graphics.pose().pushMatrix();
            try {
                graphics.pose().translate(left, y);
                graphics.pose().scale(scale, scale);
                scene.draw(graphics, time, theme);
                for (Slot slot : slots) {
                    BookRecipeArt.slot(graphics, atlas, slot.x(), slot.y(), SLOT);
                    ItemStack stack = displayed(slot.alternatives(), time);
                    BookItemRenderer.render(graphics, stack, slot.x() + 2, slot.y() + 2,
                            theme.color(BookTheme.Ink.ITEM_SHADOW));
                    graphics.itemDecorations(Minecraft.getInstance().font, stack, slot.x() + 2, slot.y() + 2);
                    if (interactive && slot.contains(localX, localY)) {
                        hovered = stack;
                    }
                }
            } finally {
                graphics.pose().popMatrix();
            }
            if (!hovered.isEmpty()) {
                graphics.setTooltipForNextFrame(Minecraft.getInstance().font, hovered, mouseX, mouseY);
            }
        }
    }
}
