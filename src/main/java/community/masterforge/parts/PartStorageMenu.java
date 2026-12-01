package community.masterforge.parts;

import community.masterforge.MasterForge;
import community.masterforge.station.StationTabs;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class PartStorageMenu extends ChestMenu {
    private final net.minecraft.world.inventory.DataSlot stationTabs = net.minecraft.world.inventory.DataSlot.standalone();
    public int stationTabs() { return stationTabs.get(); }

    private final boolean patterns;
    private final net.minecraft.world.inventory.ContainerLevelAccess access;

    public PartStorageMenu(int id, Inventory inventory, Container storage, boolean patterns) {
        super(patterns ? MasterForge.PATTERN_CHEST_MENU.get() : MasterForge.PART_CHEST_MENU.get(), id, inventory, storage, 3);
        this.patterns = patterns;
        access = storage instanceof PartStorageEntity entity
            ? net.minecraft.world.inventory.ContainerLevelAccess.create(entity.getLevel(), entity.getBlockPos())
            : net.minecraft.world.inventory.ContainerLevelAccess.NULL;
        addDataSlot(stationTabs);
        stationTabs.set(StationTabs.mask(access));
    }

    @Override public boolean clickMenuButton(net.minecraft.world.entity.player.Player player, int id) {
        return id >= StationTabs.FIRST_BUTTON && stillValid(player)
            && StationTabs.open(access, player, id - StationTabs.FIRST_BUTTON);
    }

    public boolean patterns() { return patterns; }

    @Override protected Slot addSlot(Slot slot) {
        if(slots.size() >= 27) return super.addSlot(slot);
        return super.addSlot(new Slot(slot.container, slot.getContainerSlot(), slot.x, slot.y) {
            @Override public boolean mayPlace(ItemStack stack) {
                return PartStorageEntity.accepts(patterns, stack);
            }
        });
    }
}
