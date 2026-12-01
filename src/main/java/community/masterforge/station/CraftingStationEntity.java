package community.masterforge.station;

import community.masterforge.MasterForge;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class CraftingStationEntity extends BlockEntity {
    final Grid grid = new Grid(this);
    long revision;

    public CraftingStationEntity(BlockPos pos, BlockState state) {
        super(MasterForge.CRAFTING_STATION_ENTITY.get(), pos, state);
    }

    static final class Grid extends SimpleContainer implements CraftingContainer {
        private final CraftingStationEntity owner;

        Grid(CraftingStationEntity owner) {
            super(9);
            this.owner = owner;
        }

        @Override public int getWidth() { return 3; }
        @Override public int getHeight() { return 3; }

        @Override public void fillStackedContents(StackedItemContents contents) {
            for(int slot = 0; slot < 9; slot++) contents.accountSimpleStack(getItem(slot));
        }

        @Override public void setChanged() {
            super.setChanged();
            if(owner != null) {
                owner.revision++;
                owner.setChanged();
            }
        }
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.store("grid", ItemStack.OPTIONAL_CODEC.listOf(), grid.getItems());
    }

    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        var items = in.read("grid", ItemStack.OPTIONAL_CODEC.listOf()).orElse(List.of());
        for(int index = 0; index < 9; index++) grid.setItem(index, index < items.size() ? items.get(index) : ItemStack.EMPTY);
    }

    @Override public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if(level != null) Containers.dropContents(level, pos, grid);
        super.preRemoveSideEffects(pos, state);
    }
}
