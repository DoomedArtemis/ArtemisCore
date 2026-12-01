package de.artemis.artemiscore.worldgen;

import com.mojang.datafixers.util.Pair;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;

import java.util.ArrayList;
import java.util.List;

public final class CaveBiomeClimate {
    private CaveBiomeClimate() {
    }

    /** Reassigns the intersection with the target climate while preserving the source biome outside it. */
    public static List<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> replaceWithin(
            List<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> entries, ResourceKey<Biome> source,
            Climate.ParameterPoint target, ResourceKey<Biome> replacement) {
        List<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> result = new ArrayList<>();
        Climate.Parameter[] targetAxes = axes(target);
        for (var entry : entries) {
            if (!entry.getSecond().equals(source)) {
                result.add(entry);
                continue;
            }

            Climate.Parameter[] remaining = axes(entry.getFirst());
            Climate.Parameter[] overlap = intersect(remaining, targetAxes);
            if (overlap == null) {
                result.add(entry);
                continue;
            }

            long offset = entry.getFirst().offset();
            for (int i = 0; i < remaining.length; i++) {
                Climate.Parameter axis = remaining[i];
                Climate.Parameter inside = overlap[i];
                if (axis.min() < inside.min()) {
                    Climate.Parameter[] outside = remaining.clone();
                    outside[i] = new Climate.Parameter(axis.min(), inside.min() - 1);
                    result.add(Pair.of(point(outside, offset), entry.getSecond()));
                }
                if (axis.max() > inside.max()) {
                    Climate.Parameter[] outside = remaining.clone();
                    outside[i] = new Climate.Parameter(inside.max() + 1, axis.max());
                    result.add(Pair.of(point(outside, offset), entry.getSecond()));
                }
                remaining[i] = inside;
            }
            result.add(Pair.of(point(overlap, offset), replacement));
        }
        return result;
    }

    private static Climate.Parameter[] intersect(Climate.Parameter[] first, Climate.Parameter[] second) {
        Climate.Parameter[] intersection = new Climate.Parameter[first.length];
        for (int i = 0; i < first.length; i++) {
            long min = Math.max(first[i].min(), second[i].min());
            long max = Math.min(first[i].max(), second[i].max());
            if (min > max) {
                return null;
            }
            intersection[i] = new Climate.Parameter(min, max);
        }
        return intersection;
    }

    private static Climate.Parameter[] axes(Climate.ParameterPoint point) {
        return new Climate.Parameter[]{point.temperature(), point.humidity(), point.continentalness(),
                point.erosion(), point.depth(), point.weirdness()};
    }

    private static Climate.ParameterPoint point(Climate.Parameter[] axes, long offset) {
        return new Climate.ParameterPoint(axes[0], axes[1], axes[2], axes[3], axes[4], axes[5], offset);
    }
}
