package community.tinkers2.compat;

import community.tinkers2.Tinkers2;
import community.tinkers2.smeltery.Metal;
import community.tinkers2.smeltery.MoltenFluids;
import community.tinkers2.tool.Material;
import community.tinkers2.parts.PartProduction;
import community.tinkers2.tool.ToolPartItem.Kind;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import community.tinkers2.tool.ToolModifiers;
import community.tinkers2.tool.ToolType;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.CraftingInput;
import java.util.ArrayList;
import java.util.List;

@JeiPlugin
public final class CommunityJeiPlugin implements IModPlugin {
    @Override public Identifier getPluginUid() { return Identifier.fromNamespaceAndPath(Tinkers2.MOD_ID, "recipes"); }

    @Override public void registerGuiHandlers(mezz.jei.api.registration.IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(community.tinkers2.client.ToolStationScreen.class,
            new mezz.jei.api.gui.handlers.IGuiContainerHandler<community.tinkers2.client.ToolStationScreen>() {
                @Override public List<net.minecraft.client.renderer.Rect2i> getGuiExtraAreas(
                        community.tinkers2.client.ToolStationScreen screen) {
                    return screen.jeiExtraAreas();
                }
            });
    }

    @Override public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerFromDataComponentTypes(Tinkers2.TOOL_FORGE_ITEM.get(), net.minecraft.core.component.DataComponents.BLOCK_STATE);
        for(Material tip : Kind.BOLT_CORE.materials()) {
            registration.registerSubtypeInterpreter(Tinkers2.part(tip, Kind.BOLT_CORE).getItem(),
                (stack, context) -> stack.getOrDefault(Tinkers2.BOLT_SHAFT.get(), Material.WOOD));
        }
        for(ToolType type : ToolType.values()) {
            registration.registerSubtypeInterpreter(Tinkers2.toolItem(type), (stack, context) -> {
                var composition = stack.get(Tinkers2.COMPOSITION.get());
                return composition == null ? type.head.defaultMaterial(Material.WOOD) : composition.head();
            });
        }
    }

    @Override public void registerCategories(IRecipeCategoryRegistration registration) {
        var gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new ProductionCategory(gui, true), new ProductionCategory(gui, false),
            new ProductionCategory(gui, ProductionCategory.CAST_MAKE, Tinkers2.CASTING_TABLE_ITEM.get(),
                "jei.tinkers2.cast_make_title", "jei.tinkers2.cast_make"),
            new ProductionCategory(gui, ProductionCategory.CAST_USE, Tinkers2.CASTING_TABLE_ITEM.get(),
                "jei.tinkers2.cast_use_title", "jei.tinkers2.cast_use"),
            new ProductionCategory(gui, ProductionCategory.BASIN, Tinkers2.CASTING_BASIN_ITEM.get(),
                "jei.tinkers2.basin_title", "jei.tinkers2.basin_note"),
            new ProductionCategory(gui, ProductionCategory.UPGRADE, Tinkers2.TOOL_STATION_ITEM.get(),
                "jei.tinkers2.upgrades", "jei.tinkers2.upgrades_note"),
            new ProductionCategory(gui, ProductionCategory.ARMOR, Tinkers2.ARMOR_FORGE_ITEM.get(),
                "block.tinkers2.armor_forge", null),
            new ToolAssemblyCategory(gui, false), new ToolAssemblyCategory(gui, true), new DryingCategory(gui), new TableCastingCategory(gui, false), new TableCastingCategory(gui, true),
            new ProductionCategory(gui, ProductionCategory.MELTING, Tinkers2.SMELTERY_CONTROLLER_ITEM.get(),
                "jei.tinkers2.melting_title", "jei.tinkers2.melting_note"),
            new ProductionCategory(gui, ProductionCategory.ALLOY, Tinkers2.SMELTERY_CONTROLLER_ITEM.get(),
                "jei.tinkers2.alloy_title", "jei.tinkers2.alloy_note"));
    }

    @Override public void registerRecipeTransferHandlers(mezz.jei.api.registration.IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(community.tinkers2.station.CraftingStationMenu.class,
            Tinkers2.CRAFTING_STATION_MENU.get(), mezz.jei.api.constants.RecipeTypes.CRAFTING, 1, 9, 10, 36);
    }

    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(mezz.jei.api.constants.RecipeTypes.CRAFTING, Tinkers2.CRAFTING_STATION_ITEM.get());
        registration.addCraftingStation(mezz.jei.api.constants.RecipeTypes.SMELTING, Tinkers2.SEARED_FURNACE_ITEM.get());
        registration.addCraftingStation(ProductionCategory.UPGRADE, Tinkers2.TOOL_STATION_ITEM.get());
        registration.addCraftingStation(DryingCategory.TYPE, Tinkers2.DRYING_RACK_ITEM.get());
        registration.addCraftingStation(TableCastingCategory.TYPE, Tinkers2.CASTING_TABLE_ITEM.get());
        registration.addCraftingStation(TableCastingCategory.BASIN_TYPE, Tinkers2.CASTING_BASIN_ITEM.get());
        var forges = java.util.Arrays.stream(Metal.values())
            .filter(Metal::canForge).map(community.tinkers2.station.ToolForgeBlock::stack).toArray(ItemStack[]::new);
        registration.addCraftingStation(ProductionCategory.UPGRADE, forges);
        registration.addCraftingStation(ToolAssemblyCategory.STATION, Tinkers2.TOOL_STATION_ITEM.get());
        registration.addCraftingStation(ToolAssemblyCategory.FORGE, forges);
        registration.addCraftingStation(ProductionCategory.MELTING, Tinkers2.SMELTERY_CONTROLLER_ITEM.get());
        registration.addCraftingStation(ProductionCategory.ALLOY, Tinkers2.SMELTERY_CONTROLLER_ITEM.get());
        registration.addCraftingStation(ProductionCategory.BASIN, Tinkers2.CASTING_BASIN_ITEM.get(), Tinkers2.FAUCET_ITEM.get());
        registration.addCraftingStation(ProductionCategory.CAST_MAKE, Tinkers2.CASTING_TABLE_ITEM.get(), Tinkers2.SMELTERY_CONTROLLER_ITEM.get());
        registration.addCraftingStation(ProductionCategory.CAST_USE, Tinkers2.CASTING_TABLE_ITEM.get(), Tinkers2.SMELTERY_CONTROLLER_ITEM.get());
        registration.addCraftingStation(ProductionCategory.ARMOR, Tinkers2.ARMOR_FORGE_ITEM.get());
        registration.addCraftingStation(ProductionCategory.UPGRADE, Tinkers2.ARMOR_FORGE_ITEM.get());
        registration.addCraftingStation(ProductionCategory.STENCIL, Tinkers2.STENCIL_TABLE_ITEM.get());
        registration.addCraftingStation(ProductionCategory.BUILDER, Tinkers2.PART_BUILDER_ITEM.get());
    }

    private void registerCasting(IRecipeRegistration registration) {
        List<ProductionCategory.Entry> casts = new ArrayList<>();
        List<ProductionCategory.Entry> products = new ArrayList<>();
        for(Kind kind : Kind.values()) {
            if(!kind.castable()) continue;
            for(Material material : Material.values()) {
                if(!kind.supports(material)) continue;
                var sample = Tinkers2.part(material, kind);
                String path = "cast/" + material.id + "_" + kind.id();
                addCastRecipes(casts, path, sample, Tinkers2.cast(kind));
                if(community.tinkers2.CommunityConfig.CLAY_CASTS.get()) {
                    casts.add(new ProductionCategory.Entry(id(path + "/clay"), sample, metalInputs(Metal.CLAY, 2),
                        Tinkers2.clayCast(kind), ItemStack.EMPTY)
                        .pouring(Metal.CLAY, community.tinkers2.smeltery.CastItem.CLAY_VOLUME));
                }
            }
            int volume = PartProduction.castingVolume(kind);
            int cost = Math.ceilDiv(volume, MoltenFluids.INGOT);
            for(Metal metal : Metal.values()) {
                var material = metal == Metal.OBSIDIAN ? Material.OBSIDIAN : metal.toolMaterial();
                if(material == null) continue;
                var result = Tinkers2.part(material, kind);
                if(metal != Metal.OBSIDIAN || kind == Kind.SHARD) {
                    products.add(new ProductionCategory.Entry(id(metal.id() + "_cast/" + kind.id()), Tinkers2.cast(kind),
                        metalInputs(metal, cost), result, ItemStack.EMPTY).pouring(metal, volume));
                }
                products.add(new ProductionCategory.Entry(id(metal.id() + "_clay_cast/" + kind.id()), Tinkers2.clayCast(kind),
                    metalInputs(metal, cost), result, ItemStack.EMPTY).pouring(metal, volume));
            }
        }
        int boltVolume = PartProduction.castingVolume(Kind.BOLT_CORE);
        for(Metal metal : Metal.values()) {
            if(metal.toolMaterial() == null) continue;
            for(Material shaft : Kind.ARROW_SHAFT.materials()) {
                products.add(new ProductionCategory.Entry(id("bolt_core/" + metal.id() + "_" + shaft.id),
                    Tinkers2.part(shaft, Kind.ARROW_SHAFT), metalInputs(metal, Math.ceilDiv(boltVolume, MoltenFluids.INGOT)),
                    Tinkers2.boltCore(metal.toolMaterial(), shaft), ItemStack.EMPTY).pouring(metal, boltVolume));
            }
        }
        var basins = new ArrayList<ProductionCategory.Entry>();
        var melting = new ArrayList<ProductionCategory.Entry>();
        for(Metal metal : Metal.values()) {
            var ingotCast = Tinkers2.INGOT_CAST.get().getDefaultInstance();
            if(metal.hasIngotCast()) {
                addCastRecipes(casts, "ingot_cast/" + metal.id(), new ItemStack(metal.ingot()), ingotCast);
                products.add(new ProductionCategory.Entry(id("ingot/" + metal.id()), ingotCast,
                    metalInputs(metal, 1), new ItemStack(metal.ingot()), ItemStack.EMPTY).pouring(metal, metal.ingotCastVolume()));
            }
            if(metal.basinVolume() > 0) {
                basins.add(new ProductionCategory.Entry(id("basin/" + metal.id()), ItemStack.EMPTY,
                    metalInputs(metal, 9), new ItemStack(metal.block()), ItemStack.EMPTY).pouring(metal, metal.basinVolume()));
            }
        }
        products.add(new ProductionCategory.Entry(id("blood_slimeball"), ItemStack.EMPTY,
            List.of(new ItemStack(Items.ROTTEN_FLESH, 4)), Tinkers2.BLOOD_SLIMEBALL.get().getDefaultInstance(), ItemStack.EMPTY)
            .pouring(Metal.BLOOD, 160));
        for(var holder : community.tinkers2.client.FoundryRecipeView.melting()) {
            var recipe = holder.value();
            var output = recipe.result();
            var metal = MoltenFluids.metal(output.fluid().value());
            if(metal == null) continue;
            var inputs = recipe.ingredient().items().map(ItemStack::new).toList();
            melting.add(new ProductionCategory.Entry(holder.id().identifier(), ItemStack.EMPTY,
                inputs, ItemStack.EMPTY, ItemStack.EMPTY).melting(metal, output.amount(), holder.value().heatingTicks()));
        }
        registration.addRecipes(ProductionCategory.MELTING, melting);
        registration.addRecipes(ProductionCategory.BASIN, basins);
        registerAlloys(registration);
        registration.addRecipes(ProductionCategory.CAST_MAKE, casts);
        registration.addRecipes(ProductionCategory.CAST_USE, products);
        registration.addItemStackInfo(Tinkers2.SMELTERY_CONTROLLER_ITEM.get().getDefaultInstance(), Component.translatable("jei.tinkers2.foundry"));
        registration.addItemStackInfo(Tinkers2.CASTING_TABLE_ITEM.get().getDefaultInstance(), Component.translatable("jei.tinkers2.foundry"));
        registration.addItemStackInfo(Tinkers2.CASTING_BASIN_ITEM.get().getDefaultInstance(), Component.translatable("jei.tinkers2.foundry"));
        registration.addItemStackInfo(Tinkers2.FAUCET_ITEM.get().getDefaultInstance(), Component.translatable("jei.tinkers2.foundry"));
        for(var tank : List.of(Tinkers2.SEARED_TANK_ITEM, Tinkers2.SEARED_GAUGE_ITEM, Tinkers2.SEARED_WINDOW_ITEM)) {
            registration.addItemStackInfo(tank.get().getDefaultInstance(), Component.translatable("jei.tinkers2.tank"));
        }
        for(var block : List.of(Tinkers2.FAUCET_ITEM, Tinkers2.CASTING_TABLE_ITEM, Tinkers2.CASTING_BASIN_ITEM)) {
            registration.addItemStackInfo(block.get().getDefaultInstance(), Component.translatable("jei.tinkers2.automation"));
        }
    }

    private static void addCastRecipes(List<ProductionCategory.Entry> casts, String path, ItemStack sample, ItemStack cast) {
        for(var metal : List.of(Metal.GOLD, Metal.ALUBRASS)) {
            int volume = metal.castMetalVolume();
            casts.add(new ProductionCategory.Entry(id(path + "/" + metal.id()), sample,
                metalInputs(metal, volume / MoltenFluids.INGOT), cast, ItemStack.EMPTY).pouring(metal, volume));
        }
    }

    private static void registerAlloys(IRecipeRegistration registration) {
        var recipes = community.tinkers2.client.FoundryRecipeView.alloys();
        var examples = new ArrayList<ProductionCategory.Entry>();
        for(var holder : recipes) {
            var recipe = holder.value();
            var output = recipe.result();
            var result = MoltenFluids.metal(output.fluid().value());
            if(result == null) continue;
            List<ProductionCategory.Liquid> inputs = new ArrayList<>();
            for(var ingredient : recipe.ingredients()) {
                var options = ingredient.ingredient().fluids().stream().map(fluid -> MoltenFluids.metal(fluid.value()))
                    .filter(java.util.Objects::nonNull).distinct().toList();
                if(!options.isEmpty()) inputs.add(new ProductionCategory.Liquid(options, ingredient.amount()));
            }
            if(inputs.size() != recipe.ingredients().size()) continue;
            var first = inputs.getFirst();
            var alternatives = inputs.stream().skip(1).map(liquid -> new ItemStack(
                liquid.metal().canForge() ? liquid.metal().ingot() : liquid.metal().raw(),
                Math.ceilDiv(liquid.amount(), MoltenFluids.INGOT))).toList();
            examples.add(new ProductionCategory.Entry(holder.id().identifier(),
                new ItemStack(first.metal().ingot(), Math.ceilDiv(first.amount(), MoltenFluids.INGOT)), alternatives,
                new ItemStack(result.ingot(), Math.ceilDiv(output.amount(), MoltenFluids.INGOT)), ItemStack.EMPTY)
                .alloy(inputs, new ProductionCategory.Liquid(result, output.amount())));
        }
        registration.addRecipes(ProductionCategory.ALLOY, examples);
    }

    private static List<ItemStack> metalInputs(Metal metal, int cost) {
        if(!metal.canForge()) return List.of();
        var alternatives = new ArrayList<ItemStack>();
        alternatives.add(new ItemStack(metal.ingot(), cost));
        for(var holder : community.tinkers2.client.FoundryRecipeView.melting()) {
            var recipe = holder.value();
            if(recipe.result().fluid().value() != MoltenFluids.source(metal)) continue;
            int count = Math.ceilDiv(cost * MoltenFluids.INGOT, recipe.result().amount());
            recipe.ingredient().items().filter(item -> item.value() != metal.ingot())
                .map(item -> new ItemStack(item, count)).forEach(alternatives::add);
        }
        return alternatives;
    }

    private void registerPartProduction(IRecipeRegistration registration) {
        var stencils = new ArrayList<ProductionCategory.Entry>();
        var parts = new ArrayList<ProductionCategory.Entry>();
        var candidates = new ArrayList<ItemStack>();
        for(var material : Material.values()) {
            if(PartProduction.availableForBuilder(material)) {
                material.ingredients().forEach(candidates::add);
                if(material.structural()) candidates.add(Tinkers2.part(material, Kind.SHARD));
            }
        }
        BuiltInRegistries.ITEM.getTagOrEmpty(ItemTags.LOGS).forEach(item -> candidates.add(new ItemStack(item)));
        candidates.add(new ItemStack(Items.STICK));
        var level = net.minecraft.client.Minecraft.getInstance().level;
        var registries = level == null ? null : level.registryAccess();
        if (registries != null) {
            registries.lookupOrThrow(community.tinkers2.tool.PackMaterial.KEY).listElements().forEach(entry -> {
                var material = Material.fromPack(entry.key().identifier(), entry.value());
                if (PartProduction.availableForBuilder(material)) {
                    entry.value().ingredient().items().map(ItemStack::new).forEach(candidates::add);
                    if (material.structural()) candidates.add(Tinkers2.part(material, Kind.SHARD));
                }
            });
        }
        for(Kind kind : Kind.values()) {
            if(!kind.patternable()) continue;
            var pattern = Tinkers2.pattern(kind);
            var blank = Tinkers2.BLANK_PATTERN.get().getDefaultInstance();
            stencils.add(new ProductionCategory.Entry(id("stencil/" + kind.id()), ItemStack.EMPTY, List.of(blank), pattern, ItemStack.EMPTY));
            // Group ingredients only when they yield the same part and the same offcut.
            var options = new java.util.LinkedHashMap<ProductionKey, List<ItemStack>>();
            for(ItemStack candidate : candidates) {
                PartProduction.Stock stock = registries == null ? PartProduction.stock(kind, candidate)
                    : PartProduction.stock(registries, kind, candidate);
                if(stock == null) continue;
                ItemStack ingredient = candidate.copyWithCount(PartProduction.count(kind, stock));
                PartProduction.Cut cut = registries == null ? PartProduction.cut(kind, ingredient)
                    : PartProduction.cut(registries, kind, ingredient);
                if (cut == null || ingredient.getCount() > ingredient.getMaxStackSize()) continue;
                var key = new ProductionKey(stock.material(), cut.offcuts());
                options.computeIfAbsent(key, unused -> new ArrayList<>()).add(ingredient);
            }
            options.forEach((key, inputs) -> {
                var offcut = key.offcuts() == 0 ? ItemStack.EMPTY : Tinkers2.part(key.material(), Kind.SHARD).copyWithCount(key.offcuts());
                parts.add(new ProductionCategory.Entry(id("part_builder/" + key.material().id.replace(':', '/') + "_" + kind.id() + "_" + key.offcuts()),
                    pattern, inputs, Tinkers2.part(key.material(), kind), offcut));
                parts.add(new ProductionCategory.Entry(id("direct_part/" + key.material().id.replace(':', '/') + "_" + kind.id() + "_" + key.offcuts()),
                    blank, inputs, Tinkers2.part(key.material(), kind), offcut));
            });
        }
        registration.addRecipes(ProductionCategory.STENCIL, stencils);
        registration.addRecipes(ProductionCategory.BUILDER, parts);
    }

    private record ProductionKey(Material material, int offcuts) {}

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Tinkers2.MOD_ID, path);
    }

    private void registerUpgrades(IRecipeRegistration registration) {
        var examples = new ArrayList<ProductionCategory.Entry>();
        var reagents = community.tinkers2.tool.Embossment.ingredients().stream().map(ItemStack::new).toList();
        for(ToolType type : ToolType.values()) {
            var tool = Tinkers2.createTool(type.composition(Material.IRON, Material.WOOD, Material.WOOD), type);
            for(var upgrade : ToolModifiers.Upgrade.values()) {
                var ingredient = new ItemStack(upgrade.ingredient.get());
                var catalyst = upgrade == ToolModifiers.Upgrade.FINS ? ingredient.copy()
                    : upgrade.catalyst == null ? ItemStack.EMPTY : new ItemStack(upgrade.catalyst.get());
                addUpgradeExample(examples, type, upgrade.id, tool, ingredient, catalyst);
                if(upgrade.block != null) {
                    addUpgradeExample(examples, type, upgrade.id + "_block", tool, new ItemStack(upgrade.block.get()), catalyst);
                }
            }
            addRawUpgradeExample(examples, type, "glowing_direct", tool,
                Items.ENDER_EYE.getDefaultInstance(), Items.GLOWSTONE_DUST.getDefaultInstance());
            addRawUpgradeExample(examples, type, "blasting_direct", tool,
                Items.TNT.getDefaultInstance(), Items.TNT.getDefaultInstance());
            for(var kind : new java.util.LinkedHashSet<>(type.parts)) {
                for(var material : kind.materials()) {
                    var donor = Tinkers2.part(material, kind);
                    var inputs = new ArrayList<>(List.of(tool, donor));
                    inputs.addAll(reagents);
                    var result = community.tinkers2.tool.Embossment.assemble(CraftingInput.of(inputs.size(), 1, inputs));
                    if(!result.isEmpty()) examples.add(new ProductionCategory.Entry(
                        id("embossment/" + type.id + "/" + material.id + "_" + kind.id()), tool, List.of(donor), result, ItemStack.EMPTY)
                        .requiring(reagents));
                }
            }
            if(type.mineable != null) {
                var stoneTool = Tinkers2.createTool(type.composition(Material.STONE, Material.WOOD, Material.WOOD), type);
                for(var material : List.of(Material.IRON, Material.COPPER, Material.BRONZE, Material.OBSIDIAN)) {
                    addUpgradeExample(examples, type, "fortify_" + material.id, stoneTool,
                        Tinkers2.part(material, Kind.SHARPENING_KIT), new ItemStack(Items.FLINT));
                }
            }
        }
        var armorRecipes = new ArrayList<ProductionCategory.Entry>();
        for (int slot = 0; slot < 4; slot++) {
            var pattern = Tinkers2.armorPattern(slot);
            var components = List.of(Tinkers2.part(Material.IRON, Kind.ARMOR_CORE),
                Tinkers2.part(Material.IRON, Kind.ARMOR_PLATE), Tinkers2.part(Material.WOOD, Kind.ARMOR_LINING));
            var armor = community.tinkers2.tool.ModularArmor.assembleAtStation(CraftingInput.of(3, 1, components), slot);
            if (armor.isEmpty()) continue;
            armorRecipes.add(new ProductionCategory.Entry(id("armor/assembly/" + slot), pattern,
                List.of(components.getFirst()), armor, ItemStack.EMPTY).requiring(components.subList(1, 3)));
            var star = Items.NETHER_STAR.getDefaultInstance();
            var soulbound = community.tinkers2.tool.ModularArmor.applySoulbound(CraftingInput.of(2, 1, List.of(armor, star)));
            if (!soulbound.isEmpty()) {
                examples.add(new ProductionCategory.Entry(id("armor/soulbound/" + slot), armor,
                    List.of(star), soulbound, ItemStack.EMPTY));
            }
        }
        registration.addRecipes(ProductionCategory.ARMOR, armorRecipes);
        registration.addRecipes(ProductionCategory.UPGRADE, examples);
        registration.addItemStackInfo(Tinkers2.MENDING_MOSS.get().getDefaultInstance(),
            Component.translatable("jei.tinkers2.mending_moss"));
    }

    private static void addRawUpgradeExample(List<ProductionCategory.Entry> examples, ToolType type,
            String name, ItemStack tool, ItemStack main, ItemStack repeated) {
        var extras = List.of(repeated, repeated.copy());
        var output = ToolModifiers.assemble(CraftingInput.of(4, 1, List.of(tool, main, repeated, extras.getLast())));
        if(!output.isEmpty()) examples.add(new ProductionCategory.Entry(id("upgrade/" + type.id + "/" + name),
            tool, List.of(main), output, ItemStack.EMPTY).requiring(extras));
    }

    private static void addUpgradeExample(List<ProductionCategory.Entry> examples, ToolType type, String name,
                                          ItemStack tool, ItemStack ingredient, ItemStack catalyst) {
        var result = ToolModifiers.assemble(CraftingInput.of(3, 1, List.of(tool, ingredient, catalyst)));
        if(!result.isEmpty()) examples.add(new ProductionCategory.Entry(id("upgrade/" + type.id + "/" + name), tool,
            List.of(ingredient), result, ItemStack.EMPTY, catalyst));
    }

    @Override public void registerRecipes(IRecipeRegistration registration) {
        registerPartProduction(registration);
        registerCasting(registration);
        registerUpgrades(registration);
        registration.addRecipes(ToolAssemblyCategory.STATION, ToolAssemblyCategory.builds(false));
        registration.addRecipes(ToolAssemblyCategory.FORGE, ToolAssemblyCategory.builds(true));
        var castingRecipes = community.tinkers2.client.FoundryRecipeView.tableCasting().stream()
            .map(net.minecraft.world.item.crafting.RecipeHolder::value).toList();
        registration.addRecipes(TableCastingCategory.TYPE, castingRecipes.stream().filter(recipe -> !recipe.basin()).toList());
        registration.addRecipes(TableCastingCategory.BASIN_TYPE, castingRecipes.stream().filter(recipe -> recipe.basin()).toList());
        registration.addRecipes(DryingCategory.TYPE, community.tinkers2.client.FoundryRecipeView.drying().stream()
            .map(net.minecraft.world.item.crafting.RecipeHolder::value).toList());
        registration.addItemStackInfo(Tinkers2.TOOL_STATION_ITEM.get().getDefaultInstance(), Component.translatable("jei.tinkers2.station"));
        registration.addItemStackInfo(Tinkers2.AXE.get().getDefaultInstance(), Component.translatable("jei.tinkers2.station"));
        registration.addItemStackInfo(Tinkers2.SHOVEL.get().getDefaultInstance(), Component.translatable("jei.tinkers2.station"));
        registration.addItemStackInfo(Tinkers2.BROADSWORD.get().getDefaultInstance(), Component.translatable("jei.tinkers2.station"));
        registration.addItemStackInfo(Tinkers2.PICKAXE.get().getDefaultInstance(), Component.translatable("jei.tinkers2.station"));
    }

}
