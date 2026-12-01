package community.masterforge.smeltery;

import community.masterforge.MasterForge;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class SearedFurnaceMenu extends AbstractContainerMenu {
    public static final int COLUMNS = 3, ROWS = 8, VISIBLE = COLUMNS * ROWS;
    public static final int PANEL_X = 90;
    private final ContainerLevelAccess access;
    private final SearedFurnaceEntity furnace;
    private final DataSlot page = addDataSlot(DataSlot.standalone());
    private final DataSlot capacity = addDataSlot(DataSlot.standalone());
    private final DataSlot extent = addDataSlot(DataSlot.standalone());
    private final DataSlot fuel = addDataSlot(DataSlot.standalone());
    private final DataSlot fuelCapacity = addDataSlot(DataSlot.standalone());
    private final DataSlot burn = addDataSlot(DataSlot.standalone());
    private final DataSlot problem = addDataSlot(DataSlot.standalone());
    private final DataSlot posX = addDataSlot(DataSlot.standalone());
    private final DataSlot posY = addDataSlot(DataSlot.standalone());
    private final DataSlot posZ = addDataSlot(DataSlot.standalone());
    private final DataSlot[] progress = new DataSlot[VISIBLE];

    public SearedFurnaceMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL, null);
    }

    SearedFurnaceMenu(int id, Inventory inventory, ContainerLevelAccess access, SearedFurnaceEntity furnace) {
        super(MasterForge.SEARED_FURNACE_MENU.get(), id);
        this.access = access;
        this.furnace = furnace;
        var window = furnace == null ? new SimpleContainer(VISIBLE) : new SimpleContainer(VISIBLE) {
            @Override public ItemStack getItem(int cell) { return furnace.inventory().getItem(first() + cell); }
            @Override public void setItem(int cell, ItemStack stack) { furnace.inventory().setItem(first() + cell, stack); }
            @Override public ItemStack removeItem(int cell, int amount) { return furnace.inventory().removeItem(first() + cell, amount); }
            @Override public ItemStack removeItemNoUpdate(int cell) { return furnace.inventory().removeItemNoUpdate(first() + cell); }
            @Override public void setChanged() { furnace.setChanged(); }
        };
        for(int cell = 0; cell < VISIBLE; cell++) {
            int index = cell;
            progress[cell] = addDataSlot(DataSlot.standalone());
            addSlot(new Slot(window, cell, 12 + cell % COLUMNS * 22, 8 + cell / COLUMNS * 18) {
                @Override public boolean isActive() { return first() + index < capacity() || hasItem(); }
                @Override public boolean mayPickup(Player player) { return isActive(); }
                @Override public boolean mayPlace(ItemStack stack) {
                    return first() + index < capacity() && progress(index) < 1000
                        && (furnace == null || furnace.mayPlace(first() + index, stack));
                }
            });
        }
        addStandardInventorySlots(inventory, PANEL_X + 8, 84);
        refresh();
    }

    private int first() { return page() * COLUMNS; }

    private void refresh() {
        if(furnace == null) return;
        capacity.set(furnace.capacity());
        extent.set(furnace.extent());
        page.set(Math.min(page(), maxPage()));
        fuel.set(furnace.lavaAmount());
        fuelCapacity.set(furnace.lavaCapacity());
        burn.set(furnace.burnRemaining());
        var check = furnace.structureCheck();
        if(check == null || check.problem() == null) problem.set(0);
        else {
            problem.set(check.problem().ordinal() + 1);
            var pos = check.position().subtract(furnace.getBlockPos());
            posX.set(pos.getX());
            posY.set(pos.getY());
            posZ.set(pos.getZ());
        }
        for(int cell = 0; cell < VISIBLE; cell++) progress[cell].set(furnace.progress(first() + cell));
    }

    public int capacity() { return capacity.get(); }
    public int inputRows() { return Math.ceilDiv(extent.get(), COLUMNS); }
    public int page() { return page.get(); }
    public int maxPage() { return Math.max(0, Math.ceilDiv(extent.get(), COLUMNS) - ROWS); }
    public int progress(int slot) { return progress[slot].get(); }
    public int fuel() { return fuel.get(); }
    public int fuelCapacity() { return fuelCapacity.get(); }
    public float burnFraction() { return burn.get() / (float)SearedFurnaceEntity.BURN_PULSES; }

    public Component diagnostic() {
        if(problem.get() == 0) return Component.translatable("gui.masterforge.smeltery.checking");
        var key = ClosedFoundryStructure.Problem.values()[problem.get() - 1].name().toLowerCase(Locale.ROOT);
        return Component.translatable("gui.masterforge.seared_furnace." + key, posX.get(), posY.get(), posZ.get());
    }

    @Override public boolean clickMenuButton(Player player, int id) {
        if(id < 0 || id > maxPage() || !stillValid(player)) return false;
        page.set(id);
        if(furnace != null) {
            refresh();
            broadcastFullState();
        }
        return true;
    }

    @Override public void broadcastChanges() {
        refresh();
        super.broadcastChanges();
    }

    @Override public boolean stillValid(Player player) {
        return stillValid(access, player, MasterForge.SEARED_FURNACE.get());
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if(index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        var slot = slots.get(index);
        if(!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        var from = slot.getItem();
        var original = from.copy();
        if(index < VISIBLE) {
            // Moving a copy ensures the furnace observes count changes even on a partial transfer.
            var remainder = from.copy();
            if(!moveItemStackTo(remainder, VISIBLE, slots.size(), true)) return ItemStack.EMPTY;
            if(furnace == null) slot.setByPlayer(remainder);
            else furnace.inventory().removeItem(first() + index, from.getCount() - remainder.getCount());
        } else {
            // Empty cells hold independent batches. Merging would restart an active batch.
            int end = Math.min(VISIBLE, capacity() - first());
            for(int i = 0; i < end; i++) {
                var target = slots.get(i);
                if(target.hasItem() || !target.mayPlace(from)) continue;
                target.setByPlayer(from.split(Math.min(from.getCount(), target.getMaxStackSize(from))));
                break;
            }
            if(from.getCount() == original.getCount()) return ItemStack.EMPTY;
            if(from.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
            else slot.setChanged();
        }
        slot.onTake(player, from);
        return original;
    }
}
