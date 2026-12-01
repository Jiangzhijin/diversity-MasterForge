package community.tinkers2.compat;

import community.tinkers2.Tinkers2;
import community.tinkers2.tool.AssemblyRecipe;
import community.tinkers2.tool.Material;
import community.tinkers2.tool.ToolPartItem.Kind;
import community.tinkers2.tool.ToolType;
import java.util.ArrayList;
import java.util.List;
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
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;

final class ToolAssemblyCategory implements IRecipeCategory<ToolAssemblyCategory.Build> {
    static final IRecipeType<Build> STATION = IRecipeType.create(Tinkers2.MOD_ID, "tool_station", Build.class);
    static final IRecipeType<Build> FORGE = IRecipeType.create(Tinkers2.MOD_ID, "tool_forge", Build.class);

    record Build(Identifier id, List<List<ItemStack>> parts, ItemStack example) {}

    private final boolean forge;
    private final IDrawable icon;
    private final IDrawable arrow;

    ToolAssemblyCategory(IGuiHelper gui, boolean forge) {
        this.forge = forge;
        icon = gui.createDrawableItemLike(forge ? Tinkers2.TOOL_FORGE_ITEM.get() : Tinkers2.TOOL_STATION_ITEM.get());
        arrow = gui.getRecipeArrow();
    }

    static List<Build> builds(boolean forge) {
        var entries = new ArrayList<Build>();
        for(ToolType type : ToolType.values()) {
            if(type.requiresForge() != forge) continue;
            for(Material head : Material.values()) {
                if(!type.head.supports(head)) continue;
                var slots = new ArrayList<List<ItemStack>>();
                for(int i = 0; i < type.parts.size(); i++) {
                    var kind = type.parts.get(i);
                    if(i == 1) {
                        var tips = kind == Kind.BOLT_CORE
                            ? Kind.ARROW_SHAFT.materials().stream()
                                .map(shaft -> Tinkers2.boltCore(head, shaft)).toList()
                            : List.of(Tinkers2.part(head, kind));
                        slots.add(tips);
                        continue;
                    }
                    var choices = new ArrayList<ItemStack>();
                    Material example = kind.defaultMaterial(i == 0 ? Material.WOOD : Material.STONE);
                    choices.add(Tinkers2.part(example, kind));
                    for(Material material : Material.values()) {
                        if(material != example && kind.supports(material) && (head != Material.SPONGE || material != Material.FIREWOOD)
                            && (head != Material.FIREWOOD || material != Material.SPONGE)) {
                            choices.add(Tinkers2.part(material, kind));
                        }
                    }
                    slots.add(List.copyOf(choices));
                }
                var inputs = slots.stream().map(List::getFirst).toList();
                var result = AssemblyRecipe.assembleAtStation(CraftingInput.of(inputs.size(), 1, inputs), type);
                if(!result.isEmpty()) {
                    var id = Identifier.fromNamespaceAndPath(Tinkers2.MOD_ID, (forge ? "forge/" : "station/") + type.id + "/" + head.id);
                    entries.add(new Build(id, List.copyOf(slots), result));
                }
            }
        }
        return entries;
    }

    @Override public IRecipeType<Build> getRecipeType() { return forge ? FORGE : STATION; }
    @Override public Component getTitle() { return Component.translatable(forge ? "block.tinkers2.tool_forge" : "block.tinkers2.tool_station"); }
    @Override public int getWidth() { return 146; }
    @Override public int getHeight() { return 51; }
    @Override public IDrawable getIcon() { return icon; }
    @Override public Identifier getIdentifier(Build build) { return build.id(); }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Build build, IFocusGroup focuses) {
        for(int i = 0; i < build.parts().size(); i++) {
            builder.addInputSlot(5 + i * 18, 5).setStandardSlotBackground().addItemStacks(build.parts().get(i));
        }
        builder.addOutputSlot(109, 5).setOutputSlotBackground().add(build.example());
    }

    @Override
    public void draw(Build build, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
        arrow.draw(graphics, 79, 4);
        graphics.textWithWordWrap(Minecraft.getInstance().font, Component.translatable("jei.tinkers2.forge_note"),
            5, 29, 136, 0xFF404040, false);
    }
}
