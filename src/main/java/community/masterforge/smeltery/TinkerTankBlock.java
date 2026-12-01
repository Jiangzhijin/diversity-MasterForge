package community.masterforge.smeltery;

import community.masterforge.MasterForge;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.transfer.fluid.FluidUtil;

public final class TinkerTankBlock extends BaseEntityBlock {
    public TinkerTankBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(BlockStateProperties.HORIZONTAL_FACING, rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TinkerTankEntity(pos, state);
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if(!(level instanceof ServerLevel server)) return null;
        return createTickerHelper(type, MasterForge.TINKER_TANK_ENTITY.get(), (world, pos, block, tank) -> tank.tick(server));
    }

    @Override protected boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        if(!(level.getBlockEntity(pos) instanceof TinkerTankEntity tank) || tank.capacity() == 0 || tank.total() == 0) return 0;
        return 1 + (int)(14L * Math.min(tank.capacity(), tank.total()) / tank.capacity());
    }

    @Override protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if(level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof TinkerTankEntity tank) {
            tank.refresh(server);
            if(FluidUtil.interactWithFluidHandler(player, hand, pos, tank.fluids(), null)
                || interactWithMantleContainer(server, pos, player, hand, tank)) return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    private static boolean interactWithMantleContainer(ServerLevel level, BlockPos pos, Player player, InteractionHand hand,
                                                       TinkerTankEntity tank) {
        var installed = net.neoforged.fml.ModList.get().getModContainerById("mantle");
        if(installed.isEmpty() || !installed.get().getModInfo().getVersion().toString().startsWith("26.3-")) return false;
        return slimeknights.mantle.fluid.FluidTransferHelper.interactWithContainer(level, pos, tank.fluids(), player, hand).didTransfer();
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if(level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof TinkerTankEntity tank) {
            tank.refresh(server);
            player.openMenu(new SimpleMenuProvider((id, inventory, user) ->
                new TinkerTankMenu(id, inventory, ContainerLevelAccess.create(server, pos), tank),
                Component.translatable(getDescriptionId())));
        }
        return InteractionResult.SUCCESS;
    }
}
