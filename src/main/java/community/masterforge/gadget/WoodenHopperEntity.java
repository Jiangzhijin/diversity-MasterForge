package community.masterforge.gadget;

import community.masterforge.MasterForge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.Hopper;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

public final class WoodenHopperEntity extends BaseContainerBlockEntity implements Hopper {
    private static final int TRANSFER_DELAY = 16;
    private NonNullList<ItemStack> inventory = NonNullList.withSize(1, ItemStack.EMPTY);
    private int cooldown;
    private final SnapshotJournal<Integer> cooldownChanges = new SnapshotJournal<>() {
        @Override protected Integer createSnapshot() { return cooldown; }
        @Override protected void revertToSnapshot(Integer previous) { cooldown = previous; }
    };

    public WoodenHopperEntity(BlockPos pos, BlockState state) {
        super(MasterForge.WOODEN_HOPPER_ENTITY.get(), pos, state);
    }

    public ResourceHandler<ItemResource> items() { return VanillaContainerWrapper.of(this); }

    static void tick(Level level, BlockPos pos, BlockState state, WoodenHopperEntity hopper) {
        if(!(level instanceof ServerLevel server)) return;
        if(hopper.cooldown > 0) {
            hopper.cooldown--;
            level.blockEntityChanged(pos);
        }
        if(hopper.cooldown > 0 || !state.getValue(HopperBlock.ENABLED)) return;
        boolean moved = false;
        if(!hopper.isEmpty()) {
            var direction = state.getValue(HopperBlock.FACING);
            moved = ItemTransport.moveOne(hopper.items(), ItemTransport.inventoryAt(server, pos.relative(direction), direction.getOpposite()));
        }
        ItemStack stack = hopper.getItem(0);
        if(stack.isEmpty() || stack.getCount() < stack.getMaxStackSize()) moved |= HopperBlockEntity.suckInItems(level, hopper);
        if(moved) {
            hopper.cooldown = TRANSFER_DELAY;
            hopper.setChanged();
        }
    }

    @Override public double getLevelX() { return worldPosition.getX() + .5; }
    @Override public double getLevelY() { return worldPosition.getY() + .5; }
    @Override public double getLevelZ() { return worldPosition.getZ() + .5; }
    @Override public boolean isGridAligned() { return true; }

    @Override public int getContainerSize() { return 1; }
    @Override public void setItem(int slot, ItemStack stack, boolean insideTransaction) {
        if(!insideTransaction && isEmpty() && !stack.isEmpty()) cooldown = TRANSFER_DELAY;
        super.setItem(slot, stack, insideTransaction);
    }

    @Override public void onTransfer(int slot, int amount, TransactionContext transaction) {
        if(amount > 0 && getItem(slot).getCount() == amount) {
            cooldownChanges.updateSnapshots(transaction);
            cooldown = TRANSFER_DELAY;
        }
    }

    @Override protected NonNullList<ItemStack> getItems() { return inventory; }
    @Override protected void setItems(NonNullList<ItemStack> items) { inventory = items; }
    @Override protected Component getDefaultName() { return Component.translatable("block.masterforge.wooden_hopper"); }

    @Override protected AbstractContainerMenu createMenu(int id, Inventory player) {
        return new WoodenHopperMenu(id, player, this);
    }

    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        inventory = NonNullList.withSize(1, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, inventory);
        cooldown = Math.max(0, input.getIntOr("cooldown", 0));
    }

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, inventory);
        output.putInt("cooldown", cooldown);
    }
}
