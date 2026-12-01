package community.masterforge.compat;

import community.masterforge.MasterForge;
import community.masterforge.smeltery.Metal;
import community.masterforge.smeltery.MoltenFluids;
import mezz.jei.api.recipe.RecipeIngredientRole;
import java.util.List;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

final class ProductionCategory implements IRecipeCategory<ProductionCategory.Entry> {
    record Liquid(List<Metal> materials, int amount) {
        Liquid(Metal metal, int amount) { this(List.of(metal), amount); }
        Liquid { materials = List.copyOf(materials); }
        Metal metal() { return materials.getFirst(); }
    }

    record Entry(Identifier id, ItemStack template, List<ItemStack> materials, ItemStack result, ItemStack offcut,
                 ItemStack catalyst, List<Liquid> liquids, Liquid liquidResult, List<ItemStack> required, int heatingTicks) {
        Entry(Identifier id, ItemStack template, List<ItemStack> materials, ItemStack result, ItemStack offcut) {
            this(id, template, materials, result, offcut, ItemStack.EMPTY);
        }

        Entry(Identifier id, ItemStack template, List<ItemStack> materials, ItemStack result, ItemStack offcut, ItemStack catalyst) {
            this(id, template, materials, result, offcut, catalyst, List.of(), null, List.of(), 0);
        }

        Entry pouring(Metal metal, int volume) {
            return new Entry(id, template, materials, result, offcut, catalyst, List.of(new Liquid(metal, volume)), null, List.of(), 0);
        }

        Entry melting(Metal metal, int volume, int ticks) {
            return new Entry(id, template, materials, result, offcut, catalyst, List.of(), new Liquid(metal, volume), List.of(), ticks);
        }

        Entry requiring(List<ItemStack> items) {
            return new Entry(id, template, materials, result, offcut, catalyst, liquids, liquidResult, List.copyOf(items), heatingTicks);
        }

        Entry alloy(List<Liquid> inputs, Liquid output) {
            return new Entry(id, template, materials, result, offcut, catalyst, List.copyOf(inputs), output, List.of(), 0);
        }
    }

    static final IRecipeType<Entry> ARMOR = IRecipeType.create(MasterForge.MOD_ID, "armor_forge", Entry.class);
    static final IRecipeType<Entry> UPGRADE = IRecipeType.create(MasterForge.MOD_ID, "tool_upgrade", Entry.class);
    static final IRecipeType<Entry> MELTING = IRecipeType.create(MasterForge.MOD_ID, "melting", Entry.class);
    static final IRecipeType<Entry> ALLOY = IRecipeType.create(MasterForge.MOD_ID, "alloying", Entry.class);
    static final IRecipeType<Entry> BASIN = IRecipeType.create(MasterForge.MOD_ID, "basin_casting", Entry.class);
    static final IRecipeType<Entry> CAST_MAKE = IRecipeType.create(MasterForge.MOD_ID, "cast_making", Entry.class);
    static final IRecipeType<Entry> CAST_USE = IRecipeType.create(MasterForge.MOD_ID, "iron_casting", Entry.class);
    static final IRecipeType<Entry> STENCIL = IRecipeType.create(MasterForge.MOD_ID, "stencil_table", Entry.class);
    static final IRecipeType<Entry> BUILDER = IRecipeType.create(MasterForge.MOD_ID, "part_builder", Entry.class);

    private final boolean stencil;
    private final IRecipeType<Entry> type;
    private final String title;
    private final String note;
    private final IDrawable icon;
    private final IDrawable arrow;

    ProductionCategory(IGuiHelper gui, boolean stencil) {
        this(gui, stencil ? STENCIL : BUILDER,
            stencil ? MasterForge.STENCIL_TABLE_ITEM.get() : MasterForge.PART_BUILDER_ITEM.get(),
            stencil ? "block.masterforge.stencil_table" : "block.masterforge.part_builder",
            stencil ? null : "jei.masterforge.builder.reusable");
    }

    ProductionCategory(IGuiHelper gui, IRecipeType<Entry> type, net.minecraft.world.level.ItemLike block,
            String title, String note) {
        this.type = type;
        this.stencil = type == STENCIL;
        this.title = title;
        this.note = note;
        this.icon = gui.createDrawableItemLike(block);
        this.arrow = gui.getRecipeArrow();
    }

    @Override public IRecipeType<Entry> getRecipeType() { return type; }
    @Override public Component getTitle() { return Component.translatable(title); }
    @Override public int getWidth() { return 146; }
    @Override public int getHeight() { return stencil ? 28 : type == ALLOY ? 68 : 51; }
    @Override public IDrawable getIcon() { return icon; }
    @Override public Identifier getIdentifier(Entry entry) { return entry.id(); }

    @Override public void setRecipe(IRecipeLayoutBuilder builder, Entry entry, IFocusGroup focuses) {
        if(!entry.required().isEmpty()) {
            builder.addInputSlot(12, 5).setStandardSlotBackground().add(entry.template());
            builder.addInputSlot(32, 5).setStandardSlotBackground().addItemStacks(entry.materials());
            for(int i = 0; i < entry.required().size(); i++) {
                builder.addInputSlot(12 + i * 20, 26).setStandardSlotBackground().add(entry.required().get(i));
            }
            builder.addOutputSlot(112, 15).setOutputSlotBackground().add(entry.result());
            return;
        }
        if(entry.liquids().size() > 1) {
            for(int i = 0; i < entry.liquids().size(); i++) {
                fluidSlot(builder.addInputSlot(9 + (i % 4) * 20, 5 + (i / 4) * 20).setStandardSlotBackground(), entry.liquids().get(i));
            }
            fluidSlot(builder.addOutputSlot(116, 5).setOutputSlotBackground(), entry.liquidResult());
            builder.addInvisibleIngredients(RecipeIngredientRole.INPUT).add(entry.template()).addItemStacks(entry.materials());
            builder.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).add(entry.result());
            return;
        }
        if(!entry.template().isEmpty()) builder.addInputSlot(13, 5).setStandardSlotBackground().add(entry.template());
        var materialSlot = builder.addInputSlot(entry.template().isEmpty() ? 27 : 41, 5).setStandardSlotBackground();
        if(entry.liquids().isEmpty()) {
            materialSlot.addItemStacks(entry.materials());
        } else {
            fluidSlot(materialSlot, entry.liquids().getFirst());
            builder.addInvisibleIngredients(RecipeIngredientRole.INPUT).addItemStacks(entry.materials());
        }
        if(!entry.catalyst().isEmpty()) builder.addInputSlot(61, 5).setStandardSlotBackground().add(entry.catalyst());
        var output = builder.addOutputSlot(102, 5).setOutputSlotBackground();
        if(entry.liquidResult() == null) output.add(entry.result());
        else fluidSlot(output, entry.liquidResult());
        if(!entry.offcut().isEmpty()) {
            builder.addOutputSlot(123, 5).setStandardSlotBackground().add(entry.offcut());
        }
    }

    private static void fluidSlot(mezz.jei.api.gui.builder.IRecipeSlotBuilder slot, Liquid liquid) {
        slot.setFluidRenderer(liquid.amount(), true, 16, 16);
        for(var material : liquid.materials()) slot.add(MoltenFluids.source(material), liquid.amount());
    }

    @Override public void draw(Entry entry, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double mx, double my) {
        if(!entry.required().isEmpty()) {
            arrow.draw(graphics, 85, 14);
            return;
        }
        if (entry.liquids().size() > 1) {
            arrow.draw(graphics, 88, 4);
            if (note != null) graphics.textWithWordWrap(Minecraft.getInstance().font, Component.translatable(note),
                5, entry.liquids().size() > 4 ? 45 : 29, 136, 0xFF404040, false);
            return;
        }
        arrow.draw(graphics, entry.catalyst().isEmpty() ? 67 : 78, 4);
        if(entry.heatingTicks() > 0) {
            var duration = Component.translatable("jei.masterforge.melting_time", (entry.heatingTicks() + 19) / 20);
            graphics.text(Minecraft.getInstance().font, duration, 5, 29, 0xFF404040, false);
        } else if(entry.template().getItem() instanceof community.masterforge.smeltery.CastItem cast && cast.disposable) {
            graphics.textWithWordWrap(Minecraft.getInstance().font, Component.translatable("jei.masterforge.clay_cast_consumed"),
                5, 29, 136, 0xFF404040, false);
        } else if(note != null) graphics.textWithWordWrap(Minecraft.getInstance().font, Component.translatable(note),
            5, 29, 136, 0xFF404040, false);
    }
}
