package community.masterforge.smeltery;

import community.masterforge.MasterForge;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public enum Metal implements net.minecraft.util.StringRepresentable {
    IRON(0xFFA81212, () -> Items.IRON_INGOT, () -> Items.IRON_BLOCK, () -> Items.RAW_IRON),
    GOLD(0xFFF6D609, () -> Items.GOLD_INGOT, () -> Items.GOLD_BLOCK, () -> Items.RAW_GOLD),
    COPPER(0xFFD97939, () -> Items.COPPER_INGOT, () -> Items.COPPER_BLOCK.weathering().unaffected(), () -> Items.RAW_COPPER),
    TIN(0xFFC8D4DE, () -> MasterForge.TIN_INGOT.get(), () -> MasterForge.TIN_BLOCK_ITEM.get(), () -> MasterForge.RAW_TIN.get()),
    BRONZE(0xFFCB903D, () -> MasterForge.BRONZE_INGOT.get(), () -> MasterForge.BRONZE_BLOCK_ITEM.get(), () -> MasterForge.BRONZE_INGOT.get()),
    COBALT(0xFF2376DD, () -> MasterForge.COBALT_INGOT.get(), () -> MasterForge.COBALT_BLOCK_ITEM.get(), () -> MasterForge.COBALT_ORE_ITEM.get()),
    ARDITE(0xFFDC7025, () -> MasterForge.ARDITE_INGOT.get(), () -> MasterForge.ARDITE_BLOCK_ITEM.get(), () -> MasterForge.ARDITE_ORE_ITEM.get()),
    MANYULLYN(0xFFA76CD7, () -> MasterForge.MANYULLYN_INGOT.get(), () -> MasterForge.MANYULLYN_BLOCK_ITEM.get(), () -> MasterForge.MANYULLYN_INGOT.get()),
    PIGIRON(0xFFEF9E9B, () -> MasterForge.PIGIRON_INGOT.get(), () -> MasterForge.PIGIRON_BLOCK_ITEM.get(), () -> MasterForge.PIGIRON_INGOT.get()),
    KNIGHTSLIME(0xFFF18FF0, () -> MasterForge.KNIGHTSLIME_INGOT.get(), () -> MasterForge.KNIGHTSLIME_BLOCK_ITEM.get(), () -> MasterForge.KNIGHTSLIME_INGOT.get()),
    BLOOD(0xFFAD2539, () -> MasterForge.BLOOD_SLIMEBALL.get(), () -> Items.AIR, () -> Items.ROTTEN_FLESH),
    CLAY(0xFF9C6254, () -> Items.BRICK, () -> Items.TERRACOTTA, () -> Items.CLAY_BALL),
    PURPLE_SLIME(0xFF992FBD, () -> MasterForge.PURPLE_SLIMEBALL.get(), () -> Items.AIR, () -> MasterForge.PURPLE_SLIMEBALL.get()),
    SEARED_STONE(0xFF52555C, () -> MasterForge.SEARED_BRICK.get(), () -> MasterForge.SEARED_BRICKS_ITEM.get(), () -> Items.COBBLESTONE),
    BLUE_SLIME(0xFF58CACC, () -> MasterForge.BLUE_SLIMEBALL.get(), () -> Items.AIR, () -> MasterForge.BLUE_SLIMEBALL.get()),
    ALUMINUM(0xFFCCD9DD, () -> MasterForge.ALUMINUM_INGOT.get(), () -> MasterForge.ALUMINUM_BLOCK_ITEM.get(), () -> MasterForge.RAW_ALUMINUM.get()),
    ALUBRASS(0xFFE4BB66, () -> MasterForge.ALUBRASS_INGOT.get(), () -> MasterForge.ALUBRASS_BLOCK_ITEM.get(), () -> MasterForge.ALUBRASS_INGOT.get()),
    OBSIDIAN(0xFF3F2C57, () -> Items.OBSIDIAN, () -> Items.OBSIDIAN, () -> Items.OBSIDIAN),
    EMERALD(0xFF48E478, () -> Items.EMERALD, () -> Items.EMERALD_BLOCK, () -> Items.EMERALD_ORE),
    GLASS(0xFFABD4D8, () -> Items.GLASS_PANE, () -> MasterForge.CLEAR_GLASS_ITEM.get(), () -> Items.SAND),
    MUD(0xFF836247, () -> MasterForge.MUD_BRICK.get(), () -> MasterForge.MUD_BRICKS_ITEM.get(), () -> Items.DIRT),
    WATER(0xFF456FC7, () -> Items.WATER_BUCKET, () -> Items.AIR, () -> Items.ICE),
    LAVA(0xFFFFFFFF, () -> Items.LAVA_BUCKET, () -> Items.AIR, () -> Items.LAVA_BUCKET),
    MILK(0xFFF6EFE0, () -> Items.MILK_BUCKET, () -> Items.AIR, () -> Items.MILK_BUCKET),
    BLAZING_BLOOD(0xFFFF851B, () -> Items.AIR, () -> Items.AIR, () -> Items.BLAZE_ROD),
    ROSE_GOLD(0xFFF3A384, () -> MasterForge.ROSE_GOLD_INGOT.get(), () -> Items.AIR, () -> MasterForge.ROSE_GOLD_INGOT.get());

    public final int color;
    private final Supplier<Item> ingot, block, raw;

    Metal(int color, Supplier<Item> ingot, Supplier<Item> block, Supplier<Item> raw) {
        this.color = color;
        this.ingot = ingot;
        this.block = block;
        this.raw = raw;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }
    @Override public String getSerializedName() { return id(); }

    public community.masterforge.tool.Material toolMaterial() {
        return switch(this) {
            case IRON -> community.masterforge.tool.Material.IRON;
            case COPPER -> community.masterforge.tool.Material.COPPER;
            case BRONZE -> community.masterforge.tool.Material.BRONZE;
            case COBALT -> community.masterforge.tool.Material.COBALT;
            case ARDITE -> community.masterforge.tool.Material.ARDITE;
            case MANYULLYN -> community.masterforge.tool.Material.MANYULLYN;
            case PIGIRON -> community.masterforge.tool.Material.PIGIRON;
            case KNIGHTSLIME -> community.masterforge.tool.Material.KNIGHTSLIME;
            default -> null;
        };
    }

    public community.masterforge.tool.Material toolMaterial(net.minecraft.core.RegistryAccess registries) {
        if (this != ROSE_GOLD || registries == null) return toolMaterial();
        var id = net.minecraft.resources.Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "rose_gold");
        return registries.lookupOrThrow(community.masterforge.tool.PackMaterial.KEY)
            .get(net.minecraft.resources.ResourceKey.create(community.masterforge.tool.PackMaterial.KEY, id))
            .map(entry -> community.masterforge.tool.Material.fromPack(id, entry.value())).orElse(null);
    }

    public static boolean isIngot(ItemStack stack) {
        for(Metal metal : values()) if(metal.hasIngotCast() && stack.is(metal.ingot())) return true;
        return false;
    }

    public Item ingot() { return ingot.get(); }
    public Item block() { return block.get(); }
    public Item raw() { return raw.get(); }

    public static Metal read(String name) {
        for(Metal metal : values()) if(metal.name().equals(name)) return metal;
        return null;
    }

    public boolean canForge() {
        return switch(this) {
            case BLOOD, CLAY, BLUE_SLIME, PURPLE_SLIME, SEARED_STONE,
                OBSIDIAN, EMERALD, GLASS, MUD, WATER, LAVA, MILK, BLAZING_BLOOD, ROSE_GOLD -> false;
            default -> true;
        };
    }

    public boolean hasIngotCast() { return canForge() || this == CLAY || this == SEARED_STONE || this == ROSE_GOLD; }
    public int ingotCastVolume() { return this == SEARED_STONE ? 72 : MoltenFluids.INGOT; }
    public int temperature() {
        return switch(this) {
            case IRON -> 769;
            case GOLD -> 532;
            case COPPER -> 542;
            case TIN -> 350;
            case BRONZE -> 475;
            case COBALT -> 950;
            case ARDITE -> 860;
            case MANYULLYN -> 1000;
            case PIGIRON -> 600;
            case KNIGHTSLIME -> 520;
            case BLOOD -> 336;
            case CLAY -> 700;
            case PURPLE_SLIME -> 370;
            case SEARED_STONE -> 800;
            case BLUE_SLIME -> 310;
            case ALUMINUM -> 330;
            case ALUBRASS -> 500;
            case OBSIDIAN -> 1000;
            case EMERALD -> 999;
            case GLASS -> 625;
            case MUD -> 500;
            case WATER -> 300;
            case LAVA -> 1300;
            case MILK -> 320;
            case BLAZING_BLOOD -> Melting.BLAZING_BLOOD_TEMPERATURE;
            case ROSE_GOLD -> 550;
        };
    }

    public int coolingTicks(int millibuckets) {
        return 24 + (int)((temperature() - 300) * (long)millibuckets / 1600);
    }

    public int castMetalVolume() {
        return switch(this) {
            case GOLD, ALUBRASS -> MoltenFluids.INGOT;
            default -> 0;
        };
    }
    public int basinVolume() {
        return switch(this) {
            case SEARED_STONE -> 288;
            case CLAY -> 576;
            default -> canForge() ? MoltenFluids.INGOT * 9 : 0;
        };
    }

}
