package de.artemis.artemiscore.book.client;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.gui.PictureInPictureRendererRegistration;
import org.joml.Matrix3x2f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Captures the two spreads and maps their facing pages onto a sheet hinged at the spine. */
final class BookPageTurn {
    private static final int SHEET_STRIPS = 24;
    private static final float CAMERA_DISTANCE = 820;
    private static List<PictureInPictureRendererRegistration<?>> renderers;

    private static List<PictureInPictureRendererRegistration<?>> pictureInPictureRenderers() {
        if (renderers == null) {
            renderers = ClientHooks.gatherPictureInPictureRenderers(List.of());
        }
        return renderers;
    }
    private final GuiRenderState captureState = new GuiRenderState();
    private GuiRenderer captureRenderer;
    private TextureTarget outgoing;
    private TextureTarget incoming;

    void capture(Consumer<GuiGraphicsExtractor> drawOutgoing, Consumer<GuiGraphicsExtractor> drawIncoming) {
        Minecraft minecraft = Minecraft.getInstance();
        RenderTarget main = minecraft.gameRenderer.mainRenderTarget();
        if (captureRenderer == null) {
            var game = minecraft.gameRenderer;
            captureRenderer = new GuiRenderer(captureState, game.featureRenderDispatcher(), pictureInPictureRenderers());
        }
        if (outgoing == null || outgoing.width != main.width || outgoing.height != main.height) {
            releaseTargets();
            GpuFormat format = main.getColorTexture().getFormat();
            GpuFormat depthFormat = main.getDepthTexture().getFormat();
            outgoing = new TextureTarget("Outgoing guidebook spread", main.width, main.height, format, depthFormat);
            incoming = new TextureTarget("Incoming guidebook spread", main.width, main.height, format, depthFormat);
        }
        RenderSystem.backupProjectionMatrix();
        try {
            capture(minecraft, outgoing, drawOutgoing);
            capture(minecraft, incoming, drawIncoming);
        } finally {
            minecraft.gameRenderer.mainRenderTarget = main;
            RenderSystem.restoreProjectionMatrix();
            captureState.reset();
        }
    }

    private void capture(Minecraft minecraft, TextureTarget target, Consumer<GuiGraphicsExtractor> draw) {
        RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(
                target.getColorTexture(), GuiRenderer.CLEAR_COLOR, target.getDepthTexture(), 0);
        minecraft.gameRenderer.mainRenderTarget = target;
        draw.accept(new GuiGraphicsExtractor(minecraft, captureState, -1, -1));
        captureRenderer.render();
        captureRenderer.endFrame();
    }

    void draw(GuiGraphicsExtractor graphics, int spine, int top, int bottom, int width, int direction, float progress) {
        float guiScale = Minecraft.getInstance().getWindow().getGuiScale();
        float uScale = guiScale / outgoing.width;
        float vScale = guiScale / outgoing.height;
        graphics.nextStratum();
        drawFlatPage(graphics, outgoing, spine, spine - direction * width, top, bottom, uScale, vScale);
        drawFlatPage(graphics, incoming, spine, spine + direction * width, top, bottom, uScale, vScale);
        graphics.nextStratum();

        float eased = progress * progress * (3 - 2 * progress);
        double angle = Math.PI * eased;
        boolean front = angle < Math.PI / 2;
        float middleY = (top + bottom) / 2f;
        float horizontal = direction * (float) Math.cos(angle);
        float lift = (float) Math.sin(angle);
        int textureDirection = front ? direction : -direction;
        List<Vertex> mesh = new ArrayList<>(4 * SHEET_STRIPS);
        for (int strip = 0; strip < SHEET_STRIPS; strip++) {
            float inner = width * strip / (float) SHEET_STRIPS;
            float outer = width * (strip + 1) / (float) SHEET_STRIPS;
            // Match the GUI pipeline's front-face winding on either side of the spine.
            float left = horizontal < 0 ? outer : inner;
            float right = horizontal < 0 ? inner : outer;
            mesh.add(sheetVertex(spine, middleY, left, top, horizontal, lift, textureDirection, uScale, vScale, width));
            mesh.add(sheetVertex(spine, middleY, left, bottom, horizontal, lift, textureDirection, uScale, vScale, width));
            mesh.add(sheetVertex(spine, middleY, right, bottom, horizontal, lift, textureDirection, uScale, vScale, width));
            mesh.add(sheetVertex(spine, middleY, right, top, horizontal, lift, textureDirection, uScale, vScale, width));
        }
        submit(graphics, front ? outgoing : incoming, mesh);
    }

    private static void drawFlatPage(GuiGraphicsExtractor graphics, TextureTarget texture, float spine, float edge,
                                     int top, int bottom, float uScale, float vScale) {
        float left = Math.min(spine, edge);
        float right = Math.max(spine, edge);
        submit(graphics, texture, List.of(
                new Vertex(left, top, left * uScale, 1 - top * vScale, 1),
                new Vertex(left, bottom, left * uScale, 1 - bottom * vScale, 1),
                new Vertex(right, bottom, right * uScale, 1 - bottom * vScale, 1),
                new Vertex(right, top, right * uScale, 1 - top * vScale, 1)));
    }

    private static Vertex sheetVertex(int spine, float middleY, float distance, int y, float horizontal, float lift,
                                      int textureDirection, float uScale, float vScale, int width) {
        float position = distance / width;
        float bend = 32 * position * (1 - position);
        float depth = (distance + bend) * lift;
        float perspective = CAMERA_DISTANCE / (CAMERA_DISTANCE - depth);
        float x = spine + distance * horizontal * perspective;
        float projectedY = middleY + (y - middleY) * perspective;
        float shade = 1 - lift * (0.25f - 0.16f * position);
        return new Vertex(x, projectedY, (spine + textureDirection * distance) * uScale, 1 - y * vScale, shade);
    }

    private static void submit(GuiGraphicsExtractor graphics, TextureTarget target, List<Vertex> vertices) {
        float minX = Float.POSITIVE_INFINITY;
        float minY = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY;
        float maxY = Float.NEGATIVE_INFINITY;
        for (Vertex vertex : vertices) {
            minX = Math.min(minX, vertex.x());
            minY = Math.min(minY, vertex.y());
            maxX = Math.max(maxX, vertex.x());
            maxY = Math.max(maxY, vertex.y());
        }
        var pose = new Matrix3x2f(graphics.pose());
        var bounds = new ScreenRectangle(Mth.floor(minX), Mth.floor(minY),
                Math.max(1, Mth.ceil(maxX) - Mth.floor(minX)), Mth.ceil(maxY) - Mth.floor(minY)).transformMaxBounds(pose);
        var texture = TextureSetup.singleTexture(target.getColorTextureView(),
                RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
        graphics.submitGuiElementRenderState(new PageMesh(pose, texture, List.copyOf(vertices), bounds));
    }

    private record Vertex(float x, float y, float u, float v, float shade) {}

    private record PageMesh(Matrix3x2f pose, TextureSetup textureSetup, List<Vertex> vertices, ScreenRectangle bounds)
            implements GuiElementRenderState {
        @Override
        public RenderPipeline pipeline() {
            return RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA;
        }

        @Override
        public ScreenRectangle scissorArea() {
            return null;
        }

        @Override
        public void buildVertices(VertexConsumer consumer) {
            for (Vertex vertex : vertices) {
                consumer.addVertexWith2DPose(pose, vertex.x(), vertex.y()).setUv(vertex.u(), vertex.v())
                        .setColor(vertex.shade(), vertex.shade(), vertex.shade(), 1);
            }
        }
    }

    void close() {
        releaseTargets();
        if (captureRenderer != null) {
            captureRenderer.close();
            captureRenderer = null;
        }
    }

    private void releaseTargets() {
        if (outgoing != null) {
            outgoing.destroyBuffers();
            incoming.destroyBuffers();
            outgoing = null;
            incoming = null;
        }
    }
}
