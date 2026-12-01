package community.masterforge.parts;

import community.masterforge.MasterForge;
import community.masterforge.smeltery.MoltenFluids;
import community.masterforge.tool.Material;
import community.masterforge.tool.ToolPartItem;
import community.masterforge.tool.ToolPartItem.Kind;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class PartProduction {
    public static final int UNITS_PER_MATERIAL = 4;
    public static final int UNITS_PER_SHARD = 2;

    public record Stock(Material material, int units) {}
    public record Cut(ItemStack part, int consumed, int offcuts) {
        public ItemStack offcutStack() {
            return offcuts == 0 ? ItemStack.EMPTY
                : MasterForge.part(ToolPartItem.materialOf(part, ((ToolPartItem) part.getItem()).material), Kind.SHARD).copyWithCount(offcuts);
        }
    }

    private PartProduction() {}

    public static int costUnits(Kind kind) {
        return UNITS_PER_SHARD * switch(kind) {
            case HANDLE, BINDING, WIDE_GUARD, HAND_GUARD, CROSS_GUARD, BOWSTRING, KNIFE_BLADE, ARMOR_LINING -> 2;
            case HEAD, AXE_HEAD, SHOVEL_HEAD, SWORD_BLADE, SHARPENING_KIT, KAMA_HEAD, ARROW_SHAFT, FLETCHING, BOLT_CORE, ARROW_HEAD, ARMOR_CORE -> 4;
            case TOUGH_TOOL_ROD, TOUGH_BINDING, SIGN_HEAD, PAN_HEAD, BOW_LIMB -> 6;
            case HAMMER_HEAD, EXCAVATOR_HEAD, LARGE_PLATE, BROAD_AXE_HEAD, LARGE_SWORD_BLADE, SCYTHE_HEAD, ARMOR_PLATE -> 16;
            case SHARD -> 1;
        };
    }

    public static int castingVolume(Kind kind) {
        return costUnits(kind) * MoltenFluids.INGOT / UNITS_PER_MATERIAL;
    }

    public static Stock stock(ItemStack stack) {
        if(stack.isEmpty()) return null;
        if(stack.getItem() instanceof MaterialShardItem shard) return new Stock(ToolPartItem.materialOf(stack, shard.material), UNITS_PER_SHARD);
        if(stack.is(ItemTags.LOGS)) return new Stock(Material.WOOD, 4 * UNITS_PER_MATERIAL);
        if(stack.is(Items.STICK)) return new Stock(Material.WOOD, UNITS_PER_SHARD);
        for(Material material : Material.values()) {
            if(availableForBuilder(material) && material.acceptsRepairMaterial(stack)) {
                return new Stock(material, UNITS_PER_MATERIAL / material.piecesPerUnit(stack));
            }
        }
        return null;
    }

    public static Stock stock(net.minecraft.core.RegistryAccess registries, ItemStack stack) {
        if(stack.getItem() instanceof MaterialShardItem) return stock(stack);
        var match = community.masterforge.tool.PackMaterial.find(registries, stack);
        if(match.isEmpty()) return stock(stack);
        var entry = match.get();
        Material material = Material.fromPack(entry.key().identifier(), entry.value());
        return new Stock(material, material.stockUnits(stack));
    }

    public static boolean availableForBuilder(Material material) {
        return !material.castOnly || community.masterforge.CommunityConfig.CRAFT_CASTABLE_MATERIALS.get();
    }

    public static Stock stock(Kind kind, ItemStack stack) {
        return eligible(kind, stock(stack));
    }

    public static Stock stock(net.minecraft.core.RegistryAccess registries, Kind kind, ItemStack stack) {
        return eligible(kind, stock(registries, stack));
    }

    private static Stock eligible(Kind kind, Stock stock) {
        if(kind == Kind.BOLT_CORE) return null;
        return stock != null && availableForBuilder(stock.material()) && kind.supports(stock.material()) ? stock : null;
    }

    public static int count(Kind kind, Stock stock) {
        int units = costUnits(kind);
        int consumed = (units + stock.units() - 1) / stock.units();
        // Offcuts must be representable by whole shards.
        if(stock.material().structural() && (consumed * stock.units() - units) % UNITS_PER_SHARD != 0) {
            consumed++;
        }
        return consumed;
    }

    public static Cut cut(Kind kind, ItemStack input) {
        return cut(kind, input, stock(kind, input));
    }

    public static Cut cut(net.minecraft.core.RegistryAccess registries, Kind kind, ItemStack input) {
        return cut(kind, input, stock(registries, kind, input));
    }

    private static Cut cut(Kind kind, ItemStack input, Stock stock) {
        if(stock == null) return null;
        int consumed = count(kind, stock);
        if(input.getCount() < consumed) return null;
        int remaining = consumed * stock.units() - costUnits(kind);
        return new Cut(MasterForge.part(stock.material(), kind), consumed, stock.material().structural() ? remaining / UNITS_PER_SHARD : 0);
    }
}
