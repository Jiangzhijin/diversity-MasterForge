package community.masterforge.smeltery;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import community.masterforge.MasterForge;
import java.util.List;
import java.util.Optional;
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
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import net.neoforged.neoforge.transfer.fluid.FluidResource;

public record TableCastingRecipe(Optional<Ingredient> mold, SizedFluidIngredient fluid, ItemStackTemplate output,
        int ticks, boolean consumeMold, boolean basin) implements Recipe<TableCastingRecipe.Input> {
    public static final int MAX_TICKS = 72000;
    private static volatile List<TableCastingRecipe> clientRecipes = List.of();
    public static final MapCodec<TableCastingRecipe> CODEC = RecordCodecBuilder.mapCodec(fields -> fields.group(
        Ingredient.CODEC.optionalFieldOf("mold").forGetter(TableCastingRecipe::mold),
        SizedFluidIngredient.CODEC.fieldOf("fluid").forGetter(TableCastingRecipe::fluid),
        ItemStackTemplate.CODEC.fieldOf("result").forGetter(TableCastingRecipe::output),
        ExtraCodecs.intRange(1, MAX_TICKS).fieldOf("time").forGetter(TableCastingRecipe::ticks),
        com.mojang.serialization.Codec.BOOL.optionalFieldOf("consume_mold", true).forGetter(TableCastingRecipe::consumeMold),
        com.mojang.serialization.Codec.BOOL.optionalFieldOf("basin", false).forGetter(TableCastingRecipe::basin)
    ).apply(fields, TableCastingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, TableCastingRecipe> STREAM_CODEC = StreamCodec.composite(
        Ingredient.OPTIONAL_CONTENTS_STREAM_CODEC, TableCastingRecipe::mold,
        SizedFluidIngredient.STREAM_CODEC, TableCastingRecipe::fluid,
        ItemStackTemplate.STREAM_CODEC, TableCastingRecipe::output,
        ByteBufCodecs.VAR_INT, TableCastingRecipe::ticks,
        ByteBufCodecs.BOOL, TableCastingRecipe::consumeMold,
        ByteBufCodecs.BOOL, TableCastingRecipe::basin, TableCastingRecipe::new
    );

    public record Input(ItemStack mold, FluidResource fluid, boolean basin) implements RecipeInput {
        @Override public boolean isEmpty() { return false; }
        @Override public int size() { return 1; }
        @Override public ItemStack getItem(int index) {
            if(index != 0) throw new IndexOutOfBoundsException(index);
            return mold;
        }
    }

    public static void setClientRecipes(List<net.minecraft.world.item.crafting.RecipeHolder<TableCastingRecipe>> recipes) {
        clientRecipes = recipes.stream().map(net.minecraft.world.item.crafting.RecipeHolder::value).toList();
    }

    static boolean clientAccepts(ItemStack stack, boolean basin) {
        return clientRecipes.stream().anyMatch(recipe -> recipe.basin == basin && recipe.matchesMold(stack));
    }

    private boolean matchesMold(ItemStack stack) {
        return mold.isEmpty() ? stack.isEmpty() : mold.get().test(stack);
    }

    @Override public boolean matches(Input input, Level level) {
        return basin == input.basin() && matchesMold(input.mold())
            && (input.fluid().isEmpty() || fluid.test(input.fluid().toStack(fluid.amount())));
    }

    @Override public ItemStack assemble(Input input) { return output.create(); }
    @Override public boolean isSpecial() { return true; }
    @Override public boolean showNotification() { return false; }
    @Override public String group() { return ""; }
    @Override public RecipeSerializer<TableCastingRecipe> getSerializer() { return MasterForge.TABLE_CASTING_SERIALIZER.get(); }
    @Override public RecipeType<TableCastingRecipe> getType() { return MasterForge.TABLE_CASTING_TYPE.get(); }
    @Override public PlacementInfo placementInfo() { return PlacementInfo.NOT_PLACEABLE; }
    @Override public RecipeBookCategory recipeBookCategory() { return RecipeBookCategories.FURNACE_MISC; }
}
