package community.masterforge.compat;

import community.masterforge.MasterForge;
import community.masterforge.gadget.DryingRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

final class DryingCategory implements IRecipeCategory<DryingRecipe> {
    static final IRecipeType<DryingRecipe> TYPE = IRecipeType.create(MasterForge.MOD_ID, "drying", DryingRecipe.class);

    private final IDrawable icon;
    private final IDrawable arrow;

    DryingCategory(IGuiHelper gui) {
        icon = gui.createDrawableItemLike(MasterForge.DRYING_RACK_ITEM.get());
        arrow = gui.getRecipeArrow();
    }

    @Override public IRecipeType<DryingRecipe> getRecipeType() { return TYPE; }
    @Override public Component getTitle() { return Component.translatable("block.masterforge.drying_rack"); }
    @Override public int getWidth() { return 112; }
    @Override public int getHeight() { return 37; }
    @Override public IDrawable getIcon() { return icon; }

    @Override public void setRecipe(IRecipeLayoutBuilder builder, DryingRecipe recipe, IFocusGroup focuses) {
        builder.addInputSlot(16, 5).setStandardSlotBackground().addItemStacks(recipe.ingredient().items().map(ItemStack::new).toList());
        builder.addOutputSlot(79, 5).setOutputSlotBackground().add(recipe.output().create());
    }

    @Override public void draw(DryingRecipe recipe, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double x, double y) {
        arrow.draw(graphics, 44, 5);
        var time = Component.translatable("jei.masterforge.drying_time", (recipe.ticks() + 19L) / 20L);
        graphics.text(Minecraft.getInstance().font, time, 8, 27, 0xFF404040, false);
    }
}
