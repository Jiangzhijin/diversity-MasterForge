package community.masterforge.smeltery;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

public final class SearedGlassBlock extends TransparentBlock {
    private static final Map<Direction, BooleanProperty> EDGES = Map.of(
        Direction.NORTH, BlockStateProperties.NORTH, Direction.SOUTH, BlockStateProperties.SOUTH,
        Direction.EAST, BlockStateProperties.EAST, Direction.WEST, BlockStateProperties.WEST,
        Direction.UP, BlockStateProperties.UP, Direction.DOWN, BlockStateProperties.DOWN);

    public SearedGlassBlock(Properties properties) {
        super(properties);
        var state = stateDefinition.any();
        for(var edge : EDGES.values()) state = state.setValue(edge, false);
        registerDefaultState(state);
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        EDGES.values().forEach(builder::add);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return connected(defaultBlockState(), context.getLevel(), context.getClickedPos());
    }

    private BlockState connected(BlockState state, BlockGetter level, BlockPos pos) {
        for(var edge : EDGES.entrySet()) {
            var neighbor = level.getBlockState(pos.relative(edge.getKey()));
            state = state.setValue(edge.getValue(), neighbor.is(this));
        }
        return state;
    }

    @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // Older saves contain glass without connection properties. Refresh in the normal block tick.
        var connections = connected(state, level, pos);
        if(connections != state) level.setBlockAndUpdate(pos, connections);
    }

    @Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
            BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        return state.setValue(EDGES.get(direction), neighbor.is(this));
    }

    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        var result = state;
        for(var edge : EDGES.entrySet()) {
            result = result.setValue(EDGES.get(rotation.rotate(edge.getKey())), state.getValue(edge.getValue()));
        }
        return result;
    }

    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        var result = state;
        for(var edge : EDGES.entrySet()) {
            result = result.setValue(EDGES.get(mirror.mirror(edge.getKey())), state.getValue(edge.getValue()));
        }
        return result;
    }
}
