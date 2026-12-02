package community.masterforge.tool;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.tags.ItemTags;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ToolMaterial;
import java.util.function.Supplier;
import community.masterforge.MasterForge;

public final class Material implements StringRepresentable {
    public static final Material WOOD = new Material("wood", 35, 2F, 2F, 1F, 25, 15, ToolMaterial.WOOD, 0x997142, false, () -> Ingredient.of(BuiltInRegistries.ITEM.getOrThrow(ItemTags.PLANKS)));
    public static final Material STONE = new Material("stone", 120, 4F, 3F, 0.5F, -50, 20, ToolMaterial.STONE, 0x999999, false, () -> Ingredient.of(Items.COBBLESTONE, Items.STONE));
    public static final Material FLINT = new Material("flint", 150, 5F, 2.9F, 0.6F, -60, 40, ToolMaterial.STONE, 0x696969, false, () -> Ingredient.of(Items.FLINT));
    public static final Material BONE = new Material("bone", 200, 5.09F, 2.5F, 1.1F, 50, 65, ToolMaterial.STONE, 0xEDE6BF, false, () -> Ingredient.of(Items.BONE, Items.BONE_MEAL));
    public static final Material IRON = new Material("iron", 204, 6F, 4F, 0.85F, 60, 50, ToolMaterial.IRON, 0xD8D8D8, true, () -> Ingredient.of(Items.IRON_INGOT));
    public static final Material CACTUS = new Material("cactus", 210, 4F, 3.4F, 0.85F, 20, 50, ToolMaterial.STONE, 0x00A10F, false, () -> Ingredient.of(Items.CACTUS));
    public static final Material PAPER = new Material("paper", 12, 0.51F, 0.05F, 0.10F, 5, 15, ToolMaterial.WOOD, 0xFFFFFF, false, () -> Ingredient.of(Items.PAPER));
    public static final Material SPONGE = new Material("sponge", 1050, 3.02F, 0F, 1.2F, 250, 250, ToolMaterial.WOOD, 0xCACC4E, false, () -> Ingredient.of(Items.SPONGE));
    public static final Material COPPER = new Material("copper", 210, 5.30F, 3F, 1.05F, 30, 100, ToolMaterial.IRON, 0xED9F07, true, () -> Ingredient.of(Items.COPPER_INGOT));
    public static final Material BRONZE = new Material("bronze", 430, 6.80F, 3.5F, 1.10F, 70, 80, ToolMaterial.DIAMOND, 0xE3BD68, true, () -> Ingredient.of(MasterForge.BRONZE_INGOT.get()));
    public static final Material OBSIDIAN = new Material("obsidian", 139, 7.07F, 4.2F, .9F, -100, 90, ToolMaterial.NETHERITE, 0x601CC4, false, () -> Ingredient.of(Items.OBSIDIAN));
    public static final Material PRISMARINE = new Material("prismarine", 430, 5.5F, 6.2F, .6F, -150, 100, ToolMaterial.STONE, 0x7EDEBC, false,
        () -> Ingredient.of(Items.PRISMARINE_SHARD, Items.PRISMARINE));
    public static final Material NETHERRACK = new Material("netherrack", 270, 4.5F, 3F, .85F, -150, 75, ToolMaterial.STONE, 0xB84F4F, false, () -> Ingredient.of(Items.NETHERRACK));
    public static final Material ENDSTONE = new Material("endstone", 420, 3.23F, 3.23F, .85F, 0, 42, ToolMaterial.DIAMOND, 0xE0D890, false,
        () -> Ingredient.of(Items.END_STONE));
    public static final Material SLIME = new Material("slime", 1000, 4.24F, 1.8F, .7F, 0, 350, ToolMaterial.WOOD, 0x82C873, false,
        () -> Ingredient.of(MasterForge.GREEN_SLIME_CRYSTAL.get()));
    public static final Material BLUESLIME = new Material("blueslime", 780, 4.03F, 1.8F, 1.3F, -50, 200, ToolMaterial.WOOD, 0x74C8C7, false,
        () -> Ingredient.of(MasterForge.BLUE_SLIME_CRYSTAL.get()));
    public static final Material MAGMASLIME = new Material("magmaslime", 600, 2.1F, 7F, .85F, -200, 150, ToolMaterial.WOOD, 0xFF960D, false,
        () -> Ingredient.of(MasterForge.MAGMA_SLIME_CRYSTAL.get()));
    public static final Material FIREWOOD = new Material("firewood", 550, 6F, 5.5F, 1F, -200, 150, ToolMaterial.WOOD, 0xCC5300, false,
        () -> Ingredient.of(MasterForge.FIREWOOD_ITEM.get()));
    public static final Material COBALT = new Material("cobalt", 780, 12F, 4.1F, .9F, 100, 300, ToolMaterial.NETHERITE, 0x2376DD, true,
        () -> Ingredient.of(MasterForge.COBALT_INGOT.get()));
    public static final Material ARDITE = new Material("ardite", 990, 3.5F, 3.6F, 1.4F, -200, 450, ToolMaterial.NETHERITE, 0xDC7025, true,
        () -> Ingredient.of(MasterForge.ARDITE_INGOT.get()));
    public static final Material MANYULLYN = new Material("manyullyn", 820, 7.02F, 8.72F, .5F, 250, 50, ToolMaterial.NETHERITE, 0xA76CD7, true,
        () -> Ingredient.of(MasterForge.MANYULLYN_INGOT.get()));
    public static final Material PIGIRON = new Material("pigiron", 380, 6.2F, 4.5F, 1.2F, 0, 170, ToolMaterial.IRON, 0xEF9E9B, true,
        () -> Ingredient.of(MasterForge.PIGIRON_INGOT.get()));
    public static final Material KNIGHTSLIME = new Material("knightslime", 850, 5.8F, 5.1F, .5F, 500, 125, ToolMaterial.DIAMOND, 0xF18FF0, true,
        () -> Ingredient.of(MasterForge.KNIGHTSLIME_INGOT.get()));
    public static final Material STRING = new Material("string", 0, 0F, 0F, 1F, 0, 0, ToolMaterial.WOOD, 0xFFFFFF, false, () -> Ingredient.of(Items.STRING));
    public static final Material FEATHER = new Material("feather", 0, 0F, 0F, 1F, 0, 0, ToolMaterial.WOOD, 0xFFFFFF, false, () -> Ingredient.of(Items.FEATHER));
    public static final Material VINE = new Material("vine", 0, 0F, 0F, 1F, 0, 0, ToolMaterial.WOOD, 0x668F35, false, () -> Ingredient.of(Items.VINE));
    public static final Material LEAF = new Material("leaf", 0, 0F, 0F, 1F, 0, 0, ToolMaterial.WOOD, 0x719747, false, () -> Ingredient.of(BuiltInRegistries.ITEM.getOrThrow(ItemTags.LEAVES)));
    public static final Material SLIMEVINE_BLUE = new Material("slimevine_blue", 0, 0F, 0F, 1F, 0, 0, ToolMaterial.WOOD, 0x74C8C7, false,
        () -> Ingredient.of(MasterForge.BLUE_SLIME_VINE_ITEM.get()));
    public static final Material SLIMEVINE_PURPLE = new Material("slimevine_purple", 0, 0F, 0F, 1F, 0, 0, ToolMaterial.WOOD, 0xC873C8, false,
        () -> Ingredient.of(MasterForge.PURPLE_SLIME_VINE_ITEM.get()));
    public static final Material SLIMELEAF_BLUE = new Material("slimeleaf_blue", 0, 0F, 0F, 1F, 0, 0, ToolMaterial.WOOD, 0x74C8C7, false,
        () -> Ingredient.of(MasterForge.BLUE_SLIME_FOLIAGE_ITEM.get()));
    public static final Material SLIMELEAF_ORANGE = new Material("slimeleaf_orange", 0, 0F, 0F, 1F, 0, 0, ToolMaterial.WOOD, 0xFF960D, false,
        () -> Ingredient.of(MasterForge.ORANGE_SLIME_FOLIAGE_ITEM.get()));
    public static final Material SLIMELEAF_PURPLE = new Material("slimeleaf_purple", 0, 0F, 0F, 1F, 0, 0, ToolMaterial.WOOD, 0xC873C8, false,
        () -> Ingredient.of(MasterForge.PURPLE_SLIME_FOLIAGE_ITEM.get()));
    public static final Material BLAZE = new Material("blaze", 0, 0F, 0F, 1F, 0, 0, ToolMaterial.WOOD, 0xF9C150, false, () -> Ingredient.of(Items.BLAZE_ROD));
    public static final Material REED = new Material("reed", 0, 0F, 0F, 1F, 0, 0, ToolMaterial.WOOD, 0x99B94F, false, () -> Ingredient.of(Items.SUGAR_CANE));
    public static final Material ICE = new Material("ice", 0, 0F, 0F, 1F, 0, 0, ToolMaterial.WOOD, 0x9BD3F3, false, () -> Ingredient.of(Items.PACKED_ICE));
    public static final Material END_ROD = new Material("end_rod", 0, 0F, 0F, 1F, 0, 0, ToolMaterial.WOOD, 0xEEF0DC, false, () -> Ingredient.of(Items.END_ROD));

    public enum Builtin { WOOD, STONE, FLINT, BONE, IRON, CACTUS, PAPER, SPONGE, COPPER, BRONZE, OBSIDIAN, PRISMARINE, NETHERRACK, ENDSTONE, SLIME, BLUESLIME, MAGMASLIME, FIREWOOD, COBALT, ARDITE, MANYULLYN, PIGIRON, KNIGHTSLIME, STRING, FEATHER, VINE, LEAF, SLIMEVINE_BLUE, SLIMEVINE_PURPLE, SLIMELEAF_BLUE, SLIMELEAF_ORANGE, SLIMELEAF_PURPLE, BLAZE, REED, ICE, END_ROD }
    private static final Material[] BUILTINS = { WOOD, STONE, FLINT, BONE, IRON, CACTUS, PAPER, SPONGE, COPPER, BRONZE, OBSIDIAN, PRISMARINE, NETHERRACK, ENDSTONE, SLIME, BLUESLIME, MAGMASLIME, FIREWOOD, COBALT, ARDITE, MANYULLYN, PIGIRON, KNIGHTSLIME, STRING, FEATHER, VINE, LEAF, SLIMEVINE_BLUE, SLIMEVINE_PURPLE, SLIMELEAF_BLUE, SLIMELEAF_ORANGE, SLIMELEAF_PURPLE, BLAZE, REED, ICE, END_ROD };
    public static Material[] values() { return BUILTINS.clone(); }

    private record Definition(net.minecraft.resources.Identifier id, PackMaterial material) {
        private static final Codec<Definition> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.create(fields -> fields.group(
            net.minecraft.resources.Identifier.CODEC.fieldOf("id").forGetter(Definition::id),
            Codec.lazyInitialized(() -> PackMaterial.CODEC).fieldOf("definition").forGetter(Definition::material)
        ).apply(fields, Definition::new));
    }

    static final Codec<Material> LEGACY = Codec.STRING.comapFlatMap(
        id -> java.util.Arrays.stream(BUILTINS).filter(material -> material.id.equals(id)).findFirst()
            .map(com.mojang.serialization.DataResult::success)
            .orElseGet(() -> com.mojang.serialization.DataResult.error(() -> "Unknown material " + id)),
        material -> material.id);
    public static final Codec<Material> CODEC = Codec.either(LEGACY, Definition.CODEC).xmap(
        either -> either.map(material -> material, definition -> fromPack(definition.id(), definition.material())),
        material -> material.definition == null ? com.mojang.datafixers.util.Either.left(material)
            : com.mojang.datafixers.util.Either.right(material.definition));

    private Definition definition;
    PackMaterial.ArmorStats armorStats() {
        return definition == null ? PackMaterial.ArmorStats.DEFAULT : definition.material().armor();
    }

    public Material base() { return definition == null ? this : definition.material().base(); }
    public Builtin builtin() { return Builtin.valueOf(base().id.toUpperCase(java.util.Locale.ROOT)); }
    public java.util.stream.Stream<PackTrait> packTraits() {
        return definition == null ? java.util.stream.Stream.empty() : definition.material().allTraits();
    }

    public net.minecraft.network.chat.Component displayName() {
        if (definition == null) return net.minecraft.network.chat.Component.translatable("material.masterforge." + id);
        var key = definition.id();
        var path = key.getPath();
        var fallback = path.substring(path.lastIndexOf('/') + 1).replace('_', ' ');
        var ingredientName = definition.material().ingredient().items()
            .map(item -> new net.minecraft.world.item.ItemStack(item.value()).getHoverName())
            .findFirst();
        return net.minecraft.network.chat.Component.translatableWithFallback(
            "material." + key.getNamespace() + "." + path.replace('/', '.'),
            ingredientName.map(ignored -> "%s").orElse(fallback),
            ingredientName.orElse(net.minecraft.network.chat.Component.literal(fallback)));
    }

    int extraUpgradeSlots() { return definition == null ? 0 : definition.material().extraUpgradeSlots(); }

    public boolean fromPack() { return definition != null; }

    public static Material fromPack(net.minecraft.resources.Identifier id, PackMaterial data) {
        if (id.getNamespace().equals(community.masterforge.MasterForge.LEGACY_MOD_ID)) {
            id = net.minecraft.resources.Identifier.fromNamespaceAndPath(community.masterforge.MasterForge.MOD_ID, id.getPath());
        }
        Material material = new Material(id.toString(), data.headDurability(), data.speed(), data.attack(),
            data.handleMultiplier(), data.handleDurability(), data.extraDurability(), data.base().harvestMaterial,
            data.color(), data.castOnly(), data::ingredient);
        material.definition = new Definition(id, data);
        return material;
    }

    public int stockUnits(ItemStack stack) {
        return definition == null ? 4 / piecesPerUnit(stack) : definition.material().unitsPerItem();
    }

    @Override public boolean equals(Object other) { return other instanceof Material material && id.equals(material.id); }
    @Override public int hashCode() { return id.hashCode(); }

    public final String id;
    public final int headDurability;
    public final float speed;
    public final float attack;
    public final float handleMultiplier;
    public final int handleDurability;
    public final int extraDurability;
    public final ToolMaterial harvestMaterial;
    public final int color;
    public final boolean castOnly;
    private final Supplier<Ingredient> repairIngredient;

    Material(String id, int headDurability, float speed, float attack, float handleMultiplier,
             int handleDurability, int extraDurability, ToolMaterial harvestMaterial, int color, boolean castOnly,
             Supplier<Ingredient> repairIngredient) {
        this.color = color;
        this.castOnly = castOnly;
        this.repairIngredient = repairIngredient;
        this.id = id;
        this.headDurability = headDurability;
        this.speed = speed;
        this.attack = attack;
        this.handleMultiplier = handleMultiplier;
        this.handleDurability = handleDurability;
        this.extraDurability = extraDurability;
        this.harvestMaterial = harvestMaterial;
    }

    public boolean structural() {
        return switch(builtin()) {
            case STRING, FEATHER, VINE, LEAF, SLIMEVINE_BLUE, SLIMEVINE_PURPLE, SLIMELEAF_BLUE, SLIMELEAF_ORANGE, SLIMELEAF_PURPLE, BLAZE, REED, ICE, END_ROD -> false;
            default -> true;
        };
    }

    public boolean isSlimeLeaf() {
        return this == SLIMELEAF_BLUE || this == SLIMELEAF_ORANGE || this == SLIMELEAF_PURPLE;
    }

    public boolean acceptsRepairMaterial(ItemStack stack) {
        return repairIngredient.get().test(stack);
    }

    public java.util.stream.Stream<ItemStack> ingredients() {
        return repairIngredient.get().items().map(ItemStack::new);
    }

    /** Number of items needed for one unit of this material. */
    public int piecesPerUnit(ItemStack stack) {
        if(this == LEAF || isSlimeLeaf()) return 2;
        return this == PAPER || stack.is(Items.BONE_MEAL) || stack.is(Items.PRISMARINE_SHARD) ? 4 : 1;
    }

    @Override
    public String getSerializedName() { return id; }
}
