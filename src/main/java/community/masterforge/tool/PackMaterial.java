package community.masterforge.tool;

import com.mojang.serialization.Codec;
import community.masterforge.MasterForge;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.NewDatapackRegistryEvent;

public record PackMaterial(Ingredient ingredient, Material base, int color, int headDurability,
                           float speed, float attack, float handleMultiplier, int handleDurability,
                           int extraDurability, int unitsPerItem, java.util.Optional<PackTrait> trait, java.util.List<PackTrait> traits, ArmorStats armor, int extraUpgradeSlots, boolean castOnly) {
    public record ArmorStats(java.util.Optional<Float> coreDurability, float coreMultiplier,
                             java.util.Optional<Float> platesArmor, java.util.Optional<Float> platesToughness,
                             java.util.Optional<Float> platesDurability, java.util.Optional<Float> trimToughness,
                             float trimKnockbackResistance, java.util.Optional<Float> trimDurability) {
        private static final Codec<Float> STAT = Codec.floatRange(0, 100000);
        static final ArmorStats DEFAULT = new ArmorStats(java.util.Optional.empty(), 1F,
            java.util.Optional.empty(), java.util.Optional.empty(), java.util.Optional.empty(),
            java.util.Optional.empty(), 0F, java.util.Optional.empty());
        static final Codec<ArmorStats> CODEC = RecordCodecBuilder.create(fields -> fields.group(
            STAT.optionalFieldOf("core_durability").forGetter(ArmorStats::coreDurability),
            Codec.floatRange(0, 10).optionalFieldOf("core_multiplier", 1F).forGetter(ArmorStats::coreMultiplier),
            STAT.optionalFieldOf("plates_armor").forGetter(ArmorStats::platesArmor),
            STAT.optionalFieldOf("plates_toughness").forGetter(ArmorStats::platesToughness),
            STAT.optionalFieldOf("plates_durability").forGetter(ArmorStats::platesDurability),
            STAT.optionalFieldOf("trim_toughness").forGetter(ArmorStats::trimToughness),
            Codec.floatRange(0, 1).optionalFieldOf("trim_knockback_resistance", 0F).forGetter(ArmorStats::trimKnockbackResistance),
            STAT.optionalFieldOf("trim_durability").forGetter(ArmorStats::trimDurability)
        ).apply(fields, ArmorStats::new));
    }

    public static final ResourceKey<Registry<PackMaterial>> KEY = ResourceKey.createRegistryKey(
        Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "tool_material"));
    private static final ResourceKey<Registry<PackMaterial>> LEGACY_KEY = ResourceKey.createRegistryKey(
        Identifier.fromNamespaceAndPath(MasterForge.LEGACY_MOD_ID, "tool_material"));

    public static java.util.stream.Stream<net.minecraft.core.Holder.Reference<PackMaterial>> definitions(
            net.minecraft.core.RegistryAccess registries) {
        var current = registries.lookupOrThrow(KEY);
        var legacyOnly = registries.lookup(LEGACY_KEY).stream()
            .flatMap(net.minecraft.core.HolderLookup.RegistryLookup::listElements)
            .filter(entry -> current.get(ResourceKey.create(KEY, entry.key().identifier())).isEmpty());
        return java.util.stream.Stream.concat(current.listElements(), legacyOnly);
    }

    public static final Codec<PackMaterial> CODEC = RecordCodecBuilder.create(fields -> fields.group(
        Ingredient.CODEC.fieldOf("ingredient").forGetter(PackMaterial::ingredient),
        Material.LEGACY.fieldOf("base").forGetter(PackMaterial::base),
        Codec.intRange(0, 0xFFFFFF).fieldOf("color").forGetter(PackMaterial::color),
        Codec.intRange(1, 1000000).fieldOf("head_durability").forGetter(PackMaterial::headDurability),
        Codec.floatRange(0, 10000).fieldOf("speed").forGetter(PackMaterial::speed),
        Codec.floatRange(0, 10000).fieldOf("attack").forGetter(PackMaterial::attack),
        Codec.floatRange(0, 100).optionalFieldOf("handle_multiplier", 1F).forGetter(PackMaterial::handleMultiplier),
        Codec.intRange(-1000000, 1000000).optionalFieldOf("handle_durability", 0).forGetter(PackMaterial::handleDurability),
        Codec.intRange(0, 1000000).optionalFieldOf("extra_durability", 0).forGetter(PackMaterial::extraDurability),
        Codec.intRange(1, 64).optionalFieldOf("units_per_item", 4).forGetter(PackMaterial::unitsPerItem),
        PackTrait.CODEC.optionalFieldOf("trait").forGetter(PackMaterial::trait),
        PackTrait.CODEC.listOf(0, 4).optionalFieldOf("traits", java.util.List.of()).forGetter(PackMaterial::traits),
        ArmorStats.CODEC.optionalFieldOf("armor", ArmorStats.DEFAULT).forGetter(PackMaterial::armor),
        Codec.intRange(0, 3).optionalFieldOf("extra_upgrade_slots", 0).forGetter(PackMaterial::extraUpgradeSlots),
        Codec.BOOL.optionalFieldOf("cast_only", false).forGetter(PackMaterial::castOnly)
    ).apply(fields, PackMaterial::new));

    public java.util.stream.Stream<PackTrait> allTraits() {
        return traits.isEmpty() ? trait.stream() : traits.stream();
    }

    public static java.util.Optional<net.minecraft.core.Holder.Reference<PackMaterial>> find(
            net.minecraft.core.RegistryAccess registries, net.minecraft.world.item.ItemStack ingredient) {
        if (ingredient.isEmpty()) return java.util.Optional.empty();
        return definitions(registries)
            .filter(entry -> entry.value().ingredient().test(ingredient))
            .sorted(java.util.Comparator.comparing(entry -> entry.key().identifier().toString()))
            .findFirst();
    }

    public static net.minecraft.core.Holder<PackMaterial> resolve(
            net.minecraft.core.RegistryAccess registries, Identifier id) {
        return registries.lookupOrThrow(KEY).get(ResourceKey.create(KEY, id))
            .orElseGet(() -> registries.lookupOrThrow(LEGACY_KEY).getOrThrow(ResourceKey.create(LEGACY_KEY, id)));
    }

    public static void register(NewDatapackRegistryEvent event) {
        event.worldRegistry(KEY, CODEC, CODEC);
        event.worldRegistry(LEGACY_KEY, CODEC, CODEC);
    }
}
