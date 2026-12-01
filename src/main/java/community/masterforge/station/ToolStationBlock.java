package community.masterforge.station;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class ToolStationBlock extends Block {
    public static final net.minecraft.world.phys.shapes.VoxelShape TABLE_SHAPE = net.minecraft.world.phys.shapes.Shapes.or(
        Block.box(0, 12, 0, 16, 16, 16), Block.box(1, 0, 1, 4, 12, 4),
        Block.box(12, 0, 1, 15, 12, 4), Block.box(1, 0, 12, 4, 12, 15), Block.box(12, 0, 12, 15, 12, 15));
    private static final net.minecraft.world.phys.shapes.VoxelShape FORGE_SHAPE = net.minecraft.world.phys.shapes.Shapes.or(
        Block.box(0, 12, 0, 16, 16, 16), Block.box(0, 0, 0, 4, 12, 4),
        Block.box(12, 0, 0, 16, 12, 4), Block.box(0, 0, 12, 4, 12, 16), Block.box(12, 0, 12, 16, 12, 16));

    @Override
    protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
            BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext context) { return forge || armorForge ? FORGE_SHAPE : TABLE_SHAPE; }
    private final boolean forge;
    private final boolean armorForge;

    public ToolStationBlock(Properties properties) { this(properties, false); }

    public ToolStationBlock(Properties properties, boolean forge) {
        this(properties, forge, false);
    }

    public ToolStationBlock(Properties properties, boolean forge, boolean armorForge) {
        super(properties);
        this.forge = forge;
        this.armorForge = armorForge;
    }
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if(!level.isClientSide()) {
            if (armorForge) level.setBlockAndUpdate(pos, community.masterforge.MasterForge.TOOL_STATION.get().defaultBlockState());
            player.openMenu(new SimpleMenuProvider((id, inventory, owner) ->
                new ToolStationMenu(id, inventory, ContainerLevelAccess.create(level, pos), forge),
                armorForge ? community.masterforge.MasterForge.TOOL_STATION.get().getName() : getName()));
        }
        return InteractionResult.SUCCESS;
    }
}
