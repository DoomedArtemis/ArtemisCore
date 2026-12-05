package de.artemis.artemiscore.book.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;

/** Captures the two spreads and maps their facing pages onto a sheet hinged at the spine. */
final class BookPageTurn {
    private static final int SHEET_STRIPS = 24;
    private static final float CAMERA_DISTANCE = 820;

    private TextureTarget outgoing;
    private TextureTarget incoming;

    void capture(GuiGraphics graphics, Runnable drawOutgoing, Runnable drawIncoming) {
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        graphics.flush();
        try {
            if (outgoing == null || outgoing.width != main.width || outgoing.height != main.height) {
                release();
                outgoing = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
                incoming = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
            }
            capture(graphics, outgoing, drawOutgoing);
            capture(graphics, incoming, drawIncoming);
        } finally {
            main.bindWrite(true);
        }
    }

    private static void capture(GuiGraphics graphics, TextureTarget target, Runnable draw) {
        target.clear(Minecraft.ON_OSX);
        target.bindWrite(true);
        draw.run();
        graphics.flush();
    }

    void draw(GuiGraphics graphics, int spine, int top, int bottom, int width, int direction, float progress) {
        graphics.flush();
        float guiScale = (float) Minecraft.getInstance().getWindow().getGuiScale();
        float uScale = guiScale / outgoing.width;
        float vScale = guiScale / outgoing.height;
        float stationaryEdge = spine - direction * width;
        float revealedEdge = spine + direction * width;
        Matrix4f pose = graphics.pose().last().pose();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        try {
            drawFlatPage(pose, outgoing, spine, stationaryEdge, top, bottom, uScale, vScale);
            drawFlatPage(pose, incoming, spine, revealedEdge, top, bottom, uScale, vScale);

            float eased = progress * progress * (3 - 2 * progress);
            double angle = Math.PI * eased;
            boolean front = angle < Math.PI / 2;
            RenderSystem.setShaderTexture(0, (front ? outgoing : incoming).getColorTextureId());
            BufferBuilder mesh = Tesselator.getInstance().getBuilder();
            mesh.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            float middleY = (top + bottom) / 2f;
            float horizontal = direction * (float) Math.cos(angle);
            float lift = (float) Math.sin(angle);
            int textureDirection = front ? direction : -direction;
            for (int strip = 0; strip < SHEET_STRIPS; strip++) {
                float inner = width * strip / (float) SHEET_STRIPS;
                float outer = width * (strip + 1) / (float) SHEET_STRIPS;
                sheetVertex(mesh, pose, spine, middleY, inner, top, horizontal, lift, textureDirection, uScale, vScale, width);
                sheetVertex(mesh, pose, spine, middleY, inner, bottom, horizontal, lift, textureDirection, uScale, vScale, width);
                sheetVertex(mesh, pose, spine, middleY, outer, bottom, horizontal, lift, textureDirection, uScale, vScale, width);
                sheetVertex(mesh, pose, spine, middleY, outer, top, horizontal, lift, textureDirection, uScale, vScale, width);
            }
            BufferUploader.drawWithShader(mesh.end());
        } finally {
            RenderSystem.disableBlend();
            RenderSystem.enableCull();
            RenderSystem.enableDepthTest();
        }
    }

    private static void drawFlatPage(Matrix4f pose, TextureTarget texture, float spine, float edge, int top, int bottom,
                                     float uScale, float vScale) {
        RenderSystem.setShaderTexture(0, texture.getColorTextureId());
        BufferBuilder mesh = Tesselator.getInstance().getBuilder();
        mesh.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        vertex(mesh, pose, spine, top, 0, spine * uScale, 1 - top * vScale, 1);
        vertex(mesh, pose, spine, bottom, 0, spine * uScale, 1 - bottom * vScale, 1);
        vertex(mesh, pose, edge, bottom, 0, edge * uScale, 1 - bottom * vScale, 1);
        vertex(mesh, pose, edge, top, 0, edge * uScale, 1 - top * vScale, 1);
        BufferUploader.drawWithShader(mesh.end());
    }

    private static void sheetVertex(BufferBuilder mesh, Matrix4f pose, int spine, float middleY, float distance, int y,
                                    float horizontal, float lift, int textureDirection, float uScale, float vScale,
                                    int width) {
        float position = distance / width;
        float bend = 32 * position * (1 - position);
        float depth = (distance + bend) * lift;
        float perspective = CAMERA_DISTANCE / (CAMERA_DISTANCE - depth);
        float x = spine + distance * horizontal * perspective;
        float projectedY = middleY + (y - middleY) * perspective;
        float shade = 1 - lift * (0.25f - 0.16f * position);
        vertex(mesh, pose, x, projectedY, depth, (spine + textureDirection * distance) * uScale,
                1 - y * vScale, shade);
    }

    private static void vertex(BufferBuilder mesh, Matrix4f pose, float x, float y, float z, float u, float v,
                               float shade) {
        mesh.vertex(pose, x, y, z).uv(u, v).color(shade, shade, shade, 1).endVertex();
    }

    void close() {
        if (outgoing != null) {
            release();
            Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
        }
    }

    private void release() {
        if (outgoing != null) {
            outgoing.destroyBuffers();
            incoming.destroyBuffers();
            outgoing = null;
            incoming = null;
        }
    }
}
