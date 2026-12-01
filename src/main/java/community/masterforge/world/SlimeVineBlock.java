package community.masterforge.world;

import community.masterforge.MasterForge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import org.jspecify.annotations.Nullable;

public final class SlimeVineBlock extends VineBlock {
    private static final int MAX_HANGING_LENGTH = 4;

    public SlimeVineBlock(Properties properties) {
        super(properties);
    }

    private boolean hasHangingSupport(LevelReader level, BlockPos position) {
        BlockPos above = position.above();
        BlockState support = level.getBlockState(above);
        return support.is(this) || support.is(MasterForge.BLUE_SLIME_FOLIAGE.get())
            || support.is(MasterForge.PURPLE_SLIME_FOLIAGE.get()) || support.isFaceSturdy(level, above, Direction.DOWN);
    }

    @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos position) {
        return state.getValue(UP) && hasHangingSupport(level, position) || super.canSurvive(state, level, position);
    }

    @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
            BlockPos position, Direction side, BlockPos neighbor, BlockState neighborState, RandomSource random) {
        if(state.getValue(UP) && hasHangingSupport(level, position)) return state;
        return super.updateShape(state, level, ticks, position, side, neighbor, neighborState, random);
    }

    @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        if(context.getClickedFace() == Direction.DOWN && hasHangingSupport(context.getLevel(), context.getClickedPos())) {
            return defaultBlockState().setValue(UP, true);
        }
        return super.getStateForPlacement(context);
    }

    @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos position, RandomSource random) {
        if(!level.getGameRules().get(GameRules.SPREAD_VINES) || random.nextInt(4) != 0) return;
        BlockPos below = position.below();
        if(!level.isInsideBuildHeight(below) || !level.isEmptyBlock(below)) return;
        for(int offset = 1; offset < MAX_HANGING_LENGTH; offset++) {
            if(!level.getBlockState(position.above(offset)).is(this)) {
                level.setBlockAndUpdate(below, defaultBlockState().setValue(UP, true));
                return;
            }
        }
    }
}
