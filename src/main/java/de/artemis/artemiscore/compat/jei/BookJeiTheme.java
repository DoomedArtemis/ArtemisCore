package de.artemis.artemiscore.compat.jei;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import de.artemis.artemiscore.book.client.BookRecipeArt;
import mezz.jei.api.gui.builder.IIngredientAcceptor;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/** Replaces JEI's standard recipe chrome for one book without changing the registered category. */
final class BookJeiTheme {
    private final IGuiHelper gui;
    private final Identifier atlas;
    private final IDrawable slot;
    private final IDrawable outputSlot;
    private final IDrawable arrow;

    BookJeiTheme(IGuiHelper gui, Identifier atlas) {
        this.gui = gui;
        this.atlas = atlas;
        this.slot = slot(atlas, gui.getSlotDrawable().getWidth());
        this.outputSlot = slot(atlas, gui.getOutputSlot().getWidth());
        int width = gui.getRecipeArrow().getWidth();
        int height = gui.getRecipeArrow().getHeight();
        this.arrow = new Art(width, height, (graphics, x, y) -> BookRecipeArt.arrow(graphics, atlas,
                x + (width - BookRecipeArt.ARROW_WIDTH) / 2, y + (height - BookRecipeArt.ARROW_HEIGHT) / 2));
    }

    @SuppressWarnings("unchecked")
    <T> IRecipeCategory<T> style(IRecipeCategory<T> category) {
        return proxy(IRecipeCategory.class, (proxy, method, args) -> {
            switch (method.getName()) {
                case "setRecipe" -> args[0] = styleBuilder((IRecipeLayoutBuilder) args[0]);
                case "createRecipeExtras" -> args[0] = styleExtras((IRecipeExtrasBuilder) args[0]);
                case "draw" -> args[2] = new RecipeInkGraphics((GuiGraphicsExtractor) args[2], atlas);
                default -> {}
            }
            return invoke(category, method, args);
        });
    }

    private IRecipeLayoutBuilder styleBuilder(IRecipeLayoutBuilder builder) {
        return proxy(IRecipeLayoutBuilder.class, (proxy, method, args) -> {
            if (method.getName().equals("createFocusLink")) {
                IIngredientAcceptor<?>[] slots = ((IIngredientAcceptor<?>[]) args[0]).clone();
                for (int i = 0; i < slots.length; i++) {
                    if (slots[i] != null && Proxy.isProxyClass(slots[i].getClass())
                            && Proxy.getInvocationHandler(slots[i]) instanceof SlotHandler handler) {
                        slots[i] = handler.builder;
                    }
                }
                builder.createFocusLink(slots);
                return null;
            }
            Object result = invoke(builder, method, args);
            return result instanceof IRecipeSlotBuilder slotBuilder
                    ? proxy(IRecipeSlotBuilder.class, new SlotHandler(slotBuilder)) : result;
        });
    }

    private IRecipeExtrasBuilder styleExtras(IRecipeExtrasBuilder extras) {
        return proxy(IRecipeExtrasBuilder.class, (proxy, method, args) -> {
            if (method.getName().equals("addRecipeArrow")) {
                if (method.getParameterCount() == 0) {
                    return extras.addDrawable(arrow);
                }
                extras.addDrawable(arrow, (int) args[0], (int) args[1]);
                return null;
            }
            return invoke(extras, method, args);
        });
    }

    private final class SlotHandler implements InvocationHandler {
        private final IRecipeSlotBuilder builder;

        private SlotHandler(IRecipeSlotBuilder builder) {
            this.builder = builder;
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            if (method.getName().equals("setStandardSlotBackground")) {
                builder.setBackground(slot, -1, -1);
                return proxy;
            }
            if (method.getName().equals("setOutputSlotBackground")) {
                builder.setBackground(outputSlot, -5, -5);
                return proxy;
            }
            if (method.getName().equals("setBackground")) {
                Object background = args[0];
                if (background == gui.getSlotDrawable()) {
                    args[0] = slot;
                } else if (background == gui.getOutputSlot()) {
                    args[0] = outputSlot;
                }
            }
            Object result = BookJeiTheme.invoke(builder, method, args);
            return result == builder ? proxy : result;
        }
    }

    private static IDrawable slot(Identifier atlas, int size) {
        return new Art(size, size, (graphics, x, y) -> BookRecipeArt.slot(graphics, atlas, x, y, size));
    }

    private static <T> T proxy(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{ type }, handler));
    }

    private static Object invoke(Object target, Method method, Object[] args) throws Throwable {
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }

    @FunctionalInterface
    private interface Painter {
        void draw(GuiGraphicsExtractor graphics, int x, int y);
    }

    private record Art(int getWidth, int getHeight, Painter painter) implements IDrawable {
        @Override
        public void draw(GuiGraphicsExtractor graphics, int x, int y) {
            painter.draw(graphics, x, y);
        }
    }

    /** Some categories paint their own process arrows in the standard neutral gray. */
    private static final class RecipeInkGraphics extends GuiGraphicsExtractor {
        private final Identifier atlas;

        private RecipeInkGraphics(GuiGraphicsExtractor original, Identifier atlas) {
            super(Minecraft.getInstance(), original.pose(), original.guiRenderState, original.mouseX, original.mouseY);
            this.scissorStack = original.scissorStack;
            this.atlas = atlas;
        }

        @Override
        public void fill(RenderPipeline type, int x1, int y1, int x2, int y2, int color) {
            if (type == RenderPipelines.GUI && color == 0xFF8B8B8B) {
                BookRecipeArt.processInk(this, atlas, x1, y1, x2, y2);
            } else {
                super.fill(type, x1, y1, x2, y2, color);
            }
        }
    }
}
