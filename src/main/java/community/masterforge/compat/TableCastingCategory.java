package community.masterforge.compat;

import community.masterforge.MasterForge;
import community.masterforge.smeltery.TableCastingRecipe;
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

final class TableCastingCategory implements IRecipeCategory<TableCastingRecipe> {
    static final IRecipeType<TableCastingRecipe> TYPE = IRecipeType.create(MasterForge.MOD_ID, "fluid_table_casting", TableCastingRecipe.class);
    static final IRecipeType<TableCastingRecipe> BASIN_TYPE = IRecipeType.create(MasterForge.MOD_ID, "fluid_basin_casting", TableCastingRecipe.class);
    private final boolean basin;
    private final IDrawable icon;
    private final IDrawable arrow;

    TableCastingCategory(IGuiHelper gui, boolean basin) {
        this.basin = basin;
        icon = gui.createDrawableItemLike(basin ? MasterForge.CASTING_BASIN_ITEM.get() : MasterForge.CASTING_TABLE_ITEM.get());
        arrow = gui.getRecipeArrow();
    }

    @Override public IRecipeType<TableCastingRecipe> getRecipeType() { return basin ? BASIN_TYPE : TYPE; }
    @Override public Component getTitle() { return Component.translatable(basin ? "block.masterforge.casting_basin" : "block.masterforge.casting_table"); }
    @Override public int getWidth() { return 120; }
    @Override public int getHeight() { return 39; }
    @Override public IDrawable getIcon() { return icon; }

    @Override public void setRecipe(IRecipeLayoutBuilder builder, TableCastingRecipe recipe, IFocusGroup focuses) {
        recipe.mold().ifPresent(mold -> builder.addInputSlot(8, 5).setStandardSlotBackground()
            .addItemStacks(mold.items().map(ItemStack::new).toList()));
        int amount = recipe.fluid().amount();
        var fluid = builder.addInputSlot(32, 5).setStandardSlotBackground().setFluidRenderer(amount, true, 16, 16);
        recipe.fluid().ingredient().fluids().forEach(holder -> fluid.add(holder.value(), amount));
        builder.addOutputSlot(91, 5).setOutputSlotBackground().add(recipe.output().create());
    }

    @Override public void draw(TableCastingRecipe recipe, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double x, double y) {
        arrow.draw(graphics, 59, 5);
        graphics.text(Minecraft.getInstance().font, Component.translatable("jei.masterforge.casting_time", (recipe.ticks() + 19L) / 20L),
            8, 27, 0xFF404040, false);
    }
}
