package community.masterforge.smeltery;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import community.masterforge.MasterForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStackTemplate;

public record Melting(Ingredient ingredient, FluidStackTemplate result, int ticks, int temperature) implements Recipe<SingleRecipeInput> {
    public static final int STANDARD_TICKS = 100;
    public static final int LAVA_TEMPERATURE = 1300;
    public static final int BLAZING_BLOOD_TEMPERATURE = 1800;
    private static final int AMBIENT_TEMPERATURE = 300;
    private static final int HEATING_INTERVAL = 4;
    private static final int HEAT_MULTIPLIER = 8;
    static final Codec<Integer> TICKS = Codec.intRange(1, 12000);
    public static final MapCodec<Melting> CODEC = RecordCodecBuilder.mapCodec(fields -> fields.group(
        Ingredient.CODEC.fieldOf("ingredient").forGetter(Melting::ingredient),
        FluidStackTemplate.CODEC.fieldOf("result").forGetter(Melting::result),
        TICKS.optionalFieldOf("time", STANDARD_TICKS).forGetter(Melting::ticks),
        Codec.intRange(0, BLAZING_BLOOD_TEMPERATURE).optionalFieldOf("temperature", 0).forGetter(Melting::temperature)
    ).apply(fields, Melting::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, Melting> STREAM_CODEC = StreamCodec.composite(
        Ingredient.CONTENTS_STREAM_CODEC, Melting::ingredient, FluidStackTemplate.STREAM_CODEC, Melting::result,
        ByteBufCodecs.VAR_INT, Melting::ticks, ByteBufCodecs.VAR_INT, Melting::temperature, Melting::new
    );

    public int heatingTicks() {
        if(temperature == 0) return ticks;
        int requiredHeat = Math.max(5, temperature - AMBIENT_TEMPERATURE) * HEAT_MULTIPLIER;
        int heatPerPulse = (LAVA_TEMPERATURE - AMBIENT_TEMPERATURE) / 100;
        return Math.ceilDiv(requiredHeat, heatPerPulse) * HEATING_INTERVAL;
    }

    public boolean accepts(ItemStack stack) { return ingredient.test(stack); }
    @Override public boolean matches(SingleRecipeInput input, Level level) { return accepts(input.item()); }
    @Override public ItemStack assemble(SingleRecipeInput input) { return ItemStack.EMPTY; }
    @Override public boolean isSpecial() { return true; }
    @Override public boolean showNotification() { return false; }
    @Override public String group() { return ""; }
    @Override public RecipeSerializer<Melting> getSerializer() { return MasterForge.MELTING_SERIALIZER.get(); }
    @Override public RecipeType<Melting> getType() { return MasterForge.MELTING_TYPE.get(); }
    @Override public PlacementInfo placementInfo() { return PlacementInfo.NOT_PLACEABLE; }
    @Override public RecipeBookCategory recipeBookCategory() { return RecipeBookCategories.FURNACE_MISC; }
}
