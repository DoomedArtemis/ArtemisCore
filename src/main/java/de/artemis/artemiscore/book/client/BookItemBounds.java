package de.artemis.artemiscore.book.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.ForgeHooksClient;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.BitSet;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

/** Measures the opaque texels of baked models in their GUI pose. */
final class BookItemBounds {
    private static final Offset CENTERED = new Offset(0, 0);
    private static final int CACHE_LIMIT = 1024;
    private static final Map<ModelKey, Offset> OFFSETS = new HashMap<>();
    private static final Map<TextureAtlasSprite, SpriteMask> MASKS = new IdentityHashMap<>();

    record Offset(float x, float y) {}

    private record ModelKey(BakedModel model, Item item, CompoundTag tag, int count) {}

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

    static Offset offset(BakedModel model, ItemStack stack) {
        ModelKey key = new ModelKey(model, stack.getItem(), stack.getTag() == null ? null : stack.getTag().copy(), stack.getCount());
        Offset cached = OFFSETS.get(key);
        if (cached != null) {
            return cached;
        }
        if (OFFSETS.size() >= CACHE_LIMIT) {
            OFFSETS.clear();
        }
        Offset measured = measure(model, stack);
        OFFSETS.put(key, measured);
        return measured;
    }

    private static Offset measure(BakedModel model, ItemStack stack) {
        PoseStack gui = new PoseStack();
        gui.scale(16, -16, 16);
        BakedModel transformed = ForgeHooksClient.handleCameraTransforms(gui, model, ItemDisplayContext.GUI, false);
        if (transformed.isCustomRenderer()) {
            return CENTERED;
        }
        gui.translate(-0.5f, -0.5f, -0.5f);
        Matrix4f pose = gui.last().pose();
        Bounds bounds = new Bounds();
        RandomSource random = RandomSource.create(42);
        for (BakedModel pass : transformed.getRenderPasses(stack, true)) {
            for (Direction face : Direction.values()) {
                random.setSeed(42);
                for (BakedQuad quad : pass.getQuads(null, face, random)) {
                    includeQuad(bounds, pose, quad);
                }
            }
            random.setSeed(42);
            for (BakedQuad quad : pass.getQuads(null, null, random)) {
                includeQuad(bounds, pose, quad);
            }
        }
        return bounds.offset();
    }

    private static void includeQuad(Bounds bounds, Matrix4f pose, BakedQuad quad) {
        TextureAtlasSprite sprite = quad.getSprite();
        SpriteMask mask = MASKS.computeIfAbsent(sprite, SpriteMask::new);
        int[] data = quad.getVertices();
        int stride = data.length / 4;
        float[] u = new float[4];
        float[] v = new float[4];
        Vector3f[] position = new Vector3f[4];
        float minU = mask.width();
        float minV = mask.height();
        float maxU = 0;
        float maxV = 0;
        for (int i = 0; i < 4; i++) {
            int vertex = stride * i;
            u[i] = (Float.intBitsToFloat(data[vertex + 4]) - sprite.getU0()) * mask.width() / (sprite.getU1() - sprite.getU0());
            v[i] = (Float.intBitsToFloat(data[vertex + 5]) - sprite.getV0()) * mask.height() / (sprite.getV1() - sprite.getV0());
            minU = Math.min(minU, u[i]);
            minV = Math.min(minV, v[i]);
            maxU = Math.max(maxU, u[i]);
            maxV = Math.max(maxV, v[i]);
            position[i] = pose.transformPosition(Float.intBitsToFloat(data[vertex]), Float.intBitsToFloat(data[vertex + 1]),
                    Float.intBitsToFloat(data[vertex + 2]), new Vector3f());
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
