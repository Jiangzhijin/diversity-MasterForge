package community.tinkers2.smeltery;

import community.tinkers2.Tinkers2;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public enum Metal implements net.minecraft.util.StringRepresentable {
    IRON(0xFFA81212, () -> Items.IRON_INGOT, () -> Items.IRON_BLOCK, () -> Items.RAW_IRON),
    GOLD(0xFFF6D609, () -> Items.GOLD_INGOT, () -> Items.GOLD_BLOCK, () -> Items.RAW_GOLD),
    COPPER(0xFFD97939, () -> Items.COPPER_INGOT, () -> Items.COPPER_BLOCK.weathering().unaffected(), () -> Items.RAW_COPPER),
    TIN(0xFFC8D4DE, () -> Tinkers2.TIN_INGOT.get(), () -> Tinkers2.TIN_BLOCK_ITEM.get(), () -> Tinkers2.RAW_TIN.get()),
    BRONZE(0xFFCB903D, () -> Tinkers2.BRONZE_INGOT.get(), () -> Tinkers2.BRONZE_BLOCK_ITEM.get(), () -> Tinkers2.BRONZE_INGOT.get()),
    COBALT(0xFF2376DD, () -> Tinkers2.COBALT_INGOT.get(), () -> Tinkers2.COBALT_BLOCK_ITEM.get(), () -> Tinkers2.COBALT_ORE_ITEM.get()),
    ARDITE(0xFFDC7025, () -> Tinkers2.ARDITE_INGOT.get(), () -> Tinkers2.ARDITE_BLOCK_ITEM.get(), () -> Tinkers2.ARDITE_ORE_ITEM.get()),
    MANYULLYN(0xFFA76CD7, () -> Tinkers2.MANYULLYN_INGOT.get(), () -> Tinkers2.MANYULLYN_BLOCK_ITEM.get(), () -> Tinkers2.MANYULLYN_INGOT.get()),
    PIGIRON(0xFFEF9E9B, () -> Tinkers2.PIGIRON_INGOT.get(), () -> Tinkers2.PIGIRON_BLOCK_ITEM.get(), () -> Tinkers2.PIGIRON_INGOT.get()),
    KNIGHTSLIME(0xFFF18FF0, () -> Tinkers2.KNIGHTSLIME_INGOT.get(), () -> Tinkers2.KNIGHTSLIME_BLOCK_ITEM.get(), () -> Tinkers2.KNIGHTSLIME_INGOT.get()),
    BLOOD(0xFFAD2539, () -> Tinkers2.BLOOD_SLIMEBALL.get(), () -> Items.AIR, () -> Items.ROTTEN_FLESH),
    CLAY(0xFF9C6254, () -> Items.BRICK, () -> Items.TERRACOTTA, () -> Items.CLAY_BALL),
    PURPLE_SLIME(0xFF992FBD, () -> Tinkers2.PURPLE_SLIMEBALL.get(), () -> Items.AIR, () -> Tinkers2.PURPLE_SLIMEBALL.get()),
    SEARED_STONE(0xFF52555C, () -> Tinkers2.SEARED_BRICK.get(), () -> Tinkers2.SEARED_BRICKS_ITEM.get(), () -> Items.COBBLESTONE),
    BLUE_SLIME(0xFF58CACC, () -> Tinkers2.BLUE_SLIMEBALL.get(), () -> Items.AIR, () -> Tinkers2.BLUE_SLIMEBALL.get()),
    ALUMINUM(0xFFCCD9DD, () -> Tinkers2.ALUMINUM_INGOT.get(), () -> Tinkers2.ALUMINUM_BLOCK_ITEM.get(), () -> Tinkers2.RAW_ALUMINUM.get()),
    ALUBRASS(0xFFE4BB66, () -> Tinkers2.ALUBRASS_INGOT.get(), () -> Tinkers2.ALUBRASS_BLOCK_ITEM.get(), () -> Tinkers2.ALUBRASS_INGOT.get()),
    OBSIDIAN(0xFF3F2C57, () -> Items.OBSIDIAN, () -> Items.OBSIDIAN, () -> Items.OBSIDIAN),
    EMERALD(0xFF48E478, () -> Items.EMERALD, () -> Items.EMERALD_BLOCK, () -> Items.EMERALD_ORE),
    GLASS(0xFFABD4D8, () -> Items.GLASS_PANE, () -> Tinkers2.CLEAR_GLASS_ITEM.get(), () -> Items.SAND),
    MUD(0xFF836247, () -> Tinkers2.MUD_BRICK.get(), () -> Tinkers2.MUD_BRICKS_ITEM.get(), () -> Items.DIRT),
    WATER(0xFF456FC7, () -> Items.WATER_BUCKET, () -> Items.AIR, () -> Items.ICE),
    LAVA(0xFFFFFFFF, () -> Items.LAVA_BUCKET, () -> Items.AIR, () -> Items.LAVA_BUCKET),
    MILK(0xFFF6EFE0, () -> Items.MILK_BUCKET, () -> Items.AIR, () -> Items.MILK_BUCKET);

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

    public community.tinkers2.tool.Material toolMaterial() {
        return switch(this) {
            case IRON -> community.tinkers2.tool.Material.IRON;
            case COPPER -> community.tinkers2.tool.Material.COPPER;
            case BRONZE -> community.tinkers2.tool.Material.BRONZE;
            case COBALT -> community.tinkers2.tool.Material.COBALT;
            case ARDITE -> community.tinkers2.tool.Material.ARDITE;
            case MANYULLYN -> community.tinkers2.tool.Material.MANYULLYN;
            case PIGIRON -> community.tinkers2.tool.Material.PIGIRON;
            case KNIGHTSLIME -> community.tinkers2.tool.Material.KNIGHTSLIME;
            default -> null;
        };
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
                OBSIDIAN, EMERALD, GLASS, MUD, WATER, LAVA, MILK -> false;
            default -> true;
        };
    }

    public boolean hasIngotCast() { return canForge() || this == CLAY || this == SEARED_STONE; }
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
        };
    }

    public int coolingTicks(int millibuckets) {
        return 24 + (int)((temperature() - 300) * (long)millibuckets / 1600);
    }

    public int castMetalVolume() {
        return switch(this) {
            case GOLD -> MoltenFluids.INGOT * 2;
            case ALUBRASS -> MoltenFluids.INGOT;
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
