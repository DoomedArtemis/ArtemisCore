package de.artemis.artemiscore.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

public final class CavePlacement {
    private CavePlacement() {
    }

    public static boolean isReplaceableHost(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD) && !state.hasBlockEntity()
                && state.getFluidState().isEmpty();
    }

    public static boolean hasAirClearance(BlockGetter level, BlockPos start, Direction direction, int length) {
        BlockPos.MutableBlockPos cursor = start.mutable();
        for (int i = 0; i < length; i++, cursor.move(direction)) {
            if (!level.getBlockState(cursor).isAir()) {
                return false;
            }
        }
        return true;
    }
}
