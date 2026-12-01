package community.masterforge.parts;

import community.masterforge.MasterForge;
import community.masterforge.CommunityConfig;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import community.masterforge.tool.ToolPartItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class PartStorageEntity extends BaseContainerBlockEntity {
    private NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);

    public PartStorageEntity(BlockPos pos, BlockState state) {
        super(MasterForge.PART_STORAGE_ENTITY.get(), pos, state);
    }

    public boolean storesPatterns() { return getBlockState().is(MasterForge.PATTERN_CHEST.get()); }

    public static boolean accepts(boolean patterns, ItemStack stack) {
        return patterns ? stack.getItem() instanceof PatternItem || stack.is(MasterForge.BLANK_PATTERN.get())
            : stack.getItem() instanceof ToolPartItem;
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return accepts(storesPatterns(), stack); }
    @Override public int getContainerSize() { return 27; }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> stacks) { items = stacks; }

    @Override protected Component getDefaultName() {
        return Component.translatable(getBlockState().getBlock().getDescriptionId());
    }

    @Override protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new PartStorageMenu(id, inventory, this, storesPatterns());
    }

    @Override protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if(!CommunityConfig.CHESTS_KEEP_INVENTORY.get() || isEmpty()) components.set(DataComponents.CONTAINER, null);
        else components.set(DataComponents.MAX_STACK_SIZE, 1);
    }

    @Override public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if(!CommunityConfig.CHESTS_KEEP_INVENTORY.get()) super.preRemoveSideEffects(pos, state);
    }

    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
    }

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
    }
}
