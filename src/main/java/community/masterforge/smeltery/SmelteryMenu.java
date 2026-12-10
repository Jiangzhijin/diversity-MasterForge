package community.masterforge.smeltery;

import community.masterforge.MasterForge;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class SmelteryMenu extends AbstractContainerMenu {
    public static final int MAX_INPUT = 65536;
    public static final int COLUMNS = 4, ROWS = 8, VISIBLE = COLUMNS * ROWS;
    public static final int PANEL_X = 107;
    public static final int PAGE_BUTTON_START = 32;
    private final DataSlot count = DataSlot.standalone();
    private final DataSlot extent = DataSlot.standalone();
    private final DataSlot page = DataSlot.standalone();
    private final ContainerLevelAccess access;
    private final SmelteryEntity furnace;
    private final DataSlot capacity = DataSlot.standalone();
    private final DataSlot problem = DataSlot.standalone();
    private final DataSlot positionX = DataSlot.standalone();
    private final DataSlot positionY = DataSlot.standalone();
    private final DataSlot positionZ = DataSlot.standalone();
    private final DataSlot formed = DataSlot.standalone();
    private final DataSlot[] amounts = new DataSlot[Metal.values().length];
    private final DataSlot fuel = DataSlot.standalone();
    private final DataSlot fuelCapacity = DataSlot.standalone();
    private final DataSlot burn = DataSlot.standalone();
    private final DataSlot[] progress = new DataSlot[VISIBLE];
    private final DataSlot[] layers = new DataSlot[Metal.values().length];

    public SmelteryMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL, null);
    }

    public SmelteryMenu(int id, Inventory inventory, ContainerLevelAccess access, SmelteryEntity furnace) {
        super(MasterForge.SMELTERY_MENU.get(), id);
        this.access = access;
        this.furnace = furnace;
        Container input = furnace == null ? new SimpleContainer(VISIBLE) : new SimpleContainer(VISIBLE) {
            private int index(int cell) { return firstVisibleSlot() + cell; }
            @Override public ItemStack getItem(int cell) {
                return index(cell) < MAX_INPUT ? furnace.displayedInput(index(cell)) : ItemStack.EMPTY;
            }
            @Override public void setItem(int cell, ItemStack stack) {
                if(index(cell) >= MAX_INPUT) return;
                if(stack.isEmpty()) furnace.takeInput(index(cell), Integer.MAX_VALUE);
                else furnace.input().setItem(index(cell), stack);
            }
            @Override public ItemStack removeItem(int cell, int amount) {
                return index(cell) < MAX_INPUT ? furnace.takeInput(index(cell), amount) : ItemStack.EMPTY;
            }
            @Override public ItemStack removeItemNoUpdate(int cell) {
                return index(cell) < MAX_INPUT ? furnace.takeInput(index(cell), Integer.MAX_VALUE) : ItemStack.EMPTY;
            }
            @Override public void setChanged() { furnace.setChanged(); }
        };
        for(int cell = 0; cell < VISIBLE; cell++) {
            final int index = cell;
            progress[cell] = addDataSlot(DataSlot.standalone());
            addSlot(new Slot(input, cell, 12 + 22 * (cell % COLUMNS), 8 + 18 * (cell / COLUMNS)) {
                @Override public boolean isActive() {
                    return firstVisibleSlot() + index < count.get() || hasItem();
                }
                @Override public boolean mayPickup(Player player) { return isActive(); }
                @Override public int getMaxStackSize() { return 1; }
                @Override public boolean mayPlace(ItemStack stack) {
                    return firstVisibleSlot() + index < count.get() && remaining(index) == 0 && canMelt(stack);
                }
            });
        }
        addStandardInventorySlots(inventory, PANEL_X + 8, 84);
        addDataSlot(count);
        addDataSlot(extent);
        addDataSlot(page);
        addDataSlot(problem);
        addDataSlot(positionX);
        addDataSlot(positionY);
        addDataSlot(positionZ);
        addDataSlot(formed);
        addDataSlot(capacity);
        for(Metal metal : Metal.values()) {
            amounts[metal.ordinal()] = addDataSlot(DataSlot.standalone());
            layers[metal.ordinal()] = addDataSlot(DataSlot.standalone());
        }
        addDataSlot(fuel);
        addDataSlot(fuelCapacity);
        addDataSlot(burn);
        refresh();
    }

    private void refresh() {
        if(furnace == null) return;
        var check = furnace.structureCheck();
        if(check != null && check.problem() != null) {
            problem.set(check.problem().ordinal() + 1);
            var delta = check.position().subtract(furnace.getBlockPos());
            positionX.set(delta.getX());
            positionY.set(delta.getY());
            positionZ.set(delta.getZ());
        } else problem.set(0);
        capacity.set(furnace.capacityMb());
        int usable = furnace.center() == null ? 0 : furnace.inputCount();
        count.set(usable);
        extent.set(Math.max(usable, furnace.occupiedInputExtent()));
        formed.set(furnace.center() == null ? 0 : 1);
        for(Metal metal : Metal.values()) amounts[metal.ordinal()].set(furnace.amountMb(metal));
        fuel.set(furnace.lavaAmount());
        fuelCapacity.set(furnace.lavaCapacity());
        burn.set(furnace.burnTicks());
        page.set(Math.min(page.get(), maxPage()));
        for(int cell = 0; cell < VISIBLE; cell++) progress[cell].set(remaining(cell));
        for(int i = 0; i < layers.length; i++) {
            Metal layer = furnace.layer(i);
            layers[i].set(layer == null ? 0 : layer.ordinal() + 1);
        }
    }

    public net.minecraft.network.chat.Component diagnostic() {
        if(problem.get() == 0) return net.minecraft.network.chat.Component.translatable("gui.masterforge.smeltery.checking");
        var type = FurnaceStructure.Problem.values()[problem.get() - 1];
        return net.minecraft.network.chat.Component.translatable("gui.masterforge.smeltery.problem." +
            type.name().toLowerCase(java.util.Locale.ROOT), positionX.get(), positionY.get(), positionZ.get());
    }

    public int capacity() { return Math.max(1, capacity.get()); }
    public boolean formed() { return formed.get() != 0; }
    public int amount(Metal metal) { return amounts[metal.ordinal()].get(); }
    public int fuel() { return fuel.get(); }
    public int burnTicks() { return burn.get(); }
    public int fuelCapacity() { return Math.max(SearedTankEntity.CAPACITY, fuelCapacity.get()); }
    public int progress(int cell) { return progress[cell].get(); }

    private int remaining(int cell) {
        return furnace == null ? progress(cell) : furnace.remainingPercent(firstVisibleSlot() + cell);
    }
    public Metal layer(int index) {
        int ordinal = layers[index].get() - 1;
        return ordinal < 0 ? null : Metal.values()[ordinal];
    }

    public int page() { return page.get(); }
    public int firstVisibleSlot() { return page.get() * COLUMNS; }
    public int inputRows() { return (extent.get() + COLUMNS - 1) / COLUMNS; }
    public int maxPage() { return Math.max(0, inputRows() - ROWS); }

    @Override public boolean clickMenuButton(Player player, int id) {
        if(id >= PAGE_BUTTON_START) {
            if(!stillValid(player) || id - PAGE_BUTTON_START > maxPage()) return false;
            page.set(id - PAGE_BUTTON_START);
            if(furnace != null) {
                refresh();
                broadcastFullState();
            }
            return true;
        }
        if(id < 0 || id >= Metal.values().length || !stillValid(player)) return false;
        if(!formed() || amount(Metal.values()[id]) == 0) return false;
        if(furnace != null) furnace.select(Metal.values()[id]);
        return true;
    }

    @Override public void broadcastChanges() {
        refresh();
        super.broadcastChanges();
    }

    @Override public boolean stillValid(Player player) {
        return stillValid(access, player, MasterForge.SMELTERY_CONTROLLER.get());
    }

    private boolean canMelt(ItemStack stack) {
        return furnace != null ? furnace.canMelt(stack) : community.masterforge.client.FoundryRecipeView.canMelt(stack);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if(!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if(index < VISIBLE) {
            ItemStack transfer = stack.copy();
            if(!moveItemStackTo(transfer, VISIBLE, slots.size(), true)) return ItemStack.EMPTY;
            ItemStack removed = slot.remove(original.getCount() - transfer.getCount());
            slot.onTake(player, removed);
            return original;
        } else if(firstVisibleSlot() >= count.get() || !canMelt(stack) || !moveItemStackTo(stack, 0, Math.min(VISIBLE, count.get() - firstVisibleSlot()), false)) {
            return ItemStack.EMPTY;
        }
        if(stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
