package community.masterforge.smeltery;

import community.masterforge.MasterForge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.redstone.Orientation;
import org.jspecify.annotations.Nullable;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.resource.ResourceStack;
import net.neoforged.neoforge.transfer.fluid.FluidUtil;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

public final class FoundryPortBlock extends Block implements EntityBlock {
    private static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    private static final java.util.Map<Direction, net.minecraft.world.phys.shapes.VoxelShape> FAUCET_SHAPES =
        net.minecraft.world.phys.shapes.Shapes.rotateHorizontal(net.minecraft.world.phys.shapes.Shapes.or(
            box(3, 3, 15, 13, 11, 16), box(4, 4, 10, 12, 6, 15),
            box(4, 6, 10, 6, 10.5, 15), box(10, 6, 10, 12, 10.5, 15),
            box(5, 3.5, 11, 11, 4, 15)));

    @Override protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state, BlockGetter level,
            BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext context) {
        return state.is(MasterForge.FAUCET.get()) ? FAUCET_SHAPES.get(state.getValue(BlockStateProperties.HORIZONTAL_FACING))
            : super.getShape(state, level, pos, context);
    }

    public FoundryPortBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH).setValue(POWERED, false));
    }


    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING, POWERED);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        if(this == MasterForge.FAUCET.get() && context.getClickedFace().getAxis().isHorizontal()) {
            facing = context.getClickedFace();
        }
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
    }

    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(BlockStateProperties.HORIZONTAL_FACING, rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (state.is(MasterForge.FAUCET.get())) {
            if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof FaucetEntity faucet) {
                for (Metal metal : Metal.values()) {
                    if (metal.hasIngotCast() && (stack.is(metal.ingot()) || stack.is(net.minecraft.tags.TagKey.create(
                        net.minecraft.core.registries.Registries.ITEM,
                        net.minecraft.resources.Identifier.fromNamespaceAndPath("c", "ingots/" + metal.id()))))) {
                        faucet.setFilter(server, MoltenFluids.resource(metal));
                        player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable(
                            "message.masterforge.faucet_filter", stack.getHoverName()));
                        return InteractionResult.SUCCESS;
                    }
                }
            }
        }
        if(SearedTankEntity.isTank(state) && (stack.is(Items.LAVA_BUCKET) || stack.is(Items.BUCKET))) {
            if(level instanceof ServerLevel && level.getBlockEntity(pos) instanceof SearedTankEntity tank) {
                if(!FluidUtil.interactWithFluidHandler(player, hand, pos, tank.fluids(), null)) {
                    FoundryBlock.hint(player, "tank_amount", tank.amount(), SearedTankEntity.CAPACITY);
                }
            }
            return InteractionResult.SUCCESS;
        }
        if(state.is(MasterForge.SMELTERY_DRAIN.get()) && stack.getItem() instanceof net.minecraft.world.item.BucketItem) {
            if(level instanceof ServerLevel) {
                var handler = fluidAt(level, pos);
                if(handler == null || !FluidUtil.interactWithFluidHandler(player, hand, pos, handler, null)) {
                    FoundryBlock.hint(player, "cannot_pour");
                }
            }
            return InteractionResult.SUCCESS;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        if(state.is(MasterForge.FAUCET.get())) return new FaucetEntity(pos, state);
        return SearedTankEntity.isTank(state) ? new SearedTankEntity(pos, state) : null;
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if(level.isClientSide() || type != MasterForge.FAUCET_ENTITY.get()) return null;
        return (world, pos, block, entity) -> {
            if(world instanceof ServerLevel server && entity instanceof FaucetEntity faucet) faucet.tick(server);
        };
    }

    @Override protected boolean hasAnalogOutputSignal(BlockState state) { return SearedTankEntity.isTank(state); }

    @Override protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof SearedTankEntity tank ? tank.amount() * 15 / SearedTankEntity.CAPACITY : 0;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if(SearedTankEntity.isTank(state)) {
            if(level instanceof ServerLevel && level.getBlockEntity(pos) instanceof SearedTankEntity tank) {
                FoundryBlock.hint(player, "tank_amount", tank.amount(), SearedTankEntity.CAPACITY);
            }
            return InteractionResult.SUCCESS;
        }
        if(!state.is(MasterForge.FAUCET.get())) return InteractionResult.PASS;
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof FaucetEntity faucet) {
            if (player.isShiftKeyDown()) {
                faucet.setFilter(server, FluidResource.EMPTY);
                player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.masterforge.faucet_unfiltered"));
            } else if (!faucet.toggle(server)) FoundryBlock.hint(player, "cannot_pour");
        }
        return InteractionResult.SUCCESS;
    }

    @Override public boolean shouldRedstoneWireConnectTo(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction direction) {
        return state.is(MasterForge.FAUCET.get()) || super.shouldRedstoneWireConnectTo(state, level, pos, direction);
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
        if(!oldState.is(state.getBlock())) updateFaucetPower(state, level, pos);
    }

    @Override protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                             @Nullable Orientation orientation, boolean moving) {
        updateFaucetPower(state, level, pos);
    }

    private void updateFaucetPower(BlockState state, Level level, BlockPos pos) {
        if(!(level instanceof ServerLevel server) || !state.is(MasterForge.FAUCET.get())) return;
        boolean powered = server.hasNeighborSignal(pos);
        if(state.getValue(POWERED) == powered) return;
        server.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);

    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if(state.is(MasterForge.FAUCET.get()) && level.getBlockEntity(pos) instanceof FaucetEntity faucet) faucet.toggle(level);
    }

    public static net.neoforged.neoforge.transfer.ResourceHandler<net.neoforged.neoforge.transfer.fluid.FluidResource>
            fluidAt(Level level, BlockPos pos) {
        var controller = FoundryDrainLinks.controllerAt(level, pos);
        if(controller instanceof TinkerTankEntity tank) return tank.fluids();
        return controller instanceof SmelteryEntity smeltery ? smeltery.liquids() : null;
    }

    private record Outlet(ResourceHandler<FluidResource> handler, @Nullable SmelteryEntity smeltery) {}

    private static @Nullable Outlet outlet(Level level, BlockPos pos, Direction facing, boolean strict) {
        BlockPos attached = pos.relative(facing.getOpposite());
        if(!level.getBlockState(attached).is(MasterForge.SMELTERY_DRAIN.get())) {
            var capability = level.getCapability(Capabilities.Fluid.BLOCK, attached, facing);
            return capability == null ? null : new Outlet(capability, null);
        }
        BlockEntity controller = FoundryDrainLinks.controllerAt(level, attached);
        if(controller instanceof TinkerTankEntity tank) return new Outlet(tank.fluids(), null);
        if(controller == null) {
            FurnaceStructure structure = FurnaceStructure.find(level, attached);
            if(structure == null) return null;
            controller = level.getBlockEntity(structure.controller());
        }
        if (!(controller instanceof SmelteryEntity smeltery)) return null;
        if (strict) {
            smeltery.refreshStructure(level, smeltery.getBlockPos());
            if (FoundryDrainLinks.controllerAt(level, attached) != smeltery) return null;
        }
        if (smeltery.center() == null) return null;
        return new Outlet(smeltery.liquids(), smeltery);
    }

    static boolean pour(Level level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        var outlet = outlet(level, pos, facing, true);
        if(outlet == null) return false;
        var receiver = level.getBlockEntity(pos.below());
        if(outlet.smeltery() != null && receiver instanceof CastingEntity casting) return casting.pour(outlet.smeltery());
        var target = level.getCapability(Capabilities.Fluid.BLOCK, pos.below(), Direction.UP);
        int limit = receiver instanceof CastingEntity ? Integer.MAX_VALUE : net.neoforged.neoforge.fluids.FluidType.BUCKET_VOLUME;
        return move(outlet, target, FluidResource.EMPTY, limit) != null;
    }

    static FluidResource flow(Level level, BlockPos pos, BlockState state, FluidResource fluid, int limit) {
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        var outlet = outlet(level, pos, facing, false);
        if(outlet == null) return FluidResource.EMPTY;
        var target = level.getCapability(Capabilities.Fluid.BLOCK, pos.below(), Direction.UP);
        var moved = move(outlet, target, fluid, limit);
        return moved == null ? FluidResource.EMPTY : moved.resource();
    }

    private static @Nullable ResourceStack<FluidResource> move(Outlet outlet,
            @Nullable ResourceHandler<FluidResource> target, FluidResource fluid, int limit) {
        var source = outlet.handler();
        if(source == target) return null;
        var selected = fluid.isEmpty() && outlet.smeltery() != null ? MoltenFluids.resource(outlet.smeltery().selected()) : fluid;
        return ResourceHandlerUtil.moveFirstStacking(source, target, candidate -> selected.isEmpty() || selected.equals(candidate), limit, null);
    }
}
