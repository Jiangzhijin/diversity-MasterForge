package community.masterforge.gadget;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import community.masterforge.MasterForge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

public record DryingRecipe(Ingredient ingredient, ItemStackTemplate output, int ticks) implements Recipe<SingleRecipeInput> {
    public static final MapCodec<DryingRecipe> CODEC = RecordCodecBuilder.mapCodec(fields -> fields.group(
        Ingredient.CODEC.fieldOf("ingredient").forGetter(DryingRecipe::ingredient),
        ItemStackTemplate.CODEC.fieldOf("result").forGetter(DryingRecipe::output),
        ExtraCodecs.POSITIVE_INT.fieldOf("time").forGetter(DryingRecipe::ticks)
    ).apply(fields, DryingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, DryingRecipe> STREAM_CODEC = StreamCodec.composite(
        Ingredient.CONTENTS_STREAM_CODEC, DryingRecipe::ingredient,
        ItemStackTemplate.STREAM_CODEC, DryingRecipe::output,
        ByteBufCodecs.VAR_INT, DryingRecipe::ticks, DryingRecipe::new
    );

    @Override public boolean matches(SingleRecipeInput input, Level level) { return ingredient.test(input.item()); }
    @Override public ItemStack assemble(SingleRecipeInput input) { return output.create(); }
    @Override public boolean isSpecial() { return true; }
    @Override public boolean showNotification() { return false; }
    @Override public String group() { return ""; }
    @Override public RecipeSerializer<DryingRecipe> getSerializer() { return MasterForge.DRYING_SERIALIZER.get(); }
    @Override public RecipeType<DryingRecipe> getType() { return MasterForge.DRYING_TYPE.get(); }
    @Override public PlacementInfo placementInfo() { return PlacementInfo.NOT_PLACEABLE; }
    @Override public RecipeBookCategory recipeBookCategory() { return RecipeBookCategories.FURNACE_MISC; }
}
