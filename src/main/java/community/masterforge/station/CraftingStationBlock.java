package community.masterforge.station;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

public final class CraftingStationBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 12, 0, 16, 16, 16),
        Block.box(1, 0, 1, 4, 12, 4), Block.box(12, 0, 1, 15, 12, 4),
        Block.box(1, 0, 12, 4, 12, 15), Block.box(12, 0, 12, 15, 12, 15));

    public CraftingStationBlock(Properties properties) { super(properties); }

    @Override protected VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
            BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext context) { return SHAPE; }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CraftingStationEntity(pos, state);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            Player player, BlockHitResult hit) {
        if(!level.isClientSide() && level.getBlockEntity(pos) instanceof CraftingStationEntity station) {
            Container chest = findChest(level, pos, player);
            int size = chest == null ? 0 : chest.getContainerSize();
            var provider = new SimpleMenuProvider((id, inventory, user) ->
                new CraftingStationMenu(id, inventory, station, chest, ContainerLevelAccess.create(level, pos)), getName());
            player.openMenu(provider, buffer -> buffer.writeVarInt(size));
        }
        return InteractionResult.SUCCESS;
    }

    static @Nullable Container findChest(Level level, BlockPos origin, Player player) {
        for(Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos pos = origin.relative(side);
            if(!level.hasChunkAt(pos)) continue;
            BlockState state = level.getBlockState(pos);
            if(!(state.getBlock() instanceof ChestBlock block)
                || !(level.getBlockEntity(pos) instanceof ChestBlockEntity chest) || !chest.canOpen(player)) continue;
            if(state.getValue(BlockStateProperties.CHEST_TYPE) != ChestType.SINGLE) {
                var otherPos = pos.relative(ChestBlock.getConnectedDirection(state));
                if(!(level.getBlockEntity(otherPos) instanceof ChestBlockEntity other) || !other.canOpen(player)) continue;
            }
            var storage = ChestBlock.getContainer(block, state, level, pos, false);
            if(storage != null) return storage;
        }
        return null;
    }
}
