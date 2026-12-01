package de.artemis.artemiscore.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Builds a VoxelShape straight from a block model's own "elements", so block classes don't need
 * to hand-tune Block.box(...) coordinates that duplicate the model geometry. Reads the model JSON
 * directly off the classpath (not through the resource-pack system), so it's safe to call from a
 * static field initializer at class-load time. Does not resolve parent models - the referenced
 * model must declare its own "elements".
 */
public final class ModelShapes {
    private ModelShapes() {
    }

    public static VoxelShape fromBlockModel(ResourceLocation model) {
        String path = "assets/" + model.getNamespace() + "/models/" + model.getPath() + ".json";
        try (InputStream stream = ModelShapes.class.getClassLoader().getResourceAsStream(path)) {
            if (stream == null) {
                throw new IllegalArgumentException("No block model found at " + path);
            }
            JsonObject root;
            try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                root = JsonParser.parseReader(reader).getAsJsonObject();
            }
            return fromElements(root);
        } catch (IOException e) {
            throw new IllegalArgumentException("Failed to read block model " + model, e);
        }
    }

    private static VoxelShape fromElements(JsonObject root) {
        JsonElement elementsElement = root.get("elements");
        if (elementsElement == null || !elementsElement.isJsonArray()) {
            throw new IllegalArgumentException("Block model has no \"elements\" to derive a shape from");
        }

        VoxelShape shape = Shapes.empty();
        for (JsonElement elementJson : elementsElement.getAsJsonArray()) {
            shape = Shapes.joinUnoptimized(shape, elementToShape(elementJson.getAsJsonObject()), BooleanOp.OR);
        }
        return shape.optimize();
    }

    private static VoxelShape elementToShape(JsonObject element) {
        double[] from = vec(element.getAsJsonArray("from"));
        double[] to = vec(element.getAsJsonArray("to"));

        AABB box = new AABB(
                Math.min(from[0], to[0]) / 16.0, Math.min(from[1], to[1]) / 16.0, Math.min(from[2], to[2]) / 16.0,
                Math.max(from[0], to[0]) / 16.0, Math.max(from[1], to[1]) / 16.0, Math.max(from[2], to[2]) / 16.0);

        if (element.has("rotation")) {
            box = rotate(box, element.getAsJsonObject("rotation"));
        }

        return Shapes.create(box);
    }

    private static AABB rotate(AABB box, JsonObject rotation) {
        double[] origin = vec(rotation.getAsJsonArray("origin"));
        Direction.Axis axis = Direction.Axis.byName(rotation.get("axis").getAsString());
        double angle = Math.toRadians(rotation.get("angle").getAsDouble());
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);

        double minX = Double.POSITIVE_INFINITY, minY = Double.POSITIVE_INFINITY, minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY, maxZ = Double.NEGATIVE_INFINITY;

        for (int cx = 0; cx < 2; cx++) {
            for (int cy = 0; cy < 2; cy++) {
                for (int cz = 0; cz < 2; cz++) {
                    double x = (cx == 0 ? box.minX : box.maxX) * 16.0 - origin[0];
                    double y = (cy == 0 ? box.minY : box.maxY) * 16.0 - origin[1];
                    double z = (cz == 0 ? box.minZ : box.maxZ) * 16.0 - origin[2];

                    double rx = x;
                    double ry = y;
                    double rz = z;
                    switch (axis) {
                        case X -> {
                            ry = y * cos - z * sin;
                            rz = y * sin + z * cos;
                        }
                        case Y -> {
                            rx = x * cos + z * sin;
                            rz = -x * sin + z * cos;
                        }
                        case Z -> {
                            rx = x * cos - y * sin;
                            ry = x * sin + y * cos;
                        }
                    }

                    double worldX = (rx + origin[0]) / 16.0;
                    double worldY = (ry + origin[1]) / 16.0;
                    double worldZ = (rz + origin[2]) / 16.0;

                    minX = Math.min(minX, worldX);
                    minY = Math.min(minY, worldY);
                    minZ = Math.min(minZ, worldZ);
                    maxX = Math.max(maxX, worldX);
                    maxY = Math.max(maxY, worldY);
                    maxZ = Math.max(maxZ, worldZ);
                }
            }
        }

        return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
    }

    private static double[] vec(JsonArray array) {
        return new double[] {array.get(0).getAsDouble(), array.get(1).getAsDouble(), array.get(2).getAsDouble()};
    }
}
