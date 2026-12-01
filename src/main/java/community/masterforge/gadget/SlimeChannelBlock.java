package community.masterforge.gadget;

import community.masterforge.MasterForge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.item.ItemExpireEvent;

@EventBusSubscriber(modid = MasterForge.MOD_ID)
public final class SlimeChannelBlock extends Block {
    public static final EnumProperty<Direction> FLOW = EnumProperty.create("flow", Direction.class);
    private static final Direction[] DIRECTIONS = Direction.values();

    public SlimeChannelBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.FACING, Direction.DOWN).setValue(FLOW, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.FACING, FLOW);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        var support = context.getClickedFace().getOpposite();
        var player = context.getPlayer();
        var look = player == null ? Vec3.atLowerCornerOf(context.getHorizontalDirection().getUnitVec3i()) : player.getLookAngle();
        Direction direction = null;
        double best = Double.NEGATIVE_INFINITY;
        for(var candidate : DIRECTIONS) {
            if(candidate.getAxis() == support.getAxis()) continue;
            double score = look.dot(Vec3.atLowerCornerOf(candidate.getUnitVec3i()));
            if(score > best) {
                direction = candidate;
                best = score;
            }
        }
        return defaultBlockState().setValue(BlockStateProperties.FACING, support).setValue(FLOW, direction);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if(!level.isClientSide()) {
            var support = state.getValue(BlockStateProperties.FACING);
            var current = flow(state);
            var next = current.getOpposite();
            if(!player.isShiftKeyDown()) {
                int index = current.ordinal();
                do {
                    index = (index + 1) % DIRECTIONS.length;
                    next = DIRECTIONS[index];
                } while(next.getAxis() == support.getAxis());
            }
            level.setBlockAndUpdate(pos, state.setValue(FLOW, next));
        }
        return InteractionResult.SUCCESS;
    }

    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(BlockStateProperties.FACING, rotation.rotate(state.getValue(BlockStateProperties.FACING)))
            .setValue(FLOW, rotation.rotate(flow(state)));
    }

    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(BlockStateProperties.FACING, mirror.mirror(state.getValue(BlockStateProperties.FACING)))
            .setValue(FLOW, mirror.mirror(flow(state)));
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return volume(state.getValue(BlockStateProperties.FACING), 3);
    }

    @Override protected VoxelShape getEntityInsideCollisionShape(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return volume(state.getValue(BlockStateProperties.FACING), 8);
    }

    private static VoxelShape volume(Direction support, int thickness) {
        return switch(support) {
            case DOWN -> box(0, 0, 0, 16, thickness, 16);
            case UP -> box(0, 16 - thickness, 0, 16, 16, 16);
            case NORTH -> box(0, 0, 0, 16, 16, thickness);
            case SOUTH -> box(0, 0, 16 - thickness, 16, 16, 16);
            case WEST -> box(0, 0, 0, thickness, 16, 16);
            case EAST -> box(16 - thickness, 0, 0, 16, 16, 16);
        };
    }

    private static Direction flow(BlockState state) {
        var support = state.getValue(BlockStateProperties.FACING);
        var flow = state.getValue(FLOW);
        return support.getAxis() == flow.getAxis() ? (support.getAxis() == Direction.Axis.Y ? Direction.NORTH : Direction.UP) : flow;
    }

    @Override protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier applier, boolean precise) {
        if(level.hasNeighborSignal(pos) || entity.isSpectator() || entity.isPassenger()
            || level.isClientSide() && !entity.isLocalInstanceAuthoritative()) return;
        var direction = flow(state);
        boolean item = entity instanceof ItemEntity;
        double speed = item ? .015D : .01D;
        var motion = entity.getDeltaMovement();
        if(direction != Direction.DOWN && motion.y < 0) motion = new Vec3(motion.x, motion.y * .5D, motion.z);
        if(item && direction == Direction.UP) entity.setOnGround(false);
        Vec3 axis = Vec3.atLowerCornerOf(direction.getUnitVec3i());
        double boost = Math.clamp(.4D - motion.dot(axis), 0D, direction == Direction.UP ? speed * 3D : speed);
        entity.setDeltaMovement(motion.add(axis.scale(boost)));
        entity.clearFire();
        entity.resetFallDistance();
        entity.setAirSupply(entity.getMaxAirSupply());
    }

    @SubscribeEvent
    public static void extendItemLife(ItemExpireEvent event) {
        var item = event.getEntity();
        if(item.level().getBlockState(item.blockPosition()).getBlock() instanceof SlimeChannelBlock) {
            event.addExtraLife(100);
        }
    }
}
