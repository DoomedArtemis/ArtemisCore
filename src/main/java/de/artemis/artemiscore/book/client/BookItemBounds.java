package de.artemis.artemiscore.book.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.BitSet;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

/** Measures the opaque texels of baked models in their GUI pose. */
final class BookItemBounds {
    private static final int CACHE_LIMIT = 1024;
    private static final Map<Object, Offset> OFFSETS = new HashMap<>();
    private static final Offset CENTERED = new Offset(0, 0);
    private static final Map<TextureAtlasSprite, SpriteMask> MASKS = new IdentityHashMap<>();

    record Offset(float x, float y) {}

    private record SpriteMask(int width, int height, BitSet visible) {
        private SpriteMask(TextureAtlasSprite sprite) {
            this(sprite.contents().width(), sprite.contents().height(), new BitSet());
            sprite.contents().getUniqueFrames().forEach(frame -> {
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        if (!sprite.contents().isTransparent(frame, x, y)) {
                            visible.set(y * width + x);
                        }
                    }
                }
            });
        }
    }

    private static final class Bounds {
        private float minX = Float.POSITIVE_INFINITY;
        private float minY = Float.POSITIVE_INFINITY;
        private float maxX = Float.NEGATIVE_INFINITY;
        private float maxY = Float.NEGATIVE_INFINITY;

        private void add(float x1, float y1, float x2, float y2) {
            minX = Math.min(minX, x1);
            minY = Math.min(minY, y1);
            maxX = Math.max(maxX, x2);
            maxY = Math.max(maxY, y2);
        }

        private Offset offset() {
            return Float.isFinite(minX) ? new Offset(-(minX + maxX) / 2, -(minY + maxY) / 2) : CENTERED;
        }
    }

    private BookItemBounds() {}

    static void clear() {
        OFFSETS.clear();
        MASKS.clear();
    }

    static Offset offset(TrackingItemStackRenderState model) {
        if (model.isAnimated()) {
            return measure(model);
        }
        if (OFFSETS.size() >= CACHE_LIMIT) {
            OFFSETS.clear();
        }
        return OFFSETS.computeIfAbsent(model.getModelIdentity(), key -> measure(model));
    }

    private static Offset measure(TrackingItemStackRenderState model) {
        Bounds bounds = new Bounds();
        PoseStack gui = new PoseStack();
        gui.scale(16, -16, 16);
        for (int i = 0; i < model.activeLayerCount; i++) {
            var layer = model.layers[i];
            gui.pushPose();
            layer.applyTransform(gui.last());
            for (BakedQuad quad : layer.prepareQuadList()) {
                includeQuad(bounds, gui.last().pose(), quad);
            }
            gui.popPose();
        }
        return bounds.offset();
    }

    private static void includeQuad(Bounds bounds, Matrix4f pose, BakedQuad quad) {
        TextureAtlasSprite sprite = quad.materialInfo().sprite();
        SpriteMask mask = MASKS.computeIfAbsent(sprite, SpriteMask::new);
        float[] u = new float[4];
        float[] v = new float[4];
        Vector3f[] position = new Vector3f[4];
        float minU = mask.width();
        float minV = mask.height();
        float maxU = 0;
        float maxV = 0;
        for (int i = 0; i < 4; i++) {
            long uv = quad.packedUV(i);
            u[i] = (UVPair.unpackU(uv) - sprite.getU0()) * mask.width() / (sprite.getU1() - sprite.getU0());
            v[i] = (UVPair.unpackV(uv) - sprite.getV0()) * mask.height() / (sprite.getV1() - sprite.getV0());
            minU = Math.min(minU, u[i]);
            minV = Math.min(minV, v[i]);
            maxU = Math.max(maxU, u[i]);
            maxV = Math.max(maxV, v[i]);
            position[i] = pose.transformPosition(quad.position(i), new Vector3f());
        }

        float firstU = u[1] - u[0];
        float firstV = v[1] - v[0];
        float secondU = u[3] - u[0];
        float secondV = v[3] - v[0];
        float determinant = firstU * secondV - firstV * secondU;
        if (Math.abs(determinant) < 0.0001f) {
            return;
        }
        float firstX = position[1].x - position[0].x;
        float firstY = position[1].y - position[0].y;
        float secondX = position[3].x - position[0].x;
        float secondY = position[3].y - position[0].y;
        float xu = (firstX * secondV - secondX * firstV) / determinant;
        float xv = (secondX * firstU - firstX * secondU) / determinant;
        float yu = (firstY * secondV - secondY * firstV) / determinant;
        float yv = (secondY * firstU - firstY * secondU) / determinant;
        float originX = position[0].x - xu * u[0] - xv * v[0];
        float originY = position[0].y - yu * u[0] - yv * v[0];

        for (int y = Math.max(0, Mth.floor(minV)); y < Math.min(mask.height(), Mth.ceil(maxV)); y++) {
            for (int x = Math.max(0, Mth.floor(minU)); x < Math.min(mask.width(), Mth.ceil(maxU)); x++) {
                if (!mask.visible().get(y * mask.width() + x)) {
                    continue;
                }
                float left = Math.max(x, minU);
                float top = Math.max(y, minV);
                float right = Math.min(x + 1, maxU);
                float bottom = Math.min(y + 1, maxV);
                bounds.add(originX + xu * (xu >= 0 ? left : right) + xv * (xv >= 0 ? top : bottom),
                        originY + yu * (yu >= 0 ? left : right) + yv * (yv >= 0 ? top : bottom),
                        originX + xu * (xu >= 0 ? right : left) + xv * (xv >= 0 ? bottom : top),
                        originY + yu * (yu >= 0 ? right : left) + yv * (yv >= 0 ? bottom : top));
            }
        }
    }
}
