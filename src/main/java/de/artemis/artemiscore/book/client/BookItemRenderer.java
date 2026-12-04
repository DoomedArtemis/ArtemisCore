package de.artemis.artemiscore.book.client;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;
import org.joml.Matrix3x2f;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryStack;

public final class BookItemRenderer extends PictureInPictureRenderer<BookItemRenderer.State> {
    private static final Vector3f KEY_LIGHT = new Vector3f(0.45f, -0.35f, 0.82f).normalize();
    private static final Vector3f FILL_LIGHT = new Vector3f(-0.22f, -0.12f, 0.97f).normalize();
    private GpuBuffer lights;

    private BookItemRenderer(MultiBufferSource.BufferSource buffers) {
        super(buffers);
    }

    public static void register(RegisterPictureInPictureRenderersEvent event) {
        event.register(State.class, BookItemRenderer::new);
    }

    static void render(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y, int shadow) {
        render(graphics, stack, x, y, shadow, -1);
    }

    static void render(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y, int shadow, int tint) {
        if (stack.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        var model = new TrackingItemStackRenderState();
        minecraft.getItemModelResolver().updateForTopItem(model, stack, ItemDisplayContext.GUI, minecraft.level, null, 0);
        BookItemBounds.Offset offset = BookItemBounds.offset(model);
        Matrix3x2f pose = new Matrix3x2f(graphics.pose()).translate(offset.x(), offset.y());
        var bounds = model.getModelBoundingBox();
        int radius = Math.max(8, Mth.ceil(16 * Math.max(Math.max(Math.abs(bounds.minX), Math.abs(bounds.maxX)),
                Math.max(Math.abs(bounds.minY), Math.abs(bounds.maxY)))));
        int left = x + 8 - radius;
        int top = y + 8 - radius;
        int right = x + 8 + radius;
        int bottom = y + 8 + radius;
        ScreenRectangle scissor = graphics.peekScissorStack();

        if (ARGB.alpha(shadow) != 0 && hasBakedShadow(model)) {
            graphics.submitPictureInPictureRenderState(new State(model, false, true,
                    left + 1, top + 1, right + 1, bottom + 1, pose, scissor, shadow));
        }
        graphics.submitPictureInPictureRenderState(new State(model, stack.getItem() instanceof BlockItem, false,
                left, top, right, bottom, pose, scissor, tint));
    }

    private static boolean hasBakedShadow(ItemStackRenderState model) {
        for (int i = 0; i < model.activeLayerCount; i++) {
            if (model.layers[i].specialRenderer != null) {
                return false;
            }
        }
        return true;
    }

    record State(TrackingItemStackRenderState item, boolean block, boolean shadow, int x0, int y0, int x1, int y1,
                 Matrix3x2f pose, ScreenRectangle scissorArea, int tint) implements PictureInPictureRenderState {
        @Override
        public float scale() {
            return 16;
        }

        @Override
        public ScreenRectangle bounds() {
            var bounds = new ScreenRectangle(x0, y0, x1 - x0, y1 - y0).transformMaxBounds(pose);
            return scissorArea == null ? bounds : scissorArea.intersection(bounds);
        }
    }

    @Override
    public Class<State> getRenderStateClass() {
        return State.class;
    }

    @Override
    protected float getTranslateY(int height, int guiScale) {
        return height / 2f;
    }

    @Override
    protected String getTextureLabel() {
        return "Artemis guidebook item";
    }

    @Override
    protected void renderToTexture(State state, PoseStack pose) {
        pose.scale(1, -1, -1);
        var renderer = Minecraft.getInstance().gameRenderer;
        var previousLights = RenderSystem.getShaderLights();
        if (state.block()) {
            if (lights == null) {
                try (MemoryStack memory = MemoryStack.stackPush()) {
                    lights = RenderSystem.getDevice().createBuffer(() -> "Guidebook item lights", GpuBuffer.USAGE_UNIFORM,
                            Std140Builder.onStack(memory, Lighting.UBO_SIZE).putVec3(KEY_LIGHT).putVec3(FILL_LIGHT).get());
                }
            }
            RenderSystem.setShaderLights(lights.slice());
        } else {
            renderer.getLighting().setupFor(state.shadow() || state.item().usesBlockLight()
                    ? Lighting.Entry.ITEMS_3D : Lighting.Entry.ITEMS_FLAT);
        }
        try {
            SubmitNodeCollector submits = renderer.getSubmitNodeStorage();
            if (state.shadow()) {
                submitShadow(state.item(), pose, submits);
            } else {
                state.item().submit(pose, submits, 15728880, OverlayTexture.NO_OVERLAY, 0);
            }
            renderer.getFeatureRenderDispatcher().renderAllFeatures();
            bufferSource.endBatch();
        } finally {
            RenderSystem.setShaderLights(previousLights);
        }
    }

    private static void submitShadow(ItemStackRenderState model, PoseStack pose, SubmitNodeCollector submits) {
        for (int i = 0; i < model.activeLayerCount; i++) {
            var layer = model.layers[i];
            var shadowQuads = layer.prepareQuadList().stream().map(BookItemRenderer::shadowQuad).toList();
            pose.pushPose();
            layer.applyTransform(pose.last());
            submits.submitItem(pose, ItemDisplayContext.GUI, 15728880, OverlayTexture.NO_OVERLAY, 0,
                    layer.tintLayers().toIntArray(), shadowQuads, ItemStackRenderState.FoilType.NONE);
            pose.popPose();
        }
    }

    private static BakedQuad shadowQuad(BakedQuad quad) {
        var material = quad.materialInfo();
        var translucent = new BakedQuad.MaterialInfo(material.sprite(), material.layer(),
                RenderTypes.entityTranslucentCullItemTarget(material.sprite().atlasLocation()),
                material.tintIndex(), material.shade(), material.lightEmission(), material.ambientOcclusion());
        return new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(),
                quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(),
                quad.direction(), translucent, quad.bakedNormals(), quad.bakedColors());
    }

    @Override
    protected void blitTexture(State state, GuiRenderState gui) {
        var texture = TextureSetup.singleTexture(textureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
        gui.addBlitToCurrentLayer(new BlitRenderState(RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA, texture,
                state.pose(), state.x0(), state.y0(), state.x1(), state.y1(), 0, 1, 1, 0,
                ARGB.scaleRGB(BookTheme.lightColor(state.tint()), ARGB.alpha(state.tint())), state.scissorArea(), null));
    }

    @Override
    public void close() {
        super.close();
        if (lights != null) {
            lights.close();
            lights = null;
        }
    }
}
