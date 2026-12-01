package community.masterforge.smeltery;

import community.masterforge.MasterForge;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

record ClosedFoundryStructure(BlockPos interior, int width, int height, int depth, List<BlockPos> tanks, List<BlockPos> drains) {
    static final int MAX_HEIGHT = 64;
    private static final int MAX_WIDTH = 9;
    static final int MAX_SLOTS = 9 + 3 * MAX_WIDTH * MAX_WIDTH * MAX_HEIGHT;
    private static final TagKey<Block> ROOF = TagKey.create(Registries.BLOCK,
        Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "seared_furnace_roof"));

    enum Layout { FURNACE, TANK }
    enum Problem { FACING, FLOOR, WALL, INTERIOR, ROOF, TANK, SIZE, UNLOADED }
    record Check(ClosedFoundryStructure structure, Problem problem, BlockPos position) {
        static Check failed(Problem problem, BlockPos position) { return new Check(null, problem, position); }
    }

    int slots() { return 9 + 3 * width * height * depth; }

    static Check inspect(Level level, BlockPos controller, Layout layout) {
        Direction inward = level.getBlockState(controller).getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite();
        var check = inspectFacing(level, controller, layout, inward);
        if(check.structure() == null && inspectFacing(level, controller, layout, inward.getOpposite()).structure() != null) {
            return Check.failed(Problem.FACING, controller);
        }
        return check;
    }

    private static Check inspectFacing(Level level, BlockPos controller, Layout layout, Direction inward) {
        BlockPos start = controller.relative(inward);
        if(!level.isEmptyBlock(start)) {
            if(!floorBlock(level.getBlockState(start), layout) || !level.isEmptyBlock(start.above())) {
                return Check.failed(Problem.FACING, start);
            }
            start = start.above();
        }

        Direction side = inward.getClockWise();
        BlockPos bottom = start;
        int down = 0;
        while(down < MAX_HEIGHT && !level.isOutsideBuildHeight(bottom.below()) && level.isEmptyBlock(bottom.below())) {
            bottom = bottom.below();
            down++;
        }
        int left = airDistance(level, bottom, side.getOpposite());
        int right = airDistance(level, bottom, side);
        int width = left + right + 1;
        int depth = airDistance(level, bottom, inward) + 1;
        if(width > MAX_WIDTH || depth > MAX_WIDTH || down == MAX_HEIGHT) return Check.failed(Problem.SIZE, bottom);

        BlockPos origin = bottom.relative(side, -left);
        var tanks = new ArrayList<BlockPos>();
        var drains = new ArrayList<BlockPos>();
        for(int x = -1; x <= width; x++) {
            for(int z = -1; z <= depth; z++) {
                BlockPos pos = at(origin, side, inward, x, -1, z);
                if(!level.hasChunkAt(pos)) return Check.failed(Problem.UNLOADED, pos);
                if(pos.equals(controller)) continue;
                var state = level.getBlockState(pos);
                boolean frame = edge(x, width) || edge(z, depth);
                if(layout == Layout.TANK && state.is(MasterForge.SMELTERY_DRAIN.get())) drains.add(pos);
                if(frame && layout == Layout.FURNACE) {
                    if(SearedTankEntity.isTank(state)) tanks.add(pos);
                } else if(frame ? !tankFrame(state) : !floorBlock(state, layout)) {
                    return Check.failed(Problem.FLOOR, pos);
                }
            }
        }

        for(int y = 0; y <= MAX_HEIGHT; y++) {
            BlockPos middle = origin.above(y);
            boolean roof = middle.getY() > controller.getY() && !level.isEmptyBlock(middle);
            if(level.isOutsideBuildHeight(middle) || (y == MAX_HEIGHT && !roof)) {
                return Check.failed(Problem.SIZE, middle);
            }
            if(!roof && y > 0 && middle.getY() > controller.getY()
                && emptyRing(level, origin, side, inward, width, depth, y)) return Check.failed(Problem.ROOF, middle);
            for(int x = -1; x <= width; x++) {
                for(int z = -1; z <= depth; z++) {
                    var pos = at(origin, side, inward, x, y, z);
                    var state = level.getBlockState(pos);
                    boolean sideX = edge(x, width);
                    boolean sideZ = edge(z, depth);
                    if(sideX || sideZ) {
                        if(pos.equals(controller)) continue;
                        if(layout == Layout.TANK) {
                            if(state.is(MasterForge.SMELTERY_DRAIN.get())) drains.add(pos);
                            if(roof && !tankFrame(state) && !partialRoof(state)) return Check.failed(Problem.ROOF, pos);
                            if(!roof && !tankWall(state)) return Check.failed(Problem.WALL, pos);
                        } else if((roof || sideX && sideZ) && SearedTankEntity.isTank(state)) {
                            tanks.add(pos);
                        } else if(!roof && !state.is(SearedMasonry.FULL_BLOCKS)) {
                            return Check.failed(Problem.WALL, pos);
                        }
                    } else if(roof) {
                        if(layout == Layout.TANK && state.is(MasterForge.SMELTERY_DRAIN.get())) drains.add(pos);
                        if(!(partialRoof(state) || (layout == Layout.TANK ? tankWall(state) : state.is(SearedMasonry.FULL_BLOCKS)))) {
                            return Check.failed(Problem.ROOF, pos);
                        }
                    } else if(!state.isAir()) {
                        return Check.failed(Problem.INTERIOR, pos);
                    }
                }
            }
            if(roof) {
                if(layout == Layout.FURNACE && tanks.isEmpty()) return Check.failed(Problem.TANK, controller);
                BlockPos far = at(origin, side, inward, width - 1, 0, depth - 1);
                BlockPos min = new BlockPos(Math.min(origin.getX(), far.getX()), origin.getY(), Math.min(origin.getZ(), far.getZ()));
                return new Check(new ClosedFoundryStructure(min, Math.abs(far.getX() - origin.getX()) + 1,
                    y, Math.abs(far.getZ() - origin.getZ()) + 1, List.copyOf(tanks), List.copyOf(drains)), null, controller);
            }
        }
        return Check.failed(Problem.ROOF, origin.above(MAX_HEIGHT));
    }

    private static boolean emptyRing(Level level, BlockPos origin, Direction side, Direction inward,
                                     int width, int depth, int y) {
        for(int x = -1; x <= width; x++) {
            if(!level.isEmptyBlock(at(origin, side, inward, x, y, -1))
                || !level.isEmptyBlock(at(origin, side, inward, x, y, depth))) return false;
        }
        for(int z = 0; z < depth; z++) {
            if(!level.isEmptyBlock(at(origin, side, inward, -1, y, z))
                || !level.isEmptyBlock(at(origin, side, inward, width, y, z))) return false;
        }
        return true;
    }

    private static boolean floorBlock(BlockState state, Layout layout) {
        return layout == Layout.FURNACE ? state.is(SearedMasonry.FULL_BLOCKS)
            : tankFrame(state) || state.is(MasterForge.SEARED_GLASS.get());
    }

    private static boolean tankWall(BlockState state) {
        return floorBlock(state, Layout.TANK) || SearedTankEntity.isTank(state);
    }

    private static boolean tankFrame(BlockState state) {
        return state.is(SearedMasonry.FULL_BLOCKS) || state.is(MasterForge.SMELTERY_DRAIN.get());
    }

    private static boolean partialRoof(BlockState state) {
        if(!state.is(ROOF)) return false;
        if(state.hasProperty(BlockStateProperties.SLAB_TYPE)) {
            return state.getValue(BlockStateProperties.SLAB_TYPE) == SlabType.BOTTOM;
        }
        return state.hasProperty(BlockStateProperties.HALF) && state.getValue(BlockStateProperties.HALF) == Half.BOTTOM;
    }

    private static int airDistance(Level level, BlockPos origin, Direction direction) {
        int count = 0;
        while(count < MAX_WIDTH && level.isEmptyBlock(origin.relative(direction, count + 1))) count++;
        return count;
    }

    private static boolean edge(int coordinate, int size) { return coordinate == -1 || coordinate == size; }

    private static BlockPos at(BlockPos origin, Direction side, Direction inward, int x, int y, int z) {
        return origin.relative(side, x).relative(inward, z).above(y);
    }
}
