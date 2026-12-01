package community.tinkers2.smeltery;

import community.tinkers2.Tinkers2;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public record FurnaceStructure(BlockPos center, BlockPos controller, List<BlockPos> tanks, List<BlockPos> drains, int height, int width, int depth) {
    public static final int MAX_HEIGHT = 256;
    static final int MAX_WIDTH = 60;
    private static final int DIAGNOSTIC_WIDTH = 7;
    public enum Problem { FLOOR, INTERIOR, WALL, FACING, CONTROLLER, DUPLICATE_CONTROLLER, TANK, DUPLICATE_TANK }
    public record Check(FurnaceStructure structure, Problem problem, BlockPos position, int errors) {}

    public BlockPos tank() { return tanks.getFirst(); }

    public static FurnaceStructure find(Level level, BlockPos port) { return inspect(level, port).structure(); }

    public static Check inspect(Level level, BlockPos port) {
        var state = level.getBlockState(port);
        var fallback = new Check(null, Problem.FLOOR, port.below(), Integer.MAX_VALUE);
        if(!state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) return fallback;
        boolean isController = state.is(Tinkers2.SMELTERY_CONTROLLER.get());
        if(!isController && !SearedTankEntity.isTank(state) && !state.is(Tinkers2.SMELTERY_DRAIN.get())) return fallback;
        Direction inward = state.getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite();
        if (isController) {
            var first = port.relative(inward);
            int down = 0;
            while (down < MAX_HEIGHT && level.hasChunkAt(first.below(down + 1))
                && level.isEmptyBlock(first.below(down + 1))) down++;
            var base = first.below(down);
            var left = inward.getCounterClockWise();
            var right = inward.getClockWise();
            if (brick(level, base.below())) {
                int sideBefore = airRun(level, base, left);
                int sideAfter = airRun(level, base, right);
                int forward = airRun(level, base, inward);
                int span = 1 + sideBefore + sideAfter;
                if (span <= MAX_WIDTH && forward < MAX_WIDTH) {
                    var a = base.relative(left, sideBefore);
                    var b = base.relative(right, sideAfter).relative(inward, forward);
                    int minX = Math.min(a.getX(), b.getX()), minZ = Math.min(a.getZ(), b.getZ());
                    var quick = validate(level, new BlockPos(minX, base.getY(), minZ),
                        1 + Math.abs(a.getX() - b.getX()), 1 + Math.abs(a.getZ() - b.getZ()), down + 1);
                    if (quick.structure() != null && quick.structure().controller().equals(port)) return quick;
                }
            }
        }
        Check best = fallback;
        for(Direction facing : isController ? new Direction[]{inward, inward.getOpposite()} : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
            Direction side = facing.getClockWise();
            for(int drop = 0; drop < MAX_HEIGHT; drop++) {
                for(int offset = 0; offset < DIAGNOSTIC_WIDTH; offset++) {
                    BlockPos corner = port.below(drop).relative(facing).relative(side, -offset);
                    if(!brick(level, corner.below())) continue;
                    for(int width = DIAGNOSTIC_WIDTH; width > offset; width--) {
                        for(int depth = DIAGNOSTIC_WIDTH; depth >= 1; depth--) {
                            BlockPos far = corner.relative(side, width - 1).relative(facing, depth - 1);
                            int minX = Math.min(corner.getX(), far.getX()), minZ = Math.min(corner.getZ(), far.getZ());
                            int sizeX = Math.abs(corner.getX() - far.getX()) + 1, sizeZ = Math.abs(corner.getZ() - far.getZ()) + 1;
                            var check = validate(level, new BlockPos(minX, corner.getY(), minZ), sizeX, sizeZ, drop + 1);
                            if(check.structure() != null && (!isController || facing == inward)) return check;
                            if(check.problem() != null && check.errors() < best.errors()) best = check;
                        }
                    }
                }
            }
        }
        return best;
    }

    private static int airRun(Level level, BlockPos origin, Direction direction) {
        for (int i = 1; i <= MAX_WIDTH; i++) {
            var next = origin.relative(direction, i);
            if (!level.hasChunkAt(next) || !level.isEmptyBlock(next)) return i - 1;
        }
        return MAX_WIDTH;
    }

    private static boolean brick(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(SearedMasonry.FULL_BLOCKS);
    }

    private static Check validate(Level level, BlockPos origin, int width, int depth, int requiredHeight) {
        if(!level.hasChunkAt(origin.offset(-1, 0, -1)) || !level.hasChunkAt(origin.offset(width, 0, depth))) {
            return new Check(null, Problem.WALL, origin, Integer.MAX_VALUE);
        }
        for (int cx = (origin.getX() - 1) >> 4; cx <= (origin.getX() + width) >> 4; cx++) {
            for (int cz = (origin.getZ() - 1) >> 4; cz <= (origin.getZ() + depth) >> 4; cz++) {
                if (!level.hasChunkAt(new BlockPos(cx << 4, origin.getY(), cz << 4))) {
                    return new Check(null, Problem.WALL, origin, Integer.MAX_VALUE);
                }
            }
        }
        BlockPos controller = null;
        List<BlockPos> tanks = new ArrayList<>();
        List<BlockPos> drains = new ArrayList<>();
        Problem first = null;
        BlockPos bad = origin;
        int errors = 0, wallMatches = 0;
        int height = 0;
        for(int y = -1; y < MAX_HEIGHT; y++) {
            int before = errors;
            BlockPos previousController = controller;
            int previousTankCount = tanks.size();
            int previousDrainCount = drains.size();
            for(int x = -1; x <= width; x++) {
                for(int z = -1; z <= depth; z++) {
                    boolean edgeX = x == -1 || x == width, edgeZ = z == -1 || z == depth;
                    if(edgeX && edgeZ || y == -1 && (edgeX || edgeZ)) continue;
                    BlockPos pos = origin.offset(x, y, z);
                    Problem issue = null;
                    var state = level.getBlockState(pos);
                    if(y == -1) {
                        if(!state.is(SearedMasonry.FULL_BLOCKS)) issue = Problem.FLOOR;
                    } else if(!edgeX && !edgeZ) {
                        if(!state.isAir()) issue = Problem.INTERIOR;
                    } else if(!state.is(SearedMasonry.FULL_BLOCKS) && !state.is(Tinkers2.SEARED_GLASS.get())) {
                        boolean control = state.is(Tinkers2.SMELTERY_CONTROLLER.get());
                        boolean fuel = SearedTankEntity.isTank(state);
                        boolean drain = state.is(Tinkers2.SMELTERY_DRAIN.get());
                        if(control || fuel || drain) {
                            Direction outward = edgeX ? (x == -1 ? Direction.WEST : Direction.EAST) : (z == -1 ? Direction.NORTH : Direction.SOUTH);
                            if(control && state.getValue(BlockStateProperties.HORIZONTAL_FACING) != outward) issue = Problem.FACING;
                            if(control) {
                                if(controller != null) issue = Problem.DUPLICATE_CONTROLLER;
                                controller = pos;
                            }
                            if(fuel && issue == null) tanks.add(pos);
                            if(drain) drains.add(pos);
                        } else issue = Problem.WALL;
                    }
                    if(y == 0 && (edgeX || edgeZ) && issue == null) wallMatches++;
                    if(issue != null) {
                        errors++;
                        if(first == null) { first = issue; bad = pos; }
                    }
                }
            }
            if(y >= requiredHeight && errors > before) {
                errors = before;
                controller = previousController;
                tanks.subList(previousTankCount, tanks.size()).clear();
                drains.subList(previousDrainCount, drains.size()).clear();
                break;
            }
            if(y >= 0) height++;
            if(y + 1 >= requiredHeight && errors > 0) break;
        }
        int score = errors * 4 - wallMatches;
        if(first != null && bad.getY() < origin.getY() + height) return new Check(null, first, bad, score);
        if(controller == null) return new Check(null, Problem.CONTROLLER, origin, score + 8);
        if(tanks.isEmpty()) return new Check(null, Problem.TANK, origin, score + 4);
        return new Check(new FurnaceStructure(origin, controller, List.copyOf(tanks), List.copyOf(drains), height, width, depth), null, origin, 0);
    }
}
