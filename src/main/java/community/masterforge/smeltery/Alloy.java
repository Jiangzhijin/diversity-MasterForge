package community.masterforge.smeltery;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import community.masterforge.MasterForge;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStackTemplate;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public record Alloy(List<SizedFluidIngredient> ingredients, FluidStackTemplate result) implements Recipe<Alloy.Input> {
    private static final int MAX_INGREDIENTS = 8;
    public static final MapCodec<Alloy> CODEC = RecordCodecBuilder.mapCodec(fields -> fields.group(
        SizedFluidIngredient.CODEC.listOf(2, MAX_INGREDIENTS).fieldOf("ingredients").forGetter(Alloy::ingredients),
        FluidStackTemplate.CODEC.fieldOf("result").forGetter(Alloy::result)
    ).apply(fields, Alloy::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, Alloy> STREAM_CODEC = StreamCodec.composite(
        SizedFluidIngredient.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_INGREDIENTS)), Alloy::ingredients,
        FluidStackTemplate.STREAM_CODEC, Alloy::result, Alloy::new
    );

    public Alloy {
        ingredients = List.copyOf(ingredients);
    }

    public record Input(ResourceHandler<FluidResource> fluids) implements RecipeInput {
        @Override public int size() { return 0; }
        @Override public ItemStack getItem(int index) { throw new IndexOutOfBoundsException(index); }
        @Override public boolean isEmpty() {
            for(int slot = 0; slot < fluids.size(); slot++) if(fluids.getAmountAsInt(slot) > 0) return false;
            return true;
        }
    }

    boolean apply(ResourceHandler<FluidResource> storage) {
        int[] slots = findSources(storage);
        if(slots == null) return false;
        try(var transaction = Transaction.openRoot()) {
            for(int i = 0; i < slots.length; i++) {
                int slot = slots[i];
                int volume = ingredients.get(i).amount();
                if(storage.extract(slot, storage.getResource(slot), volume, transaction) != volume) return false;
            }
            if(storage.insert(FluidResource.of(result), result.amount(), transaction) != result.amount()) return false;
            transaction.commit();
            return true;
        }
    }

    private record Charge(int index, int volume, int[] candidates) {}

    private int[] findSources(ResourceHandler<FluidResource> storage) {
        int[] remaining = new int[storage.size()];
        var stacks = new net.neoforged.neoforge.fluids.FluidStack[storage.size()];
        long total = 0;
        for(int slot = 0; slot < storage.size(); slot++) {
            remaining[slot] = storage.getAmountAsInt(slot);
            total += remaining[slot];
            if(remaining[slot] > 0) stacks[slot] = storage.getResource(slot).toStack(remaining[slot]);
        }
        if(ingredients.stream().mapToLong(SizedFluidIngredient::amount).sum() > total) return null;
        Charge[] charges = new Charge[ingredients.size()];
        for(int i = 0; i < ingredients.size(); i++) {
            var requirement = ingredients.get(i);
            var candidates = new int[stacks.length];
            int count = 0;
            for(int slot = 0; slot < stacks.length; slot++) {
                if(stacks[slot] != null && requirement.test(stacks[slot])) candidates[count++] = slot;
            }
            if(count == 0) return null;
            charges[i] = new Charge(i, requirement.amount(), Arrays.copyOf(candidates, count));
        }
        Arrays.sort(charges, Comparator.comparingInt(charge -> charge.candidates().length));
        int[] selected = new int[charges.length];
        return assign(charges, 0, remaining, selected) ? selected : null;
    }

    // Test constrained ingredients first so a broad fluid tag cannot take the only fluid a later charge needs.
    private static boolean assign(Charge[] charges, int depth, int[] remaining, int[] selected) {
        if(depth == charges.length) return true;
        Charge charge = charges[depth];
        for(int slot : charge.candidates()) {
            if(remaining[slot] < charge.volume()) continue;
            remaining[slot] -= charge.volume();
            selected[charge.index()] = slot;
            if(assign(charges, depth + 1, remaining, selected)) return true;
            remaining[slot] += charge.volume();
        }
        return false;
    }

    @Override public boolean matches(Input input, Level level) { return findSources(input.fluids()) != null; }
    @Override public ItemStack assemble(Input input) { return ItemStack.EMPTY; }
    @Override public boolean isSpecial() { return true; }
    @Override public boolean showNotification() { return false; }
    @Override public String group() { return ""; }
    @Override public RecipeSerializer<Alloy> getSerializer() { return MasterForge.ALLOY_SERIALIZER.get(); }
    @Override public RecipeType<Alloy> getType() { return MasterForge.ALLOY_TYPE.get(); }
    @Override public PlacementInfo placementInfo() { return PlacementInfo.NOT_PLACEABLE; }
    @Override public RecipeBookCategory recipeBookCategory() { return RecipeBookCategories.FURNACE_MISC; }
}
