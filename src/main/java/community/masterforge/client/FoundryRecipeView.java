package community.masterforge.client;

import community.masterforge.MasterForge;
import community.masterforge.gadget.DryingRecipe;
import community.masterforge.smeltery.TableCastingRecipe;
import community.masterforge.smeltery.Alloy;
import community.masterforge.smeltery.Melting;
import net.minecraft.world.item.ItemStack;
import java.util.List;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;

@EventBusSubscriber(modid = MasterForge.MOD_ID, value = Dist.CLIENT)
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
        alloys = List.copyOf(event.getRecipeMap().byType(MasterForge.ALLOY_TYPE.get()));
        melting = List.copyOf(event.getRecipeMap().byType(MasterForge.MELTING_TYPE.get()));
        drying = List.copyOf(event.getRecipeMap().byType(MasterForge.DRYING_TYPE.get()));
        tableCasting = List.copyOf(event.getRecipeMap().byType(MasterForge.TABLE_CASTING_TYPE.get()));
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
