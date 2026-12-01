package community.masterforge.smeltery;

import community.masterforge.MasterForge;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

public final class TinkerTankMenu extends AbstractContainerMenu {
    public static final int FLUID_SLOTS = 32;
    private final ContainerLevelAccess access;
    private final TinkerTankEntity tank;
    private final DataSlot capacity = addDataSlot(DataSlot.standalone());
    private final DataSlot problem = addDataSlot(DataSlot.standalone());
    private final DataSlot x = addDataSlot(DataSlot.standalone());
    private final DataSlot y = addDataSlot(DataSlot.standalone());
    private final DataSlot z = addDataSlot(DataSlot.standalone());
    private final DataSlot[] ids = new DataSlot[FLUID_SLOTS];
    private final DataSlot[] amounts = new DataSlot[FLUID_SLOTS];

    public TinkerTankMenu(int id, Inventory player) { this(id, player, ContainerLevelAccess.NULL, null); }

    TinkerTankMenu(int id, Inventory player, ContainerLevelAccess access, TinkerTankEntity tank) {
        super(MasterForge.TINKER_TANK_MENU.get(), id);
        this.access = access;
        this.tank = tank;
        for(int slot = 0; slot < FLUID_SLOTS; slot++) {
            ids[slot] = addDataSlot(DataSlot.standalone());
            amounts[slot] = addDataSlot(DataSlot.standalone());
        }
        refresh();
    }

    private void refresh() {
        if(tank == null) return;
        capacity.set(tank.capacity());
        var check = tank.structureCheck();
        if(check == null || check.problem() == null) problem.set(0);
        else {
            problem.set(check.problem().ordinal() + 1);
            var delta = check.position().subtract(tank.getBlockPos());
            x.set(delta.getX());
            y.set(delta.getY());
            z.set(delta.getZ());
        }
        for(int slot = 0; slot < FLUID_SLOTS; slot++) {
            var resource = tank.fluids().getResource(slot);
            ids[slot].set(resource.isEmpty() ? 0 : BuiltInRegistries.FLUID.getId(resource.getFluid()));
            amounts[slot].set(tank.fluids().getAmountAsInt(slot));
        }
    }

    @Override public void broadcastChanges() {
        refresh();
        super.broadcastChanges();
    }

    public int capacity() { return capacity.get(); }
    public int amount(int slot) { return amounts[slot].get(); }
    public Fluid fluid(int slot) { return BuiltInRegistries.FLUID.byId(ids[slot].get()); }

    public Component diagnostic() {
        if(problem.get() == 0) return Component.translatable("gui.masterforge.smeltery.checking");
        var key = ClosedFoundryStructure.Problem.values()[problem.get() - 1].name().toLowerCase(Locale.ROOT);
        return Component.translatable("gui.masterforge.seared_furnace." + key, x.get(), y.get(), z.get());
    }

    @Override public boolean clickMenuButton(Player player, int slot) {
        if(slot < 0 || slot >= FLUID_SLOTS || amount(slot) == 0 || !stillValid(player)) return false;
        return tank == null || tank.prioritize(slot);
    }

    @Override public boolean stillValid(Player player) {
        return stillValid(access, player, MasterForge.TINKER_TANK.get());
    }

    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
}
