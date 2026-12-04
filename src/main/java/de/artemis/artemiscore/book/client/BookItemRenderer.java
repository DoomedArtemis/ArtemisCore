package de.artemis.artemiscore.book.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.ForgeHooksClient;
import org.joml.Vector3f;

final class BookItemRenderer {
    // Front-facing lights keep the sides of block previews readable against the parchment.
    private static final Vector3f KEY_LIGHT = new Vector3f(0.45f, -0.35f, 0.82f).normalize();
    private static final Vector3f FILL_LIGHT = new Vector3f(-0.22f, -0.12f, 0.97f).normalize();
    private static final RenderType SHADOW_LAYER = RenderType.entityTranslucentCull(TextureAtlas.LOCATION_BLOCKS);

    private BookItemRenderer() {}

    static void render(GuiGraphics graphics, ItemStack stack, int x, int y, int shadow) {
        if (stack.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        BakedModel model = minecraft.getItemRenderer().getModel(stack, minecraft.level, null, 0);
        BookItemBounds.Offset offset = BookItemBounds.offset(model, stack);
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(offset.x(), offset.y(), 0);
            if (FastColor.ARGB32.alpha(shadow) != 0) {
                renderShadow(graphics, stack, model, x, y, shadow);
            }
            if (stack.getItem() instanceof BlockItem) {
                graphics.flush();
                RenderSystem.setShaderLights(KEY_LIGHT, FILL_LIGHT);
                try {
                    graphics.renderFakeItem(stack, x, y);
                } finally {
                    Lighting.setupFor3DItems();
                }
            } else {
                graphics.renderFakeItem(stack, x, y);
            }
        } finally {
            graphics.pose().popPose();
        }
    }

    private static void renderShadow(GuiGraphics graphics, ItemStack stack, BakedModel model, int x, int y, int color) {
        ItemRenderer renderer = Minecraft.getInstance().getItemRenderer();
        PoseStack pose = graphics.pose();
        pose.pushPose();
        try {
            // Repeat the GUI model transform one pixel down and right, behind the actual item.
            pose.translate(x + 9, y + 9, 110);
            pose.scale(16f, -16f, 16f);
            model = ForgeHooksClient.handleCameraTransforms(pose, model, ItemDisplayContext.GUI, false);
            if (model.isCustomRenderer()) {
                return;
            }
            pose.translate(-0.5f, -0.5f, -0.5f);
            graphics.flush();
            float[] previousColor = RenderSystem.getShaderColor().clone();
            RenderSystem.setShaderColor(FastColor.ARGB32.red(color) / 255f, FastColor.ARGB32.green(color) / 255f,
                    FastColor.ARGB32.blue(color) / 255f, FastColor.ARGB32.alpha(color) / 255f);
            try {
                var buffer = graphics.bufferSource().getBuffer(SHADOW_LAYER);
                for (BakedModel pass : model.getRenderPasses(stack, true)) {
                    renderer.renderModelLists(pass, stack, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, buffer);
                }
                graphics.flush();
            } finally {
                RenderSystem.setShaderColor(previousColor[0], previousColor[1], previousColor[2], previousColor[3]);
            }
        } finally {
            pose.popPose();
        }
    }
}
