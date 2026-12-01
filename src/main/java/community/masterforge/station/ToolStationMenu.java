package community.masterforge.station;

import community.masterforge.MasterForge;
import community.masterforge.tool.AssemblyRecipe;
import community.masterforge.tool.RepairRecipe;
import community.masterforge.tool.ToolType;
import community.masterforge.tool.ModularArmor;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import java.util.ArrayList;

public final class ToolStationMenu extends AbstractContainerMenu {
    private final net.minecraft.world.inventory.DataSlot stationTabs = net.minecraft.world.inventory.DataSlot.standalone();
    public int stationTabs() { return stationTabs.get(); }

    private final ContainerLevelAccess access;
    private final boolean forge;
    private final boolean armorForge;
    private final SimpleContainer input;
    private boolean consuming;
    private String toolName = "";
    private static final int[][] REPAIR_POSITIONS = {{14,31},{34,31},{54,31},{14,53},{34,53},{54,53}};

    private int[][] positions() {
        if (armorForge) return new int[][] {{25,30},{47,30},{25,52},{47,52}};
        if(mode() == 0) return REPAIR_POSITIONS;
        if (armorMode()) return new int[][] {{34,23},{16,50},{52,50}};
        return switch(ToolType.values()[mode() - 1]) {
            case PICKAXE -> new int[][] {{15,60},{53,22},{33,42}};
            case AXE, KAMA, MATTOCK -> new int[][] {{22,53},{31,22},{51,34}};
            case SHOVEL -> new int[][] {{33,42},{51,24},{13,62}};
            case BROADSWORD, LONGSWORD -> new int[][] {{12,62},{48,26},{30,44}};
            case KATANA -> new int[][] {{14,58},{52,22},{36,36},{51,58}};
            case RAPIER -> new int[][] {{52,62},{18,26},{32,44}};
            case HAMMER -> new int[][] {{21,52},{44,29},{57,48},{25,16}};
            case EXCAVATOR -> new int[][] {{25,46},{45,26},{25,26},{7,62}};
            case LUMBERAXE -> new int[][] {{32,46},{33,22},{53,38},{13,62}};
            case CLEAVER -> new int[][] {{9,64},{25,36},{47,30},{33,58}};
            case SCYTHE -> new int[][] {{17,54},{36,19},{56,29},{37,47}};
            case BATTLE_SIGN -> new int[][] {{27,60},{27,34}};
            case FRY_PAN -> new int[][] {{12,62},{34,36}};
            case SHORTBOW -> new int[][] {{34,22},{34,62},{54,42}};
            case LONGBOW -> new int[][] {{34,19},{34,65},{15,42},{54,42}};
            case CROSSBOW -> new int[][] {{33,62},{33,22},{16,42},{52,42}};
            case ARROW -> new int[][] {{33,42},{53,22},{13,62}};
            case SHURIKEN -> new int[][] {{28,24},{48,24},{28,44},{48,44}};
            case BOLT -> new int[][] {{16,57},{48,26}};
        };
    }

    public void setToolName(String value) {
        toolName = net.minecraft.util.StringUtil.filterText(value).strip();
        slotsChanged(input);
    }
    private final DataSlot mode = DataSlot.standalone();
    private final SimpleContainer result = new SimpleContainer(1);

    public ToolStationMenu(int id, Inventory inventory) { this(id, inventory, ContainerLevelAccess.NULL, false); }

    public ToolStationMenu(int id, Inventory inventory, ContainerLevelAccess access, boolean forge) {
        this(id, inventory, access, forge, false);
    }

    public ToolStationMenu(int id, Inventory inventory, ContainerLevelAccess access, boolean forge, boolean armorForge) {
        super(armorForge ? MasterForge.ARMOR_FORGE_MENU.get()
            : forge ? MasterForge.TOOL_FORGE_MENU.get() : MasterForge.TOOL_STATION_MENU.get(), id);
        this.access = access;
        this.forge = forge;
        this.armorForge = armorForge;
        input = new SimpleContainer(armorForge ? 4 : REPAIR_POSITIONS.length) {
            @Override public void setChanged() { super.setChanged(); ToolStationMenu.this.slotsChanged(this); }
        };
        addDataSlot(stationTabs);
        stationTabs.set(StationTabs.mask(access));
        addDataSlot(mode);
        var coordinates = positions();
        for(int i = 0; i < inputCount(); i++) {
            addSlot(new Slot(input, i, coordinates[i][0], coordinates[i][1]) {
                @Override public boolean isActive() { return getContainerSlot() < visibleInputCount(); }
                @Override public boolean mayPickup(Player player) { return isActive(); }
                @Override public boolean mayPlace(ItemStack stack) { return isActive(); }
            });
        }
        addSlot(new Slot(result, 0, 124, 38) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public boolean mayPickup(Player player) { return !calculateResult().isEmpty(); }
            @Override public void onTake(Player player, ItemStack stack) {
                consuming = true;
                try {
                    for(int i = 0; i < visibleInputCount(); i++) {
                        var spent = input.removeItem(i, 1);
                        if(stack.is(MasterForge.MOMS_SPAGHETTI.get()) && spent.is(net.minecraft.world.item.Items.BEETROOT_SOUP)
                            && !player.level().isClientSide()) {
                            player.getInventory().placeItemBackInInventory(net.minecraft.world.item.Items.BOWL.getDefaultInstance(),
                                net.minecraft.util.Prediction.SERVER_ONLY);
                        }
                    }
                } finally {
                    consuming = false;
                }
                slotsChanged(input);
                super.onTake(player, stack);
            }
        });
        addStandardInventorySlots(inventory, 8, 92);
    }

    public int mode() { return mode.get(); }
    public static final int FIRST_ARMOR_MODE = ToolType.values().length + 1;
    public static final int LAST_ARMOR_MODE = FIRST_ARMOR_MODE + 3;
    public boolean armorMode() { return mode() >= FIRST_ARMOR_MODE; }
    public static ItemStack armorIcon(int mode) {
        return switch (mode - FIRST_ARMOR_MODE) {
            case 0 -> MasterForge.FORGED_HELMET.get().getDefaultInstance();
            case 1 -> MasterForge.FORGED_CHESTPLATE.get().getDefaultInstance();
            case 2 -> MasterForge.FORGED_LEGGINGS.get().getDefaultInstance();
            case 3 -> MasterForge.FORGED_BOOTS.get().getDefaultInstance();
            default -> ItemStack.EMPTY;
        };
    }
    public int inputCount() { return input.getContainerSize(); }
    public int visibleInputCount() { return mode() == 0 ? inputCount() : armorMode() ? ModularArmor.PARTS.size() : ToolType.values()[mode() - 1].parts.size(); }
    public boolean forge() { return forge; }
    public boolean armorForge() { return armorForge; }

    public int activeTab() { return forge ? StationTabs.TOOL_FORGE : StationTabs.TOOL_STATION; }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (armorForge) return false;
        if(id >= StationTabs.FIRST_BUTTON) {
            return stillValid(player) && StationTabs.open(access, player, id - StationTabs.FIRST_BUTTON);
        }
        if(id < 0 || id > LAST_ARMOR_MODE || !stillValid(player)) return false;
        if(id != 0 && id < FIRST_ARMOR_MODE && !forge && ToolType.values()[id - 1].requiresForge()) return false;
        mode.set(id);
        positionParts();
        slotsChanged(input);
        return true;
    }

    private void positionParts() {
        var coordinates = positions();
        for(int i = 0; i < inputCount(); i++) {
            getSlot(i).x = i < coordinates.length ? coordinates[i][0] : 0;
            getSlot(i).y = i < coordinates.length ? coordinates[i][1] : 0;
        }
    }

    @Override public void setData(int id, int value) {
        super.setData(id, value);
        positionParts();
    }

    private ItemStack calculateResult() {
        var contents = new ArrayList<ItemStack>(visibleInputCount());
        for(int i = 0; i < visibleInputCount(); i++) contents.add(input.getItem(i));
        CraftingInput crafting = CraftingInput.of(contents.size(), 1, contents);
        if (armorMode()) return named(ModularArmor.assembleAtStation(crafting, mode() - FIRST_ARMOR_MODE));
        if(mode() != 0) {
            return named(AssemblyRecipe.assembleAtStation(crafting, ToolType.values()[mode() - 1]));
        }
        ItemStack shielded = applyOverslime(contents);
        if (!shielded.isEmpty()) return named(shielded);
        if (armorForge || contents.stream().anyMatch(stack -> stack.getItem() instanceof ModularArmor)) {
            var armor = ModularArmor.assemble(crafting);
            if (!armor.isEmpty()) return named(armor);
            var armorUpgrade = ModularArmor.applyArmorUpgrade(crafting);
            if (!armorUpgrade.isEmpty()) return named(armorUpgrade);
            var upgradedArmor = ModularArmor.applySoulbound(crafting);
            return named(upgradedArmor.isEmpty() ? ModularArmor.repair(crafting) : upgradedArmor);
        }
        if (forge) {
            if (net.neoforged.fml.ModList.get().isLoaded("ae2")) {
                var routing = community.masterforge.compat.AeRouting.install(crafting);
                if (!routing.isEmpty()) return named(routing);
            }
            var battery = community.masterforge.power.PowerCell.install(crafting);
            if (!battery.isEmpty()) return named(battery);
        }
        var spaghetti = community.masterforge.gadget.MomsSpaghetti.maintain(crafting);
        if(!spaghetti.isEmpty()) return named(spaghetti);
        ItemStack embossed = community.masterforge.tool.Embossment.assemble(crafting);
        if(!embossed.isEmpty()) return named(embossed);
        ItemStack replaced = community.masterforge.tool.PartReplacement.assemble(crafting);
        if(!replaced.isEmpty()) return named(replaced);
        ItemStack upgraded = community.masterforge.tool.ToolModifiers.assemble(crafting);
        return named(upgraded.isEmpty() ? new RepairRecipe().assemble(crafting) : upgraded);
    }

    private static ItemStack applyOverslime(java.util.List<ItemStack> inputs) {
        var items = inputs.stream().filter(stack -> !stack.isEmpty()).toList();
        if (items.size() != 2) return ItemStack.EMPTY;
        var tool = supportsOverslime(items.getFirst())
            ? items.getFirst() : items.getLast();
        var reagent = tool == items.getFirst() ? items.getLast() : items.getFirst();
        if (!supportsOverslime(tool)
                || !tool.has(MasterForge.COMPOSITION.get())
                || tool.getOrDefault(MasterForge.BROKEN.get(), false)
                || !reagent.is(net.minecraft.world.item.Items.SLIME_BALL)) return ItemStack.EMPTY;
        int shield = tool.getOrDefault(MasterForge.OVERSLIME.get(), 0);
        int capacity = tool.get(MasterForge.COMPOSITION.get()).overslimeCapacity();
        if (shield >= capacity) return ItemStack.EMPTY;
        var result = tool.copyWithCount(1);
        result.set(MasterForge.OVERSLIME.get(), Math.min(capacity, shield + 10));
        return result;
    }

    private static boolean supportsOverslime(ItemStack stack) {
        return stack.getItem() instanceof community.masterforge.tool.ModularTool || stack.getItem() instanceof ModularArmor;
    }

    private ItemStack named(ItemStack stack) {
        if(!stack.isEmpty() && !toolName.isEmpty()) {
            stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal(toolName));
        }
        return stack;
    }

    @Override public void slotsChanged(Container container) {
        if(!consuming) {
            result.setItem(0, calculateResult());
            broadcastChanges();
        }
    }

    @Override public boolean stillValid(Player player) { return stillValid(access, player, armorForge ? MasterForge.ARMOR_FORGE.get() : forge ? MasterForge.TOOL_FORGE.get() : MasterForge.TOOL_STATION.get()); }

    @Override public void removed(Player player) {
        super.removed(player);
        if(!player.level().isClientSide()) clearContainer(player, input);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if(!slot.isActive() || !slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if(index == inputCount()) {
            if(!moveItemStackTo(stack, inputCount() + 1, slots.size(), true)) return ItemStack.EMPTY;
        } else if(index < inputCount()) {
            if(!moveItemStackTo(stack, inputCount() + 1, slots.size(), false)) return ItemStack.EMPTY;
        } else if(!moveItemStackTo(stack, 0, visibleInputCount(), false)) return ItemStack.EMPTY;
        if(stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        if(stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    @Override public boolean canTakeItemForPickAll(ItemStack carried, Slot slot) {
        return slot.container != result && super.canTakeItemForPickAll(carried, slot);
    }
}
