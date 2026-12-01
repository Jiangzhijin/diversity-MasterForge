package community.tinkers2.client;

import community.tinkers2.Tinkers2;
import community.tinkers2.gadget.DryingRecipe;
import community.tinkers2.smeltery.TableCastingRecipe;
import community.tinkers2.smeltery.Alloy;
import community.tinkers2.smeltery.Melting;
import net.minecraft.world.item.ItemStack;
import java.util.List;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;

@EventBusSubscriber(modid = Tinkers2.MOD_ID, value = Dist.CLIENT)
public final class FoundryRecipeView {
    private static List<RecipeHolder<Alloy>> alloys = List.of();
    private static List<RecipeHolder<Melting>> melting = List.of();
    private static List<RecipeHolder<DryingRecipe>> drying = List.of();
    private static List<RecipeHolder<TableCastingRecipe>> tableCasting = List.of();

    private FoundryRecipeView() {}

    public static List<RecipeHolder<Melting>> melting() { return melting; }
    public static boolean canMelt(ItemStack stack) {
        return !stack.isEmpty() && melting.stream().anyMatch(recipe -> recipe.value().accepts(stack));
    }

    public static List<RecipeHolder<Alloy>> alloys() { return alloys; }
    public static List<RecipeHolder<DryingRecipe>> drying() { return drying; }
    public static List<RecipeHolder<TableCastingRecipe>> tableCasting() { return tableCasting; }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void recipes(RecipesReceivedEvent event) {
        alloys = List.copyOf(event.getRecipeMap().byType(Tinkers2.ALLOY_TYPE.get()));
        melting = List.copyOf(event.getRecipeMap().byType(Tinkers2.MELTING_TYPE.get()));
        drying = List.copyOf(event.getRecipeMap().byType(Tinkers2.DRYING_TYPE.get()));
        tableCasting = List.copyOf(event.getRecipeMap().byType(Tinkers2.TABLE_CASTING_TYPE.get()));
        TableCastingRecipe.setClientRecipes(tableCasting);
    }

    @SubscribeEvent
    public static void disconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        alloys = List.of();
        melting = List.of();
        drying = List.of();
        tableCasting = List.of();
        TableCastingRecipe.setClientRecipes(tableCasting);
    }
}
