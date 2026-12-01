package community.tinkers2.station;

import community.tinkers2.Tinkers2;
import community.tinkers2.smeltery.Metal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

public final class ToolForgeBlock extends ToolStationBlock {
    public static final EnumProperty<Metal> BASE = EnumProperty.create("base", Metal.class, Metal::canForge);

    public ToolForgeBlock(Properties properties) {
        super(properties, true);
        registerDefaultState(defaultBlockState().setValue(BASE, Metal.IRON));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BASE);
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return stack(state.getValue(BASE));
    }

    public static ItemStack stack(Metal base) {
        var stack = Tinkers2.TOOL_FORGE_ITEM.get().getDefaultInstance();
        stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(BASE, base));
        return stack;
    }

    public static final class Item extends BlockItem {
        public Item(Block block, Properties properties) {
            super(block, properties.component(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(BASE, Metal.IRON)));
        }

        @Override
        public Component getName(ItemStack stack) {
            Metal base = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).get(BASE);
            return base == null || base == Metal.IRON ? super.getName(stack)
                : Component.translatable("block.tinkers2.tool_forge." + base.id());
        }
    }
}
