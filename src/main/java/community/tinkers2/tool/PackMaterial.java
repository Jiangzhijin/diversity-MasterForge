package community.tinkers2.tool;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.NewDatapackRegistryEvent;

public record PackMaterial(Ingredient ingredient, Material base, int color, int headDurability,
                           float speed, float attack, float handleMultiplier, int handleDurability,
                           int extraDurability, int unitsPerItem, java.util.Optional<PackTrait> trait, java.util.List<PackTrait> traits) {
    public static final ResourceKey<Registry<PackMaterial>> KEY = ResourceKey.createRegistryKey(
        Identifier.fromNamespaceAndPath("tinkers2", "tool_material"));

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
        PackTrait.CODEC.listOf(0, 4).optionalFieldOf("traits", java.util.List.of()).forGetter(PackMaterial::traits)
    ).apply(fields, PackMaterial::new));

    public java.util.stream.Stream<PackTrait> allTraits() {
        return traits.isEmpty() ? trait.stream() : traits.stream();
    }

    public static java.util.Optional<net.minecraft.core.Holder.Reference<PackMaterial>> find(
            net.minecraft.core.RegistryAccess registries, net.minecraft.world.item.ItemStack ingredient) {
        if (ingredient.isEmpty()) return java.util.Optional.empty();
        return registries.lookupOrThrow(KEY).listElements()
            .filter(entry -> entry.value().ingredient().test(ingredient))
            .sorted(java.util.Comparator.comparing(entry -> entry.key().identifier().toString()))
            .findFirst();
    }

    public static net.minecraft.core.Holder<PackMaterial> resolve(
            net.minecraft.core.RegistryAccess registries, Identifier id) {
        return registries.lookupOrThrow(KEY).getOrThrow(ResourceKey.create(KEY, id));
    }

    public static void register(NewDatapackRegistryEvent event) {
        event.worldRegistry(KEY, CODEC, CODEC);
    }
}
