package community.masterforge;

import community.masterforge.gadget.SlimeGadgets;
import community.masterforge.gadget.Glowball;
import community.masterforge.gadget.PunjiBlock;
import community.masterforge.gadget.DryingRecipe;
import community.masterforge.gadget.RackBlock;
import community.masterforge.gadget.RackEntity;
import community.masterforge.gadget.WoodenHopperBlock;
import community.masterforge.gadget.WoodenHopperEntity;
import community.masterforge.gadget.WoodenHopperMenu;
import community.masterforge.gadget.FancyFrame;
import community.masterforge.gadget.PiggybackCarrier;
import community.masterforge.gadget.MomsSpaghetti;
import community.masterforge.gadget.SlimeChannelBlock;
import community.masterforge.smeltery.TableCastingRecipe;
import community.masterforge.gadget.FancyFrameSurface;
import community.masterforge.building.BrownstoneMasonry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.crafting.RecipeSerializer;
import community.masterforge.tool.ToolType;
import community.masterforge.tool.ToolModifiers;
import community.masterforge.smeltery.TinkerTankMenu;
import community.masterforge.smeltery.CastItem;
import community.masterforge.smeltery.CastingEntity;
import community.masterforge.smeltery.FoundryBlock;
import community.masterforge.smeltery.FoundryPortBlock;
import community.masterforge.smeltery.MoltenFluids;
import community.masterforge.smeltery.SearedTankEntity;
import community.masterforge.smeltery.SearedTankItem;
import community.masterforge.smeltery.SmelteryEntity;
import community.masterforge.smeltery.SmelteryMenu;
import community.masterforge.parts.PartTableBlock;
import community.masterforge.parts.PartTableMenu;
import community.masterforge.parts.PatternItem;
import community.masterforge.parts.MaterialShardItem;
import community.masterforge.parts.PartStorageBlock;
import community.masterforge.parts.PartStorageEntity;
import community.masterforge.parts.PartStorageMenu;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import java.util.EnumMap;
import com.mojang.serialization.MapCodec;
import community.masterforge.tool.Material;
import community.masterforge.tool.MagneticEffect;
import community.masterforge.tool.ToolComposition;
import community.masterforge.tool.ToolPartItem;
import community.masterforge.tool.AssemblyRecipe;
import community.masterforge.tool.RepairRecipe;
import community.masterforge.tool.ModularTool;
import community.masterforge.tool.ModularArmor;
import community.masterforge.station.ToolStationBlock;
import community.masterforge.station.ToolStationForgeBlock;
import community.masterforge.station.ToolStationMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.resources.Identifier;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(MasterForge.MOD_ID)
public final class MasterForge {
    public static final String MOD_ID = "masterforge";
    public static final String LEGACY_MOD_ID = "tinkers2";

    public static void registerWithLegacyAliases(DeferredRegister<?> register, IEventBus bus) {
        for (var entry : register.getEntries()) {
            var id = entry.getId();
            register.addAlias(Identifier.fromNamespaceAndPath(LEGACY_MOD_ID, id.getPath()), id);
        }
        register.register(bus);
    }
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    private static final DeferredRegister<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.levelgen.feature.Feature>> FEATURES =
        DeferredRegister.create(Registries.FEATURE_TYPE, MOD_ID);
    static {
        FEATURES.register("slime_tree", () -> community.masterforge.world.SlimeTreeFeature.CODEC);
        FEATURES.register("slime_island", () -> community.masterforge.world.SlimeIslandFeature.CODEC);
    }
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, MOD_ID);
    public static final net.neoforged.neoforge.registries.DeferredHolder<MobEffect, MobEffect> SPLINTERED =
        EFFECTS.register("splintered", () -> new MobEffect(MobEffectCategory.HARMFUL, 0xEBE1C0) {});
    public static final net.neoforged.neoforge.registries.DeferredHolder<MobEffect, MobEffect> MAGNETIC =
        EFFECTS.register("magnetic", MagneticEffect::new);
    public static final net.neoforged.neoforge.registries.DeferredHolder<MobEffect, MobEffect> MOMENTUM =
        EFFECTS.register("momentum", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x2376DD) {});
    public static final net.neoforged.neoforge.registries.DeferredHolder<MobEffect, MobEffect> INSATIABLE =
        EFFECTS.register("insatiable", () -> new MobEffect(MobEffectCategory.NEUTRAL, 0xA76CD7) {});
    public static final net.neoforged.neoforge.registries.DeferredHolder<MobEffect, MobEffect> ENDERFERENCE =
        EFFECTS.register("enderference", () -> new MobEffect(MobEffectCategory.HARMFUL, 0x21985F) {});
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MOD_ID);
    public static final DeferredBlock<community.masterforge.station.CraftingStationBlock> CRAFTING_STATION =
        BLOCKS.registerBlock("crafting_station", community.masterforge.station.CraftingStationBlock::new,
            properties -> properties.strength(2.5F).sound(net.minecraft.world.level.block.SoundType.WOOD).noOcclusion());
    // TEXTURE_REWORK[masterforge:crafting_station]: review the grid and wooden table legs together.
    public static final DeferredItem<BlockItem> CRAFTING_STATION_ITEM = ITEMS.registerSimpleBlockItem("crafting_station", CRAFTING_STATION);
    public static final Supplier<MenuType<community.masterforge.station.CraftingStationMenu>> CRAFTING_STATION_MENU =
        MENUS.register("crafting_station", () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(
            community.masterforge.station.CraftingStationMenu::new));
    public static final Supplier<MenuType<ToolStationMenu>> TOOL_STATION_MENU = MENUS.register("tool_station",
        () -> new MenuType<>(ToolStationMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final Supplier<MenuType<ToolStationMenu>> TOOL_FORGE_MENU = MENUS.register("tool_forge",
        () -> new MenuType<>((id, inventory) -> new ToolStationMenu(id, inventory,
            net.minecraft.world.inventory.ContainerLevelAccess.NULL, true), FeatureFlags.DEFAULT_FLAGS));
    public static final Supplier<MenuType<ToolStationMenu>> ARMOR_FORGE_MENU = MENUS.register("armor_forge",
        () -> new MenuType<>((id, inventory) -> new ToolStationMenu(id, inventory,
            net.minecraft.world.inventory.ContainerLevelAccess.NULL, false, true), FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredBlock<ToolStationBlock> ARMOR_FORGE = BLOCKS.registerBlock("armor_forge",
        properties -> new ToolStationBlock(properties, false, true),
        properties -> properties.mapColor(MapColor.METAL).strength(5F).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredItem<BlockItem> ARMOR_FORGE_ITEM = ITEMS.registerSimpleBlockItem("armor_forge", ARMOR_FORGE);

    public static final DeferredBlock<ToolStationForgeBlock> TOOL_FORGE = BLOCKS.registerBlock("tool_forge",
        ToolStationForgeBlock::new,
        properties -> properties.mapColor(MapColor.METAL).strength(5F).requiresCorrectToolForDrops());
    // TEXTURE_REWORK[masterforge:tool_forge]: revise forge work surface and metal supports.
    public static final DeferredItem<BlockItem> TOOL_FORGE_ITEM = ITEMS.registerItem("tool_forge",
        properties -> new ToolStationForgeBlock.Item(TOOL_FORGE.get(), properties));
    public static final DeferredBlock<ToolStationBlock> TOOL_STATION = BLOCKS.registerBlock("tool_station", ToolStationBlock::new,
        properties -> properties.mapColor(MapColor.WOOD).strength(2.5F));
    // TEXTURE_REWORK[masterforge:tool_station]: replace provisional artwork; preserve registry ID.
    public static final DeferredItem<BlockItem> TOOL_STATION_ITEM = ITEMS.registerSimpleBlockItem("tool_station", TOOL_STATION);

    public static final DeferredBlock<PartTableBlock> STENCIL_TABLE = BLOCKS.registerBlock("stencil_table",
        properties -> new PartTableBlock(properties, true), properties -> properties.mapColor(MapColor.WOOD).strength(2.5F).noOcclusion());
    public static final DeferredBlock<PartTableBlock> PART_BUILDER = BLOCKS.registerBlock("part_builder",
        properties -> new PartTableBlock(properties, false), properties -> properties.mapColor(MapColor.WOOD).strength(2.5F).noOcclusion());
    // TEXTURE_REWORK[masterforge:stencil_table]: replace stencil work surface and table sides.
    public static final DeferredItem<BlockItem> STENCIL_TABLE_ITEM = ITEMS.registerSimpleBlockItem("stencil_table", STENCIL_TABLE);
    // TEXTURE_REWORK[masterforge:part_builder]: replace component work surface and table sides.
    public static final DeferredItem<BlockItem> PART_BUILDER_ITEM = ITEMS.registerSimpleBlockItem("part_builder", PART_BUILDER);
    // TEXTURE_REWORK[masterforge:wood_shard]: replace provisional wooden offcut icon.
    public static final DeferredItem<MaterialShardItem> WOOD_SHARD = ITEMS.registerItem("wood_shard",
        properties -> new MaterialShardItem(properties, Material.WOOD));
    // TEXTURE_REWORK[masterforge:blank_pattern]: replace blank stencil sprite.
    public static final DeferredItem<Item> BLANK_PATTERN = ITEMS.registerSimpleItem("blank_pattern");
    public static final Supplier<MenuType<PartTableMenu>> STENCIL_MENU = MENUS.register("stencil_table",
        () -> new MenuType<>((id, inv) -> new PartTableMenu(id, inv, ContainerLevelAccess.NULL, true), FeatureFlags.DEFAULT_FLAGS));
    public static final Supplier<MenuType<PartTableMenu>> PART_BUILDER_MENU = MENUS.register("part_builder",
        () -> new MenuType<>((id, inv) -> new PartTableMenu(id, inv, ContainerLevelAccess.NULL, false), FeatureFlags.DEFAULT_FLAGS));

    public static final DeferredBlock<PartStorageBlock> PATTERN_CHEST = BLOCKS.registerBlock("pattern_chest",
        PartStorageBlock::new, properties -> properties.mapColor(MapColor.WOOD).strength(2.5F));
    public static final DeferredBlock<PartStorageBlock> PART_CHEST = BLOCKS.registerBlock("part_chest",
        PartStorageBlock::new, properties -> properties.mapColor(MapColor.WOOD).strength(2.5F));
    // TEXTURE_REWORK[masterforge:pattern_chest]: replace template storage box artwork.
    public static final DeferredItem<BlockItem> PATTERN_CHEST_ITEM = ITEMS.registerSimpleBlockItem("pattern_chest", PATTERN_CHEST);
    // TEXTURE_REWORK[masterforge:part_chest]: replace part storage box artwork.
    public static final DeferredItem<BlockItem> PART_CHEST_ITEM = ITEMS.registerSimpleBlockItem("part_chest", PART_CHEST);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);
    public static final Supplier<BlockEntityType<community.masterforge.station.CraftingStationEntity>> CRAFTING_STATION_ENTITY =
        BLOCK_ENTITIES.register("crafting_station", () -> new BlockEntityType<>(
            community.masterforge.station.CraftingStationEntity::new, CRAFTING_STATION.get()));
    public static final Supplier<BlockEntityType<PartStorageEntity>> PART_STORAGE_ENTITY = BLOCK_ENTITIES.register("part_storage",
        () -> new BlockEntityType<>(PartStorageEntity::new, PATTERN_CHEST.get(), PART_CHEST.get()));
    public static final Supplier<MenuType<PartStorageMenu>> PATTERN_CHEST_MENU = MENUS.register("pattern_chest",
        () -> new MenuType<>((id, inv) -> new PartStorageMenu(id, inv, new SimpleContainer(27), true), FeatureFlags.DEFAULT_FLAGS));
    public static final Supplier<MenuType<PartStorageMenu>> PART_CHEST_MENU = MENUS.register("part_chest",
        () -> new MenuType<>((id, inv) -> new PartStorageMenu(id, inv, new SimpleContainer(27), false), FeatureFlags.DEFAULT_FLAGS));

    // TEXTURE_REWORK[masterforge:grout]: replace provisional artwork; preserve registry ID.
    public static final DeferredBlock<Block> GROUT_BLOCK = BLOCKS.registerSimpleBlock("grout",
        props -> props.mapColor(MapColor.TERRACOTTA_GRAY).strength(.6F).sound(net.minecraft.world.level.block.SoundType.GRAVEL));
    public static final DeferredItem<BlockItem> GROUT = ITEMS.registerSimpleBlockItem("grout", GROUT_BLOCK);
    // TEXTURE_REWORK[masterforge:seared_brick]: replace provisional artwork; preserve registry ID.
    public static final DeferredItem<Item> SEARED_BRICK = ITEMS.registerSimpleItem("seared_brick");
    public static final DeferredBlock<Block> SEARED_BRICKS = BLOCKS.registerSimpleBlock("seared_bricks",
        properties -> properties.mapColor(MapColor.COLOR_BLACK).strength(3.0F, 20.0F).requiresCorrectToolForDrops());
    // TEXTURE_REWORK[masterforge:seared_bricks]: replace provisional artwork; preserve registry ID.
    public static final DeferredItem<BlockItem> SEARED_BRICKS_ITEM = ITEMS.registerSimpleBlockItem("seared_bricks", SEARED_BRICKS);

    private static final community.masterforge.smeltery.SearedMasonry MASONRY =
        new community.masterforge.smeltery.SearedMasonry(BLOCKS, ITEMS, SEARED_BRICKS);

    public static final DeferredBlock<community.masterforge.smeltery.SearedGlassBlock> SEARED_GLASS =
        BLOCKS.registerBlock("seared_glass", community.masterforge.smeltery.SearedGlassBlock::new,
            properties -> properties.mapColor(MapColor.COLOR_BLACK).strength(3F, 20F).requiresCorrectToolForDrops()
                .sound(net.minecraft.world.level.block.SoundType.METAL).noOcclusion().randomTicks()
                .isRedstoneConductor((state, level, pos) -> false));
    // TEXTURE_REWORK[masterforge:seared_glass]: revise the frame and its connected faces.
    public static final DeferredItem<BlockItem> SEARED_GLASS_ITEM = ITEMS.registerSimpleBlockItem("seared_glass", SEARED_GLASS);

    public static final DeferredBlock<net.minecraft.world.level.block.TransparentBlock> CLEAR_GLASS =
        BLOCKS.registerBlock("clear_glass", net.minecraft.world.level.block.TransparentBlock::new,
            properties -> properties.strength(.3F).sound(net.minecraft.world.level.block.SoundType.GLASS)
                .noOcclusion().isRedstoneConductor((state, level, pos) -> false));
    // TEXTURE_REWORK[masterforge:clear_glass]: review the clear glass border in connected walls.
    public static final DeferredItem<BlockItem> CLEAR_GLASS_ITEM = ITEMS.registerSimpleBlockItem("clear_glass", CLEAR_GLASS);

    // TEXTURE_REWORK[masterforge:white_clear_stained_glass]: review the glass tint in builds.
    // TEXTURE_REWORK[masterforge:orange_clear_stained_glass]: review the glass tint in builds.
    // TEXTURE_REWORK[masterforge:magenta_clear_stained_glass]: review the glass tint in builds.
    // TEXTURE_REWORK[masterforge:light_blue_clear_stained_glass]: review the glass tint in builds.
    // TEXTURE_REWORK[masterforge:yellow_clear_stained_glass]: review the glass tint in builds.
    // TEXTURE_REWORK[masterforge:lime_clear_stained_glass]: review the glass tint in builds.
    // TEXTURE_REWORK[masterforge:pink_clear_stained_glass]: review the glass tint in builds.
    // TEXTURE_REWORK[masterforge:gray_clear_stained_glass]: review the glass tint in builds.
    // TEXTURE_REWORK[masterforge:light_gray_clear_stained_glass]: review the glass tint in builds.
    // TEXTURE_REWORK[masterforge:cyan_clear_stained_glass]: review the glass tint in builds.
    // TEXTURE_REWORK[masterforge:purple_clear_stained_glass]: review the glass tint in builds.
    // TEXTURE_REWORK[masterforge:blue_clear_stained_glass]: review the glass tint in builds.
    // TEXTURE_REWORK[masterforge:brown_clear_stained_glass]: review the glass tint in builds.
    // TEXTURE_REWORK[masterforge:green_clear_stained_glass]: review the glass tint in builds.
    // TEXTURE_REWORK[masterforge:red_clear_stained_glass]: review the glass tint in builds.
    // TEXTURE_REWORK[masterforge:black_clear_stained_glass]: review the glass tint in builds.
    private static final List<DeferredItem<BlockItem>> CLEAR_GLASS_COLORS = registerClearGlassColors();

    private static List<DeferredItem<BlockItem>> registerClearGlassColors() {
        var items = new ArrayList<DeferredItem<BlockItem>>();
        for(var color : net.minecraft.world.item.DyeColor.values()) {
            var id = color.getSerializedName() + "_clear_stained_glass";
            var glass = BLOCKS.registerBlock(id, props -> new net.minecraft.world.level.block.StainedGlassBlock(color, props),
                props -> props.mapColor(color.getMapColor()).strength(.3F).sound(net.minecraft.world.level.block.SoundType.GLASS)
                    .noOcclusion().isRedstoneConductor((state, level, pos) -> false));
            items.add(ITEMS.registerSimpleBlockItem(id, glass));
        }
        return List.copyOf(items);
    }

    // TEXTURE_REWORK[masterforge:mud_brick]: review the mud brick sprite with the block surface.
    public static final DeferredItem<Item> MUD_BRICK = ITEMS.registerSimpleItem("mud_brick");
    public static final DeferredBlock<Block> MUD_BRICKS = BLOCKS.registerSimpleBlock("mud_bricks",
        properties -> properties.mapColor(MapColor.COLOR_BROWN).strength(1.5F).requiresCorrectToolForDrops());
    // TEXTURE_REWORK[masterforge:mud_bricks]: review the fired mud block surface.
    public static final DeferredItem<BlockItem> MUD_BRICKS_ITEM = ITEMS.registerSimpleBlockItem("mud_bricks", MUD_BRICKS);

    public static final DeferredBlock<FoundryBlock> SMELTERY_CONTROLLER = BLOCKS.registerBlock("smeltery_controller",
        properties -> new FoundryBlock(properties, false), properties -> properties.mapColor(MapColor.COLOR_BLACK).strength(3F));
    public static final DeferredBlock<FoundryBlock> CASTING_TABLE = BLOCKS.registerBlock("casting_table",
        properties -> new FoundryBlock(properties, true), properties -> properties.mapColor(MapColor.COLOR_BLACK).strength(3F).noOcclusion());
    // TEXTURE_REWORK[masterforge:smeltery_controller]: replace provisional controller panel.
    public static final DeferredItem<BlockItem> SMELTERY_CONTROLLER_ITEM = ITEMS.registerSimpleBlockItem("smeltery_controller", SMELTERY_CONTROLLER);
    // TEXTURE_REWORK[masterforge:casting_table]: replace provisional casting surface.
    public static final DeferredItem<BlockItem> CASTING_TABLE_ITEM = ITEMS.registerSimpleBlockItem("casting_table", CASTING_TABLE);
    public static final DeferredBlock<FoundryBlock> CASTING_BASIN = BLOCKS.registerBlock("casting_basin",
        properties -> new FoundryBlock(properties, true), properties -> properties.mapColor(MapColor.COLOR_BLACK).strength(3F).noOcclusion());
    public static final DeferredBlock<FoundryPortBlock> SMELTERY_DRAIN = BLOCKS.registerBlock("smeltery_drain",
        FoundryPortBlock::new, properties -> properties.mapColor(MapColor.COLOR_BLACK).strength(3F));
    public static final DeferredBlock<FoundryPortBlock> SEARED_TANK = BLOCKS.registerBlock("seared_tank",
        FoundryPortBlock::new, properties -> properties.mapColor(MapColor.COLOR_BLACK).strength(3F).noOcclusion());
    public static final DeferredBlock<FoundryPortBlock> SEARED_GAUGE = BLOCKS.registerBlock("seared_gauge",
        FoundryPortBlock::new, properties -> properties.mapColor(MapColor.COLOR_BLACK).strength(3F).noOcclusion());
    public static final DeferredBlock<FoundryPortBlock> SEARED_WINDOW = BLOCKS.registerBlock("seared_window",
        FoundryPortBlock::new, properties -> properties.mapColor(MapColor.COLOR_BLACK).strength(3F).noOcclusion());
    // TEXTURE_REWORK[masterforge:seared_gauge]: revise the measuring frame and its glass faces.
    public static final DeferredItem<SearedTankItem> SEARED_GAUGE_ITEM = ITEMS.registerItem("seared_gauge",
        properties -> new SearedTankItem(SEARED_GAUGE.get(), properties.useBlockDescriptionPrefix()));
    // TEXTURE_REWORK[masterforge:seared_window]: revise the tall glass window and surrounding bricks.
    public static final DeferredItem<SearedTankItem> SEARED_WINDOW_ITEM = ITEMS.registerItem("seared_window",
        properties -> new SearedTankItem(SEARED_WINDOW.get(), properties.useBlockDescriptionPrefix()));
    public static final DeferredBlock<FoundryPortBlock> FAUCET = BLOCKS.registerBlock("faucet",
        FoundryPortBlock::new, properties -> properties.mapColor(MapColor.COLOR_BLACK).strength(2F).noOcclusion());
    // TEXTURE_REWORK[masterforge:casting_basin]: revise rim, inner faces and basin surfaces.
    public static final DeferredItem<BlockItem> CASTING_BASIN_ITEM = ITEMS.registerSimpleBlockItem("casting_basin", CASTING_BASIN);
    // TEXTURE_REWORK[masterforge:smeltery_drain]: revise drain inlet and outlet.
    public static final DeferredItem<BlockItem> SMELTERY_DRAIN_ITEM = ITEMS.registerSimpleBlockItem("smeltery_drain", SMELTERY_DRAIN);
    // TEXTURE_REWORK[masterforge:seared_tank]: revise fuel tank frame and glass.
    public static final DeferredItem<SearedTankItem> SEARED_TANK_ITEM = ITEMS.registerItem("seared_tank",
        properties -> new SearedTankItem(SEARED_TANK.get(), properties.useBlockDescriptionPrefix()));
    // TEXTURE_REWORK[masterforge:faucet]: revise spout surfaces and outlet.
    public static final DeferredItem<BlockItem> FAUCET_ITEM = ITEMS.registerSimpleBlockItem("faucet", FAUCET);
    // TEXTURE_REWORK[masterforge:workshop_guide]: give the workshop manual a dedicated cover.
    public static final DeferredItem<community.masterforge.guide.BookItem> WORKSHOP_GUIDE =
        ITEMS.registerItem("workshop_guide", properties -> new community.masterforge.guide.BookItem(properties,
            Identifier.fromNamespaceAndPath(MOD_ID, "workshop")));

    public static final DeferredBlock<community.masterforge.smeltery.FluidChannelBlock> FLUID_CHANNEL =
        BLOCKS.registerBlock("fluid_channel", community.masterforge.smeltery.FluidChannelBlock::new,
            properties -> properties.mapColor(MapColor.COLOR_BLACK).strength(2F).noOcclusion().requiresCorrectToolForDrops());
    // TEXTURE_REWORK[masterforge:fluid_channel]: revise the channel walls and flow arrow.
    public static final DeferredItem<BlockItem> FLUID_CHANNEL_ITEM = ITEMS.registerSimpleBlockItem("fluid_channel", FLUID_CHANNEL);
    private static final List<DeferredItem<BlockItem>> SLIME_CHANNELS = List.of(
        // TEXTURE_REWORK[masterforge:slime_channel_green]: refine the green slime and flow arrows.
        slimeChannel("green", MapColor.COLOR_LIGHT_GREEN),
        // TEXTURE_REWORK[masterforge:slime_channel_blue]: refine the blue slime and flow arrows.
        slimeChannel("blue", MapColor.COLOR_CYAN),
        // TEXTURE_REWORK[masterforge:slime_channel_purple]: refine the purple slime and flow arrows.
        slimeChannel("purple", MapColor.COLOR_PURPLE),
        // TEXTURE_REWORK[masterforge:slime_channel_blood]: refine the red slime and flow arrows.
        slimeChannel("blood", MapColor.COLOR_RED),
        // TEXTURE_REWORK[masterforge:slime_channel_magma]: refine the magma slime and flow arrows.
        slimeChannel("magma", MapColor.COLOR_ORANGE));

    private static DeferredItem<BlockItem> slimeChannel(String color, MapColor mapColor) {
        String name = "slime_channel_" + color;
        var block = BLOCKS.registerBlock(name, SlimeChannelBlock::new, props -> props.mapColor(mapColor)
            .strength(.4F).noOcclusion().noCollision().sound(net.minecraft.world.level.block.SoundType.SLIME_BLOCK));
        return ITEMS.registerSimpleBlockItem(name, block);
    }
    public static final Supplier<BlockEntityType<community.masterforge.smeltery.FluidChannelEntity>> FLUID_CHANNEL_ENTITY =
        BLOCK_ENTITIES.register("fluid_channel", () -> new BlockEntityType<>(community.masterforge.smeltery.FluidChannelEntity::new, FLUID_CHANNEL.get()));

    public static final DeferredBlock<community.masterforge.smeltery.TinkerTankBlock> TINKER_TANK =
        BLOCKS.registerBlock("tinker_tank_controller", community.masterforge.smeltery.TinkerTankBlock::new,
            properties -> properties.mapColor(MapColor.COLOR_BLACK).strength(3F, 20F).requiresCorrectToolForDrops());
    // TEXTURE_REWORK[masterforge:tinker_tank_controller]: revise the fluid controller frame.
    public static final DeferredItem<BlockItem> TINKER_TANK_ITEM = ITEMS.registerSimpleBlockItem("tinker_tank_controller", TINKER_TANK);
    public static final Supplier<MenuType<community.masterforge.smeltery.TinkerTankMenu>> TINKER_TANK_MENU =
        MENUS.register("tinker_tank", () -> new MenuType<>(community.masterforge.smeltery.TinkerTankMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final Supplier<BlockEntityType<community.masterforge.smeltery.TinkerTankEntity>> TINKER_TANK_ENTITY =
        BLOCK_ENTITIES.register("tinker_tank", () -> new BlockEntityType<>(community.masterforge.smeltery.TinkerTankEntity::new, TINKER_TANK.get()));

    public static final DeferredBlock<community.masterforge.smeltery.SearedFurnaceBlock> SEARED_FURNACE =
        BLOCKS.registerBlock("seared_furnace_controller", community.masterforge.smeltery.SearedFurnaceBlock::new,
            properties -> properties.mapColor(MapColor.COLOR_BLACK).strength(3F, 20F).requiresCorrectToolForDrops()
                .lightLevel(state -> state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT) ? 13 : 0));
    // TEXTURE_REWORK[masterforge:seared_furnace_controller]: revise heated and cold control panels.
    public static final DeferredItem<BlockItem> SEARED_FURNACE_ITEM = ITEMS.registerSimpleBlockItem("seared_furnace_controller", SEARED_FURNACE);
    public static final Supplier<BlockEntityType<community.masterforge.smeltery.SearedFurnaceEntity>> SEARED_FURNACE_ENTITY =
        BLOCK_ENTITIES.register("seared_furnace", () -> new BlockEntityType<>(community.masterforge.smeltery.SearedFurnaceEntity::new, SEARED_FURNACE.get()));
    public static final Supplier<MenuType<community.masterforge.smeltery.SearedFurnaceMenu>> SEARED_FURNACE_MENU =
        MENUS.register("seared_furnace", () -> new MenuType<>(community.masterforge.smeltery.SearedFurnaceMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final Supplier<MenuType<SmelteryMenu>> SMELTERY_MENU = MENUS.register("smeltery",
        () -> new MenuType<>(SmelteryMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final Supplier<BlockEntityType<SmelteryEntity>> SMELTERY_ENTITY = BLOCK_ENTITIES.register("smeltery",
        () -> new BlockEntityType<>(SmelteryEntity::new, SMELTERY_CONTROLLER.get()));
    public static final Supplier<BlockEntityType<SearedTankEntity>> SEARED_TANK_ENTITY =
        BLOCK_ENTITIES.register("seared_tank", () -> new BlockEntityType<>(
            SearedTankEntity::new, SEARED_TANK.get(), SEARED_GAUGE.get(), SEARED_WINDOW.get()));
    public static final Supplier<BlockEntityType<community.masterforge.smeltery.FaucetEntity>> FAUCET_ENTITY =
        BLOCK_ENTITIES.register("faucet", () -> new BlockEntityType<>(community.masterforge.smeltery.FaucetEntity::new, FAUCET.get()));
    public static final Supplier<BlockEntityType<CastingEntity>> CASTING_ENTITY = BLOCK_ENTITIES.register("casting_table",
        () -> new BlockEntityType<>(CastingEntity::new, CASTING_TABLE.get(), CASTING_BASIN.get()));

    public static final DeferredBlock<Block> TIN_ORE = BLOCKS.registerSimpleBlock("tin_ore",
        properties -> properties.mapColor(MapColor.STONE).strength(3F).requiresCorrectToolForDrops());
    // TEXTURE_REWORK[masterforge:tin_ore]: replace temporary iron ore sprite with tin ore artwork.
    public static final DeferredItem<BlockItem> TIN_ORE_ITEM = ITEMS.registerSimpleBlockItem("tin_ore", TIN_ORE);
    // TEXTURE_REWORK[masterforge:raw_tin]: replace temporary raw metal sprite.
    public static final DeferredItem<Item> RAW_TIN = ITEMS.registerSimpleItem("raw_tin");
    // TEXTURE_REWORK[masterforge:tin_ingot]: replace tinted ingot artwork.
    public static final DeferredItem<Item> TIN_INGOT = ITEMS.registerSimpleItem("tin_ingot");
    public static final DeferredBlock<Block> TIN_BLOCK = BLOCKS.registerSimpleBlock("tin_block",
        properties -> properties.mapColor(MapColor.METAL).strength(4F).requiresCorrectToolForDrops());
    // TEXTURE_REWORK[masterforge:tin_block]: replace provisional metal block artwork.
    public static final DeferredItem<BlockItem> TIN_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("tin_block", TIN_BLOCK);
    public static final DeferredBlock<Block> ALUMINUM_ORE = BLOCKS.registerSimpleBlock("aluminum_ore",
        properties -> properties.mapColor(MapColor.STONE).strength(3F).requiresCorrectToolForDrops());
    // TEXTURE_REWORK[masterforge:aluminum_ore]: refine the pale ore flecks.
    public static final DeferredItem<BlockItem> ALUMINUM_ORE_ITEM = ITEMS.registerSimpleBlockItem("aluminum_ore", ALUMINUM_ORE);
    // TEXTURE_REWORK[masterforge:raw_aluminum]: refine the raw aluminum profile.
    public static final DeferredItem<Item> RAW_ALUMINUM = ITEMS.registerSimpleItem("raw_aluminum");
    // TEXTURE_REWORK[masterforge:aluminum_ingot]: refine the aluminum finish.
    public static final DeferredItem<Item> ALUMINUM_INGOT = ITEMS.registerSimpleItem("aluminum_ingot");
    // TEXTURE_REWORK[masterforge:alubrass_ingot]: refine the aluminum brass finish.
    public static final DeferredItem<Item> ROSE_GOLD_INGOT = ITEMS.registerSimpleItem("rose_gold_ingot");
    public static final DeferredItem<Item> ALUBRASS_INGOT = ITEMS.registerSimpleItem("alubrass_ingot");
    public static final DeferredBlock<Block> ALUMINUM_BLOCK = metalBlock("aluminum_block");
    public static final DeferredBlock<Block> ALUBRASS_BLOCK = metalBlock("alubrass_block");
    // TEXTURE_REWORK[masterforge:aluminum_block]: refine the fore-edge and metal surface.
    public static final DeferredItem<BlockItem> ALUMINUM_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("aluminum_block", ALUMINUM_BLOCK);
    // TEXTURE_REWORK[masterforge:alubrass_block]: refine the fore-edge and alloy surface.
    public static final DeferredItem<BlockItem> ALUBRASS_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("alubrass_block", ALUBRASS_BLOCK);

    // TEXTURE_REWORK[masterforge:bronze_ingot]: replace tinted ingot artwork.
    public static final DeferredItem<Item> BRONZE_INGOT = ITEMS.registerSimpleItem("bronze_ingot");
    public static final DeferredBlock<Block> BRONZE_BLOCK = BLOCKS.registerSimpleBlock("bronze_block",
        properties -> properties.mapColor(MapColor.METAL).strength(4F).requiresCorrectToolForDrops());
    // TEXTURE_REWORK[masterforge:bronze_block]: replace provisional metal block artwork.
    public static final DeferredItem<BlockItem> BRONZE_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("bronze_block", BRONZE_BLOCK);

    public static final DeferredBlock<Block> COBALT_ORE = netherOre("cobalt_ore");
    public static final DeferredBlock<Block> ARDITE_ORE = netherOre("ardite_ore");
    // TEXTURE_REWORK[masterforge:cobalt_ore]: revise the Nether ore sprite.
    public static final DeferredItem<BlockItem> COBALT_ORE_ITEM = ITEMS.registerSimpleBlockItem("cobalt_ore", COBALT_ORE);
    // TEXTURE_REWORK[masterforge:ardite_ore]: revise the Nether ore sprite.
    public static final DeferredItem<BlockItem> ARDITE_ORE_ITEM = ITEMS.registerSimpleBlockItem("ardite_ore", ARDITE_ORE);
    // TEXTURE_REWORK[masterforge:cobalt_ingot]: revise the ingot sprite.
    public static final DeferredItem<Item> COBALT_INGOT = ITEMS.registerSimpleItem("cobalt_ingot");
    // TEXTURE_REWORK[masterforge:ardite_ingot]: revise the ingot sprite.
    public static final DeferredItem<Item> ARDITE_INGOT = ITEMS.registerSimpleItem("ardite_ingot");
    // TEXTURE_REWORK[masterforge:manyullyn_ingot]: revise the ingot sprite.
    public static final DeferredItem<Item> MANYULLYN_INGOT = ITEMS.registerSimpleItem("manyullyn_ingot");
    public static final DeferredBlock<Block> COBALT_BLOCK = metalBlock("cobalt_block");
    public static final DeferredBlock<Block> ARDITE_BLOCK = metalBlock("ardite_block");
    public static final DeferredBlock<Block> MANYULLYN_BLOCK = metalBlock("manyullyn_block");
    // TEXTURE_REWORK[masterforge:cobalt_block]: revise the block sprite.
    public static final DeferredItem<BlockItem> COBALT_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("cobalt_block", COBALT_BLOCK);
    // TEXTURE_REWORK[masterforge:ardite_block]: revise the block sprite.
    public static final DeferredItem<BlockItem> ARDITE_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("ardite_block", ARDITE_BLOCK);
    // TEXTURE_REWORK[masterforge:manyullyn_block]: revise the block sprite.
    public static final DeferredItem<BlockItem> MANYULLYN_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("manyullyn_block", MANYULLYN_BLOCK);

    // TEXTURE_REWORK[masterforge:pigiron_ingot]: replace provisional ingot tint.
    public static final DeferredItem<Item> PIGIRON_INGOT = ITEMS.registerSimpleItem("pigiron_ingot");
    public static final DeferredBlock<Block> PIGIRON_BLOCK = metalBlock("pigiron_block");
    // TEXTURE_REWORK[masterforge:pigiron_block]: replace provisional storage block texture.
    public static final DeferredItem<BlockItem> PIGIRON_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("pigiron_block", PIGIRON_BLOCK);
    // TEXTURE_REWORK[masterforge:knightslime_ingot]: replace provisional ingot tint.
    public static final DeferredItem<Item> KNIGHTSLIME_INGOT = ITEMS.registerSimpleItem("knightslime_ingot");
    public static final DeferredBlock<Block> KNIGHTSLIME_BLOCK = metalBlock("knightslime_block");
    // TEXTURE_REWORK[masterforge:knightslime_block]: replace provisional storage block texture.
    public static final DeferredItem<BlockItem> KNIGHTSLIME_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("knightslime_block", KNIGHTSLIME_BLOCK);
    // TEXTURE_REWORK[masterforge:purple_slimeball]: replace provisional tint.
    public static final DeferredItem<Item> PURPLE_SLIMEBALL = ITEMS.registerSimpleItem("purple_slimeball");
    // TEXTURE_REWORK[masterforge:blood_slimeball]: replace provisional tint.
    public static final DeferredItem<Item> BLOOD_SLIMEBALL = ITEMS.registerSimpleItem("blood_slimeball");
    // TEXTURE_REWORK[masterforge:bacon]: replace temporary porkchop icon.
    public static final DeferredItem<Item> BACON = ITEMS.registerSimpleItem("bacon",
        properties -> properties.food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(3).saturationModifier(.5F).build()));

    private static DeferredBlock<Block> netherOre(String id) {
        return BLOCKS.registerSimpleBlock(id, properties -> properties.mapColor(MapColor.NETHER)
            .strength(3F).requiresCorrectToolForDrops());
    }

    private static DeferredBlock<Block> metalBlock(String id) {
        return BLOCKS.registerSimpleBlock(id, properties -> properties.mapColor(MapColor.METAL)
            .strength(4F).requiresCorrectToolForDrops());
    }

    private static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, MOD_ID);
    private static final DeferredRegister<net.minecraft.world.item.crafting.RecipeType<?>> RECIPE_TYPES =
        DeferredRegister.create(Registries.RECIPE_TYPE, MOD_ID);
    public static final Supplier<net.minecraft.world.item.crafting.RecipeType<community.masterforge.smeltery.Alloy>> ALLOY_TYPE =
        RECIPE_TYPES.register("alloy", net.minecraft.world.item.crafting.RecipeType::simple);
    public static final Supplier<net.minecraft.world.item.crafting.RecipeType<community.masterforge.smeltery.Melting>> MELTING_TYPE =
        RECIPE_TYPES.register("melting", net.minecraft.world.item.crafting.RecipeType::simple);
    public static final Supplier<net.minecraft.world.item.crafting.RecipeType<DryingRecipe>> DRYING_TYPE =
        RECIPE_TYPES.register("drying", net.minecraft.world.item.crafting.RecipeType::simple);
    public static final Supplier<net.minecraft.world.item.crafting.RecipeType<TableCastingRecipe>> TABLE_CASTING_TYPE =
        RECIPE_TYPES.register("table_casting", net.minecraft.world.item.crafting.RecipeType::simple);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, MOD_ID);
    public static final Supplier<DataComponentType<Boolean>> ARMOR_DURABILITY_UPGRADED = COMPONENTS.register("armor_durability_upgraded",
        () -> DataComponentType.<Boolean>builder().persistent(com.mojang.serialization.Codec.BOOL)
            .networkSynchronized(ByteBufCodecs.BOOL).build());
    public static final Supplier<DataComponentType<Integer>> TOOL_ENERGY = COMPONENTS.register("tool_energy",
        () -> DataComponentType.<Integer>builder().persistent(com.mojang.serialization.Codec.intRange(0, 1_000_000)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final DeferredBlock<community.masterforge.power.PowerCell> POWER_CELL = BLOCKS.registerBlock("power_cell",
        community.masterforge.power.PowerCell::new, properties -> properties.strength(4F));
    public static final DeferredItem<BlockItem> POWER_CELL_ITEM = ITEMS.registerSimpleBlockItem("power_cell", POWER_CELL);
    public static final DeferredItem<community.masterforge.power.PowerCell.Portable> PORTABLE_POWER_CELL = ITEMS.registerItem("portable_power_cell",
        community.masterforge.power.PowerCell.Portable::new);
    public static final Supplier<BlockEntityType<community.masterforge.power.PowerCell.Storage>> POWER_CELL_ENTITY =
        BLOCK_ENTITIES.register("power_cell", () -> new BlockEntityType<>(community.masterforge.power.PowerCell.Storage::new, POWER_CELL.get()));
    public static final Supplier<DataComponentType<Integer>> AE_UPGRADE = COMPONENTS.register("ae_upgrade",
        () -> DataComponentType.<Integer>builder().persistent(com.mojang.serialization.Codec.intRange(0, 2)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final Supplier<DataComponentType<net.minecraft.core.GlobalPos>> AE_TARGET = COMPONENTS.register("ae_target",
        () -> DataComponentType.<net.minecraft.core.GlobalPos>builder().persistent(net.minecraft.core.GlobalPos.CODEC)
            .networkSynchronized(net.minecraft.core.GlobalPos.STREAM_CODEC).build());
    public static final DeferredItem<Item> CERTUS_UPGRADE = ITEMS.registerSimpleItem("certus_upgrade");
    public static final DeferredItem<Item> FLUIX_UPGRADE = ITEMS.registerSimpleItem("fluix_upgrade");
    public static final Supplier<DataComponentType<ToolComposition>> COMPOSITION = COMPONENTS.register("composition",
        () -> DataComponentType.<ToolComposition>builder().persistent(ToolComposition.CODEC)
            .networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(ToolComposition.CODEC)).build());
    public static final Supplier<RecipeSerializer<community.masterforge.smeltery.Alloy>> ALLOY_SERIALIZER =
        SERIALIZERS.register("alloy", () -> new RecipeSerializer<>(community.masterforge.smeltery.Alloy.CODEC,
            community.masterforge.smeltery.Alloy.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<community.masterforge.smeltery.Melting>> MELTING_SERIALIZER =
        SERIALIZERS.register("melting", () -> new RecipeSerializer<>(community.masterforge.smeltery.Melting.CODEC,
            community.masterforge.smeltery.Melting.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<DryingRecipe>> DRYING_SERIALIZER =
        SERIALIZERS.register("drying", () -> new RecipeSerializer<>(DryingRecipe.CODEC, DryingRecipe.STREAM_CODEC));
    public static final Supplier<RecipeSerializer<TableCastingRecipe>> TABLE_CASTING_SERIALIZER =
        SERIALIZERS.register("table_casting", () -> new RecipeSerializer<>(TableCastingRecipe.CODEC, TableCastingRecipe.STREAM_CODEC));
    public static final Supplier<DataComponentType<Integer>> SPAGHETTI_TOPPINGS = COMPONENTS.register("spaghetti_toppings",
        () -> DataComponentType.<Integer>builder().persistent(net.minecraft.util.ExtraCodecs.intRange(0, 3))
            .networkSynchronized(ByteBufCodecs.VAR_INT).build());
    // TEXTURE_REWORK[masterforge:hard_spaghetti]: refine the raw noodle bundle.
    public static final DeferredItem<Item> HARD_SPAGHETTI = ITEMS.registerSimpleItem("hard_spaghetti");
    // TEXTURE_REWORK[masterforge:wet_spaghetti]: refine the soaked noodles.
    public static final DeferredItem<Item> WET_SPAGHETTI = ITEMS.registerSimpleItem("wet_spaghetti");
    // TEXTURE_REWORK[masterforge:cold_spaghetti]: refine the dried noodle plate.
    public static final DeferredItem<Item> COLD_SPAGHETTI = ITEMS.registerSimpleItem("cold_spaghetti");
    // TEXTURE_REWORK[masterforge:moms_spaghetti]: refine the finished dish.
    public static final DeferredItem<MomsSpaghetti> MOMS_SPAGHETTI = ITEMS.registerItem("moms_spaghetti", MomsSpaghetti::new);
    public static final Supplier<RecipeSerializer<AssemblyRecipe>> ASSEMBLY = SERIALIZERS.register("assembly",
        () -> new RecipeSerializer<>(MapCodec.unit(AssemblyRecipe::new), AssemblyRecipe.STREAM_CODEC));
    public static final DeferredBlock<Block> FIREWOOD = BLOCKS.registerSimpleBlock("firewood",
        properties -> properties.strength(2F).sound(net.minecraft.world.level.block.SoundType.WOOD));
    public static final DeferredBlock<Block> LAVAWOOD = BLOCKS.registerSimpleBlock("lavawood",
        properties -> properties.strength(2F).sound(net.minecraft.world.level.block.SoundType.WOOD));
    // TEXTURE_REWORK[masterforge:firewood]: revise the blazing wood block material.
    public static final DeferredItem<BlockItem> FIREWOOD_ITEM = ITEMS.registerSimpleBlockItem("firewood", FIREWOOD);
    // TEXTURE_REWORK[masterforge:lavawood]: revise the lava-soaked wood block material.
    public static final DeferredItem<BlockItem> LAVAWOOD_ITEM = ITEMS.registerSimpleBlockItem("lavawood", LAVAWOOD);
    // TEXTURE_REWORK[masterforge:mud_brick_slab], TEXTURE_REWORK[masterforge:mud_brick_stairs]: review alongside the full brick.
    private static final List<DeferredItem<BlockItem>> MUD_BRICK_SHAPES = community.masterforge.building.MasonryShapes.register(
        BLOCKS, ITEMS, "mud_brick", MUD_BRICKS, props -> props.mapColor(MapColor.COLOR_BROWN).strength(1.5F)
            .requiresCorrectToolForDrops());
    // TEXTURE_REWORK[masterforge:firewood_slab], TEXTURE_REWORK[masterforge:firewood_stairs]: review the animated surface.
    private static final List<DeferredItem<BlockItem>> FIREWOOD_SHAPES = community.masterforge.building.MasonryShapes.register(
        BLOCKS, ITEMS, "firewood", FIREWOOD, props -> props.strength(2F).sound(net.minecraft.world.level.block.SoundType.WOOD));
    // TEXTURE_REWORK[masterforge:lavawood_slab], TEXTURE_REWORK[masterforge:lavawood_stairs]: review the lava-soaked surface.
    private static final List<DeferredItem<BlockItem>> LAVAWOOD_SHAPES = community.masterforge.building.MasonryShapes.register(
        BLOCKS, ITEMS, "lavawood", LAVAWOOD, props -> props.strength(2F).sound(net.minecraft.world.level.block.SoundType.WOOD));
    // TEXTURE_REWORK[masterforge:modifier_glow]: revise the light patch placed by the Glowing modifier.
    public static final DeferredBlock<community.masterforge.tool.ModifierGlowBlock> MODIFIER_GLOW = BLOCKS.registerBlock(
        "modifier_glow", community.masterforge.tool.ModifierGlowBlock::new,
        properties -> properties.noCollision().noOcclusion().instabreak().noLootTable().lightLevel(state -> 14));
    // TEXTURE_REWORK[masterforge:glowing_ingredient]: revise the luminous eye asset.
    public static final DeferredItem<Item> GLOWING_INGREDIENT = ITEMS.registerSimpleItem("glowing_ingredient");
    // TEXTURE_REWORK[masterforge:glowball]: revise the luminous orb and glints.
    public static final DeferredItem<Glowball.ThrowableItem> GLOWBALL = ITEMS.registerItem("glowball", Glowball.ThrowableItem::new);
    public static final DeferredBlock<PunjiBlock> PUNJI_BLOCK = BLOCKS.registerBlock("punji_sticks", PunjiBlock::new,
        properties -> properties.mapColor(MapColor.PLANT).strength(3F).noCollision().noOcclusion()
            .sound(net.minecraft.world.level.block.SoundType.BAMBOO));
    // TEXTURE_REWORK[masterforge:punji_sticks]: revise tip shading and tied base.
    public static final DeferredItem<BlockItem> PUNJI_STICKS = ITEMS.registerSimpleBlockItem("punji_sticks", PUNJI_BLOCK);
    // TEXTURE_REWORK[masterforge:stone_stick]: replace the provisional stone rod.
    public static final DeferredItem<Item> STONE_STICK = ITEMS.registerSimpleItem("stone_stick");
    public static final DeferredBlock<net.minecraft.world.level.block.LadderBlock> STONE_LADDER = BLOCKS.registerBlock(
        "stone_ladder", net.minecraft.world.level.block.LadderBlock::new,
        props -> props.forceSolidOff().strength(.1F).noOcclusion().sound(net.minecraft.world.level.block.SoundType.STONE)
            .pushReaction(net.minecraft.world.level.material.PushReaction.POPPED));
    // TEXTURE_REWORK[masterforge:stone_ladder]: refine the stone rungs and side rails.
    public static final DeferredItem<BlockItem> STONE_LADDER_ITEM = ITEMS.registerSimpleBlockItem("stone_ladder", STONE_LADDER);
    public static final DeferredBlock<net.minecraft.world.level.block.TorchBlock> STONE_TORCH = BLOCKS.registerBlock(
        "stone_torch", props -> new net.minecraft.world.level.block.TorchBlock(net.minecraft.core.particles.ParticleTypes.FLAME, props),
        MasterForge::stoneTorchProperties);
    public static final DeferredBlock<net.minecraft.world.level.block.WallTorchBlock> WALL_STONE_TORCH = BLOCKS.registerBlock(
        "wall_stone_torch", props -> new net.minecraft.world.level.block.WallTorchBlock(net.minecraft.core.particles.ParticleTypes.FLAME, props),
        props -> stoneTorchProperties(props).overrideLootTable(STONE_TORCH.get().getLootTable()));
    // TEXTURE_REWORK[masterforge:stone_torch]: refine the stone handle and lit coal.
    public static final DeferredItem<net.minecraft.world.item.StandingAndWallBlockItem> STONE_TORCH_ITEM = ITEMS.registerItem(
        "stone_torch", props -> new net.minecraft.world.item.StandingAndWallBlockItem(STONE_TORCH.get(), WALL_STONE_TORCH.get(),
            net.minecraft.core.Direction.DOWN, props.useBlockDescriptionPrefix()));

    private static net.minecraft.world.level.block.state.BlockBehaviour.Properties stoneTorchProperties(
            net.minecraft.world.level.block.state.BlockBehaviour.Properties props) {
        return props.noCollision().instabreak().lightLevel(state -> 14).sound(net.minecraft.world.level.block.SoundType.STONE)
            .pushReaction(net.minecraft.world.level.material.PushReaction.POPPED);
    }
    public static final DeferredBlock<RackBlock> DRYING_RACK = rack("drying_rack");
    public static final DeferredBlock<RackBlock> ITEM_RACK = rack("item_rack");
    public static final Supplier<BlockEntityType<RackEntity>> RACK_ENTITY =
        BLOCK_ENTITIES.register("rack", () -> new BlockEntityType<>(RackEntity::new, DRYING_RACK.get(), ITEM_RACK.get()));
    // TEXTURE_REWORK[masterforge:drying_rack]: replace the provisional oak rails.
    public static final DeferredItem<BlockItem> DRYING_RACK_ITEM = ITEMS.registerSimpleBlockItem("drying_rack", DRYING_RACK);
    // TEXTURE_REWORK[masterforge:item_rack]: replace the provisional oak rails.
    public static final DeferredItem<BlockItem> ITEM_RACK_ITEM = ITEMS.registerSimpleBlockItem("item_rack", ITEM_RACK);
    public static final DeferredBlock<WoodenHopperBlock> WOODEN_HOPPER = BLOCKS.registerBlock("wooden_hopper", WoodenHopperBlock::new,
        props -> props.mapColor(MapColor.WOOD).strength(2F).noOcclusion().sound(net.minecraft.world.level.block.SoundType.WOOD));
    // TEXTURE_REWORK[masterforge:wooden_hopper]: refine the funnel rim and spout.
    public static final DeferredItem<BlockItem> WOODEN_HOPPER_ITEM = ITEMS.registerSimpleBlockItem("wooden_hopper", WOODEN_HOPPER);
    public static final Supplier<BlockEntityType<WoodenHopperEntity>> WOODEN_HOPPER_ENTITY =
        BLOCK_ENTITIES.register("wooden_hopper", () -> new BlockEntityType<>(WoodenHopperEntity::new, WOODEN_HOPPER.get()));
    public static final Supplier<MenuType<WoodenHopperMenu>> WOODEN_HOPPER_MENU =
        MENUS.register("wooden_hopper", () -> new MenuType<>(WoodenHopperMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredBlock<net.minecraft.world.level.block.RailBlock> WOOD_RAIL = woodenRail("wood_rail");
    public static final DeferredBlock<net.minecraft.world.level.block.RailBlock> WOOD_RAIL_TRAPDOOR = woodenRail("wood_rail_trapdoor");
    // TEXTURE_REWORK[masterforge:wood_rail]: refine the wooden tracks and sleepers.
    public static final DeferredItem<BlockItem> WOOD_RAIL_ITEM = ITEMS.registerSimpleBlockItem("wood_rail", WOOD_RAIL);
    // TEXTURE_REWORK[masterforge:wood_rail_trapdoor]: make the unloading hatch more distinct.
    public static final DeferredItem<BlockItem> WOOD_RAIL_TRAPDOOR_ITEM = ITEMS.registerSimpleBlockItem("wood_rail_trapdoor", WOOD_RAIL_TRAPDOOR);
    public static final DeferredBlock<FancyFrameSurface> FANCY_FRAME_SURFACE = BLOCKS.registerBlock("fancy_frame_surface",
        FancyFrameSurface::new, properties -> properties.noCollision().noOcclusion().noLootTable());
    private static final EnumMap<FancyFrame.Style, DeferredItem<FancyFrame.FrameItem>> FRAME_ITEMS = new EnumMap<>(FancyFrame.Style.class);
    static {
        // TEXTURE_REWORK[masterforge:fancy_frame_jewel]: refine the inset gems and inset tile.
        registerFrame(FancyFrame.Style.JEWEL);
        // TEXTURE_REWORK[masterforge:fancy_frame_cobalt]: refine the blue metal border.
        registerFrame(FancyFrame.Style.COBALT);
        // TEXTURE_REWORK[masterforge:fancy_frame_ardite]: refine the orange metal border.
        registerFrame(FancyFrame.Style.ARDITE);
        // TEXTURE_REWORK[masterforge:fancy_frame_manyullyn]: refine the violet metal border.
        registerFrame(FancyFrame.Style.MANYULLYN);
        // TEXTURE_REWORK[masterforge:fancy_frame_gold]: refine the gilt edges.
        registerFrame(FancyFrame.Style.GOLD);
        // TEXTURE_REWORK[masterforge:fancy_frame_clear]: refine the glass corners.
        registerFrame(FancyFrame.Style.CLEAR);
        // TEXTURE_REWORK[masterforge:fancy_frame_alubrass]: refine the brass border.
        registerFrame(FancyFrame.Style.ALUBRASS);
    }
    // TEXTURE_REWORK[masterforge:cobalt_nugget]: distinguish the cobalt granule from other nuggets.
    public static final DeferredItem<Item> COBALT_NUGGET = ITEMS.registerSimpleItem("cobalt_nugget");
    // TEXTURE_REWORK[masterforge:ardite_nugget]: distinguish the ardite granule from other nuggets.
    public static final DeferredItem<Item> ARDITE_NUGGET = ITEMS.registerSimpleItem("ardite_nugget");
    // TEXTURE_REWORK[masterforge:manyullyn_nugget]: distinguish the manyullyn granule from other nuggets.
    public static final DeferredItem<Item> MANYULLYN_NUGGET = ITEMS.registerSimpleItem("manyullyn_nugget");
    // TEXTURE_REWORK[masterforge:nugget_cast]: revise the narrow cast depression.
    public static final DeferredItem<Item> NUGGET_CAST = ITEMS.registerItem("nugget_cast", props -> new Item(props.stacksTo(1)));
    // TEXTURE_REWORK[masterforge:plate_cast]: revise the wide cast depression.
    public static final DeferredItem<Item> PLATE_CAST = ITEMS.registerItem("plate_cast", props -> new Item(props.stacksTo(1)));
    // TEXTURE_REWORK[masterforge:gear_cast]: revise the ring-shaped cast depression.
    public static final DeferredItem<Item> GEAR_CAST = ITEMS.registerItem("gear_cast", props -> new Item(props.stacksTo(1)));
    private static final List<DeferredItem<Item>> METAL_FORMS = registerMetalForms();

    private static List<DeferredItem<Item>> registerMetalForms() {
        var items = new java.util.ArrayList<DeferredItem<Item>>();
        for(var metal : community.masterforge.smeltery.Metal.values()) {
            if(!metal.canForge()) continue;
            // TEXTURE_REWORK[masterforge:<metal>_plate] and [masterforge:<metal>_gear]: refine the generated form sprites.
            items.add(ITEMS.registerSimpleItem(metal.id() + "_plate"));
            items.add(ITEMS.registerSimpleItem(metal.id() + "_gear"));
            switch(metal) {
                // TEXTURE_REWORK[masterforge:tin_nugget]: refine the pale tin granule.
                case TIN -> items.add(ITEMS.registerSimpleItem("tin_nugget"));
                // TEXTURE_REWORK[masterforge:bronze_nugget]: refine the bronze granule.
                case BRONZE -> items.add(ITEMS.registerSimpleItem("bronze_nugget"));
                // TEXTURE_REWORK[masterforge:pigiron_nugget]: refine the pink pig iron granule.
                case PIGIRON -> items.add(ITEMS.registerSimpleItem("pigiron_nugget"));
                // TEXTURE_REWORK[masterforge:knightslime_nugget]: refine the Knightslime granule.
                case KNIGHTSLIME -> items.add(ITEMS.registerSimpleItem("knightslime_nugget"));
                // TEXTURE_REWORK[masterforge:aluminum_nugget]: refine the pale aluminum granule.
                case ALUMINUM -> items.add(ITEMS.registerSimpleItem("aluminum_nugget"));
                // TEXTURE_REWORK[masterforge:alubrass_nugget]: refine the aluminum brass granule.
                case ALUBRASS -> items.add(ITEMS.registerSimpleItem("alubrass_nugget"));
                default -> { }
            }
        }
        return List.copyOf(items);
    }

    private static void registerFrame(FancyFrame.Style style) {
        FRAME_ITEMS.put(style, ITEMS.registerItem("fancy_frame_" + style.getSerializedName(), props -> new FancyFrame.FrameItem(props, style)));
    }

    public static FancyFrame.FrameItem frameItem(FancyFrame.Style style) {
        return FRAME_ITEMS.get(style).get();
    }

    private static DeferredBlock<net.minecraft.world.level.block.RailBlock> woodenRail(String name) {
        return BLOCKS.registerBlock(name, net.minecraft.world.level.block.RailBlock::new,
            props -> props.noCollision().strength(.2F).sound(net.minecraft.world.level.block.SoundType.WOOD));
    }
    private static final DeferredBlock<Block> DRIED_CLAY =
        BLOCKS.registerSimpleBlock("dried_clay", properties -> properties.mapColor(MapColor.CLAY).strength(.6F));
    private static final BrownstoneMasonry BROWNSTONE_MASONRY = new BrownstoneMasonry(BLOCKS, ITEMS, DRIED_CLAY);
    // TEXTURE_REWORK[masterforge:dried_clay]: refine the provisional clay surface.
    private static final DeferredItem<BlockItem> DRIED_CLAY_ITEM = ITEMS.registerSimpleBlockItem("dried_clay", DRIED_CLAY);
    // TEXTURE_REWORK[masterforge:dried_brick]: replace the provisional dried-clay brick.
    private static final DeferredItem<Item> DRIED_BRICK = ITEMS.registerSimpleItem("dried_brick");

    private static final List<DeferredItem<Item>> DRIED_FOODS = List.of(
        // TEXTURE_REWORK[masterforge:jerky_monster]: revise the irregular strip.
        driedFood("jerky_monster", 4, .4F),
        // TEXTURE_REWORK[masterforge:jerky_beef]: revise the cured beef strip.
        driedFood("jerky_beef", 8, 1F),
        // TEXTURE_REWORK[masterforge:jerky_chicken]: revise the pale cured strip.
        driedFood("jerky_chicken", 6, .8F),
        // TEXTURE_REWORK[masterforge:jerky_pork]: revise the cured pork strip.
        driedFood("jerky_pork", 8, 1F),
        // TEXTURE_REWORK[masterforge:jerky_mutton]: revise the cured mutton strip.
        driedFood("jerky_mutton", 6, 1F),
        // TEXTURE_REWORK[masterforge:jerky_rabbit]: revise the cured rabbit strip.
        driedFood("jerky_rabbit", 5, .8F),
        // TEXTURE_REWORK[masterforge:jerky_fish]: revise the dried cod silhouette.
        driedFood("jerky_fish", 5, .8F),
        // TEXTURE_REWORK[masterforge:jerky_salmon]: revise the dried salmon silhouette.
        driedFood("jerky_salmon", 6, 1F),
        // TEXTURE_REWORK[masterforge:jerky_clownfish]: revise the dried tropical fish silhouette.
        driedFood("jerky_clownfish", 3, .8F),
        // TEXTURE_REWORK[masterforge:jerky_pufferfish]: revise the dried pufferfish silhouette.
        driedFood("jerky_pufferfish", 3, .8F),
        // TEXTURE_REWORK[masterforge:slimedrop_green]: refine the solid green candy.
        slimeDrop("green", 1, 1F, net.minecraft.world.effect.MobEffects.SPEED, 2),
        // TEXTURE_REWORK[masterforge:slimedrop_blue]: refine the solid blue candy.
        slimeDrop("blue", 3, 1F, net.minecraft.world.effect.MobEffects.JUMP_BOOST, 2),
        // TEXTURE_REWORK[masterforge:slimedrop_purple]: refine the solid violet candy.
        slimeDrop("purple", 3, 2F, net.minecraft.world.effect.MobEffects.LUCK, 0),
        // TEXTURE_REWORK[masterforge:slimedrop_blood]: refine the solid red candy.
        slimeDrop("blood", 3, 1.5F, net.minecraft.world.effect.MobEffects.HEALTH_BOOST, 0),
        // TEXTURE_REWORK[masterforge:slimedrop_magma]: refine the solid orange candy.
        slimeDrop("magma", 6, 1F, net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 0));

    private static DeferredItem<Item> driedFood(String name, int nutrition, float saturation) {
        return ITEMS.registerSimpleItem(name, properties -> properties.food(driedNutrition(nutrition, saturation)));
    }

    private static DeferredItem<Item> slimeDrop(String color, int nutrition, float saturation,
            net.minecraft.core.Holder<MobEffect> effect, int amplifier) {
        var consumable = net.minecraft.world.item.component.Consumable.builder().onConsume(
            new net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect(
                new net.minecraft.world.effect.MobEffectInstance(effect, 1800, amplifier))).build();
        return ITEMS.registerSimpleItem("slimedrop_" + color,
            properties -> properties.food(driedNutrition(nutrition, saturation), consumable));
    }

    private static net.minecraft.world.food.FoodProperties driedNutrition(int nutrition, float saturation) {
        return new net.minecraft.world.food.FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build();
    }

    private static DeferredBlock<RackBlock> rack(String name) {
        return BLOCKS.registerBlock(name, RackBlock::new,
            properties -> properties.mapColor(MapColor.WOOD).strength(1.5F).noOcclusion()
                .sound(net.minecraft.world.level.block.SoundType.WOOD));
    }
    public static final DeferredBlock<community.masterforge.tool.UndeadSoilBlock> GRAVEYARD_SOIL = BLOCKS.registerBlock("graveyard_soil",
        properties -> new community.masterforge.tool.UndeadSoilBlock(properties, false), properties -> properties.strength(0.5F));
    public static final DeferredBlock<community.masterforge.tool.UndeadSoilBlock> CONSECRATED_SOIL = BLOCKS.registerBlock("consecrated_soil",
        properties -> new community.masterforge.tool.UndeadSoilBlock(properties, true), properties -> properties.strength(0.5F));
    // TEXTURE_REWORK[masterforge:graveyard_soil]: revise the soil and bones texture.
    public static final DeferredItem<BlockItem> GRAVEYARD_SOIL_ITEM = ITEMS.registerSimpleBlockItem("graveyard_soil", GRAVEYARD_SOIL);
    // TEXTURE_REWORK[masterforge:consecrated_soil]: revise the consecrated soil texture.
    public static final DeferredItem<BlockItem> CONSECRATED_SOIL_ITEM = ITEMS.registerSimpleBlockItem("consecrated_soil", CONSECRATED_SOIL);
    private static final DeferredRegister<net.neoforged.neoforge.attachment.AttachmentType<?>> ATTACHMENTS =
        DeferredRegister.create(net.neoforged.neoforge.registries.NeoForgeRegistries.ATTACHMENT_TYPES, MOD_ID);
    static final Supplier<net.neoforged.neoforge.attachment.AttachmentType<Boolean>> RECEIVED_GUIDE =
        ATTACHMENTS.register("received_guide", () -> net.neoforged.neoforge.attachment.AttachmentType.builder(() -> false)
            .serialize(com.mojang.serialization.Codec.BOOL.optionalFieldOf("delivered", false)).copyOnDeath().build());
    public static final Supplier<net.neoforged.neoforge.attachment.AttachmentType<List<ItemStack>>> SOULBOUND_TOOLS =
        ATTACHMENTS.register("soulbound_tools", () -> net.neoforged.neoforge.attachment.AttachmentType
            .<List<ItemStack>>builder(() -> List.of()).serialize(ItemStack.CODEC.listOf().fieldOf("tools")).build());
    public static final Supplier<net.neoforged.neoforge.attachment.AttachmentType<Double>> SLIME_BOUNCE =
        ATTACHMENTS.register("slime_bounce", () -> net.neoforged.neoforge.attachment.AttachmentType.builder(() -> 0D).build());
    public static final Supplier<net.neoforged.neoforge.attachment.AttachmentType<java.util.Optional<java.util.UUID>>> PIGGYBACK_LINK =
        ATTACHMENTS.register("piggyback_link", () -> net.neoforged.neoforge.attachment.AttachmentType
            .<java.util.Optional<java.util.UUID>>builder(java.util.Optional::empty).build());
    // TEXTURE_REWORK[masterforge:piggyback_pack]: refine the provisional straps and leather pouch.
    public static final DeferredItem<PiggybackCarrier.PackItem> PIGGYBACK_PACK =
        ITEMS.registerItem("piggyback_pack", PiggybackCarrier.PackItem::new);
    // TEXTURE_REWORK[masterforge:blasting_charge]: revise the bundled explosive sprite.
    // TEXTURE_REWORK[masterforge:green_slime_crystal]: replace the temporary tinted item.
    public static final DeferredItem<Item> GREEN_SLIME_CRYSTAL = ITEMS.registerSimpleItem("green_slime_crystal");
    // TEXTURE_REWORK[masterforge:blue_slime_crystal]: replace the temporary tinted item.
    public static final DeferredItem<Item> BLUE_SLIME_CRYSTAL = ITEMS.registerSimpleItem("blue_slime_crystal");
    // TEXTURE_REWORK[masterforge:magma_slime_crystal]: replace the temporary tinted item.
    public static final DeferredItem<Item> MAGMA_SLIME_CRYSTAL = ITEMS.registerSimpleItem("magma_slime_crystal");
    // TEXTURE_REWORK[masterforge:green_slimy_mud]: replace the temporary tinted item.
    public static final DeferredBlock<? extends Block> GREEN_SLIMY_MUD_BLOCK = BLOCKS.registerBlock("green_slimy_mud", community.masterforge.world.SlimyMudBlock::new,
        props -> props.mapColor(MapColor.COLOR_LIGHT_GREEN).strength(.6F).sound(net.minecraft.world.level.block.SoundType.MUD));
    public static final DeferredItem<BlockItem> GREEN_SLIMY_MUD = ITEMS.registerSimpleBlockItem("green_slimy_mud", GREEN_SLIMY_MUD_BLOCK);
    // TEXTURE_REWORK[masterforge:blue_slimy_mud]: replace the temporary tinted item.
    public static final DeferredBlock<? extends Block> BLUE_SLIMY_MUD_BLOCK = BLOCKS.registerBlock("blue_slimy_mud", community.masterforge.world.SlimyMudBlock::new,
        props -> props.mapColor(MapColor.COLOR_BLUE).strength(.6F).sound(net.minecraft.world.level.block.SoundType.MUD));
    public static final DeferredItem<BlockItem> BLUE_SLIMY_MUD = ITEMS.registerSimpleBlockItem("blue_slimy_mud", BLUE_SLIMY_MUD_BLOCK);
    // TEXTURE_REWORK[masterforge:magma_slimy_mud]: replace the temporary tinted item.
    public static final DeferredBlock<? extends Block> MAGMA_SLIMY_MUD_BLOCK = BLOCKS.registerSimpleBlock("magma_slimy_mud",
        props -> props.mapColor(MapColor.COLOR_ORANGE).strength(.6F).sound(net.minecraft.world.level.block.SoundType.MUD));
    public static final DeferredItem<BlockItem> MAGMA_SLIMY_MUD = ITEMS.registerSimpleBlockItem("magma_slimy_mud", MAGMA_SLIMY_MUD_BLOCK);
    // TEXTURE_REWORK[masterforge:blue_slimeball]: replace the temporary tinted item.
    public static final DeferredItem<Item> BLUE_SLIMEBALL = ITEMS.registerSimpleItem("blue_slimeball");
    // TEXTURE_REWORK[masterforge:magma_slimeball]: replace the temporary tinted item.
    public static final DeferredItem<Item> MAGMA_SLIMEBALL = ITEMS.registerSimpleItem("magma_slimeball");
    // TEXTURE_REWORK[masterforge:congealed_blue_slime]: replace the temporary tinted item.
    public static final DeferredBlock<net.minecraft.world.level.block.SlimeBlock> CONGEALED_BLUE_SLIME_BLOCK =
        slimeGel("congealed_blue_slime", MapColor.COLOR_CYAN);
    public static final DeferredItem<BlockItem> CONGEALED_BLUE_SLIME =
        ITEMS.registerSimpleBlockItem("congealed_blue_slime", CONGEALED_BLUE_SLIME_BLOCK);
    // TEXTURE_REWORK[masterforge:slimy_soil]: revise the provisional island surface.
    public static final DeferredBlock<community.masterforge.world.SlimyTurfBlock> SLIMY_SOIL = slimyTurf("slimy_soil", false);
    public static final DeferredItem<BlockItem> SLIMY_SOIL_ITEM = ITEMS.registerSimpleBlockItem("slimy_soil", SLIMY_SOIL);
    // TEXTURE_REWORK[masterforge:congealed_purple_slime]: refine gel texture.
    public static final DeferredBlock<net.minecraft.world.level.block.SlimeBlock> CONGEALED_PURPLE_SLIME_BLOCK =
        slimeGel("congealed_purple_slime", MapColor.COLOR_PURPLE);
    public static final DeferredItem<BlockItem> CONGEALED_PURPLE_SLIME =
        ITEMS.registerSimpleBlockItem("congealed_purple_slime", CONGEALED_PURPLE_SLIME_BLOCK);
    // TEXTURE_REWORK[masterforge:congealed_magma_slime]: refine warm gel texture.
    public static final DeferredBlock<net.minecraft.world.level.block.SlimeBlock> CONGEALED_MAGMA_SLIME_BLOCK =
        slimeGel("congealed_magma_slime", MapColor.COLOR_ORANGE);
    public static final DeferredItem<BlockItem> CONGEALED_MAGMA_SLIME =
        ITEMS.registerSimpleBlockItem("congealed_magma_slime", CONGEALED_MAGMA_SLIME_BLOCK);
    public static final DeferredBlock<net.minecraft.world.level.block.SlimeBlock> CONGEALED_GREEN_SLIME_BLOCK =
        slimeGel("congealed_green_slime", MapColor.COLOR_LIGHT_GREEN);
    // TEXTURE_REWORK[masterforge:congealed_green_slime]: refine the clumped gel surface.
    private static final DeferredItem<BlockItem> CONGEALED_GREEN_SLIME =
        ITEMS.registerSimpleBlockItem("congealed_green_slime", CONGEALED_GREEN_SLIME_BLOCK);
    public static final DeferredBlock<net.minecraft.world.level.block.SlimeBlock> CONGEALED_BLOOD_SLIME_BLOCK =
        slimeGel("congealed_blood_slime", MapColor.COLOR_RED);
    // TEXTURE_REWORK[masterforge:congealed_blood_slime]: refine the clumped gel surface.
    private static final DeferredItem<BlockItem> CONGEALED_BLOOD_SLIME =
        ITEMS.registerSimpleBlockItem("congealed_blood_slime", CONGEALED_BLOOD_SLIME_BLOCK);
    private static final List<DeferredItem<BlockItem>> FULL_SLIME_BLOCKS = List.of(
        // TEXTURE_REWORK[masterforge:blue_slime_block]: compare the smooth gel with congealed blue slime.
        fullSlimeBlock("blue_slime_block", MapColor.COLOR_CYAN),
        // TEXTURE_REWORK[masterforge:purple_slime_block]: compare the smooth gel with congealed purple slime.
        fullSlimeBlock("purple_slime_block", MapColor.COLOR_PURPLE),
        // TEXTURE_REWORK[masterforge:magma_slime_block]: compare the smooth gel with congealed magma slime.
        fullSlimeBlock("magma_slime_block", MapColor.COLOR_ORANGE),
        // TEXTURE_REWORK[masterforge:blood_slime_block]: compare the smooth gel with congealed blood slime.
        fullSlimeBlock("blood_slime_block", MapColor.COLOR_RED));

    private static DeferredItem<BlockItem> fullSlimeBlock(String id, MapColor color) {
        return ITEMS.registerSimpleBlockItem(id, slimeGel(id, color));
    }

    public static final DeferredItem<ModularArmor> FORGED_HELMET = forgedArmor("forged_helmet", net.minecraft.world.item.equipment.ArmorType.HELMET);
    public static final DeferredItem<ModularArmor> FORGED_CHESTPLATE = forgedArmor("forged_chestplate", net.minecraft.world.item.equipment.ArmorType.CHESTPLATE);
    public static final DeferredItem<ModularArmor> FORGED_LEGGINGS = forgedArmor("forged_leggings", net.minecraft.world.item.equipment.ArmorType.LEGGINGS);
    public static final DeferredItem<ModularArmor> FORGED_BOOTS = forgedArmor("forged_boots", net.minecraft.world.item.equipment.ArmorType.BOOTS);

    private static final List<DeferredItem<ModularArmor.Pattern>> ARMOR_PATTERNS =
        java.util.stream.Stream.of(net.minecraft.world.item.equipment.ArmorType.HELMET,
            net.minecraft.world.item.equipment.ArmorType.CHESTPLATE, net.minecraft.world.item.equipment.ArmorType.LEGGINGS,
            net.minecraft.world.item.equipment.ArmorType.BOOTS)
            .map(type -> ITEMS.registerItem(type.getName() + "_forge_pattern", props -> new ModularArmor.Pattern(props, type)))
            .toList();

    public static ItemStack armorPattern(int index) {
        return ARMOR_PATTERNS.get(index).get().getDefaultInstance();
    }

    private static DeferredItem<ModularArmor> forgedArmor(String id, net.minecraft.world.item.equipment.ArmorType type) {
        return ITEMS.registerItem(id, properties -> new ModularArmor(properties, type));
    }

    private static final List<DeferredItem<? extends Item>> SLIME_GADGETS = List.of(
        // TEXTURE_REWORK[masterforge:slime_sling_green]: refine the green pouch and cords.
        ITEMS.registerItem("slime_sling_green", SlimeGadgets.Sling::new),
        // TEXTURE_REWORK[masterforge:slime_sling_blue]: refine the blue pouch and cords.
        ITEMS.registerItem("slime_sling_blue", SlimeGadgets.Sling::new),
        // TEXTURE_REWORK[masterforge:slime_sling_purple]: refine the purple pouch and cords.
        ITEMS.registerItem("slime_sling_purple", SlimeGadgets.Sling::new),
        // TEXTURE_REWORK[masterforge:slime_sling_magma]: refine the magma pouch and cords.
        ITEMS.registerItem("slime_sling_magma", SlimeGadgets.Sling::new),
        // TEXTURE_REWORK[masterforge:slime_sling_blood]: refine the red pouch and cords.
        ITEMS.registerItem("slime_sling_blood", SlimeGadgets.Sling::new),
        // TEXTURE_REWORK[masterforge:slime_boots_green]: refine the green icon and armor layer.
        ITEMS.registerItem("slime_boots_green", props -> new SlimeGadgets.Boots(props, "green")),
        // TEXTURE_REWORK[masterforge:slime_boots_blue]: refine the blue icon and armor layer.
        ITEMS.registerItem("slime_boots_blue", props -> new SlimeGadgets.Boots(props, "blue")),
        // TEXTURE_REWORK[masterforge:slime_boots_purple]: refine the purple icon and armor layer.
        ITEMS.registerItem("slime_boots_purple", props -> new SlimeGadgets.Boots(props, "purple")),
        // TEXTURE_REWORK[masterforge:slime_boots_magma]: refine the magma icon and armor layer.
        ITEMS.registerItem("slime_boots_magma", props -> new SlimeGadgets.Boots(props, "magma")),
        // TEXTURE_REWORK[masterforge:slime_boots_blood]: refine the red icon and armor layer.
        ITEMS.registerItem("slime_boots_blood", props -> new SlimeGadgets.Boots(props, "blood")));
    // TEXTURE_REWORK[masterforge:magma_slimy_soil]: replace the island surface.
    public static final DeferredBlock<community.masterforge.world.SlimyTurfBlock> MAGMA_SLIMY_SOIL = slimyTurf("magma_slimy_soil", true);
    public static final DeferredItem<BlockItem> MAGMA_SLIMY_SOIL_ITEM = ITEMS.registerSimpleBlockItem("magma_slimy_soil", MAGMA_SLIMY_SOIL);
    // TEXTURE_REWORK[masterforge:slimy_dirt]: refine the bare blue soil.
    public static final DeferredBlock<Block> SLIMY_DIRT = BLOCKS.registerSimpleBlock("slimy_dirt",
        properties -> properties.mapColor(MapColor.COLOR_CYAN).strength(.5F).sound(net.minecraft.world.level.block.SoundType.GRAVEL));
    public static final DeferredItem<BlockItem> SLIMY_DIRT_ITEM = ITEMS.registerSimpleBlockItem("slimy_dirt", SLIMY_DIRT);
    // TEXTURE_REWORK[masterforge:magma_slimy_dirt]: refine the bare magma soil.
    public static final DeferredBlock<Block> MAGMA_SLIMY_DIRT = BLOCKS.registerSimpleBlock("magma_slimy_dirt",
        properties -> properties.mapColor(MapColor.COLOR_ORANGE).strength(.5F).sound(net.minecraft.world.level.block.SoundType.GRAVEL));
    public static final DeferredItem<BlockItem> MAGMA_SLIMY_DIRT_ITEM = ITEMS.registerSimpleBlockItem("magma_slimy_dirt", MAGMA_SLIMY_DIRT);

    private static DeferredBlock<community.masterforge.world.SlimyTurfBlock> slimyTurf(String id, boolean magma) {
        return BLOCKS.registerBlock(id, properties -> new community.masterforge.world.SlimyTurfBlock(properties, magma),
            properties -> properties.mapColor(magma ? MapColor.COLOR_ORANGE : MapColor.COLOR_CYAN).strength(.5F).randomTicks()
                .sound(net.minecraft.world.level.block.SoundType.GRASS));
    }

    // TEXTURE_REWORK[masterforge:purple_slime_foliage]: revise leaves and fruit sprites.
    public static final DeferredBlock<net.minecraft.world.level.block.LeavesBlock> PURPLE_SLIME_FOLIAGE = slimeLeaves("purple_slime_foliage", MapColor.COLOR_PURPLE);
    public static final DeferredItem<BlockItem> PURPLE_SLIME_FOLIAGE_ITEM = ITEMS.registerSimpleBlockItem("purple_slime_foliage", PURPLE_SLIME_FOLIAGE);
    // TEXTURE_REWORK[masterforge:blue_slime_foliage]: revise the temporary foliage art.
    public static final DeferredBlock<net.minecraft.world.level.block.LeavesBlock> BLUE_SLIME_FOLIAGE = slimeLeaves("blue_slime_foliage", MapColor.COLOR_CYAN);
    public static final DeferredItem<BlockItem> BLUE_SLIME_FOLIAGE_ITEM = ITEMS.registerSimpleBlockItem("blue_slime_foliage", BLUE_SLIME_FOLIAGE);
    // TEXTURE_REWORK[masterforge:orange_slime_foliage]: revise the temporary foliage art.
    public static final DeferredBlock<net.minecraft.world.level.block.LeavesBlock> ORANGE_SLIME_FOLIAGE = slimeLeaves("orange_slime_foliage", MapColor.COLOR_ORANGE);
    public static final DeferredItem<BlockItem> ORANGE_SLIME_FOLIAGE_ITEM = ITEMS.registerSimpleBlockItem("orange_slime_foliage", ORANGE_SLIME_FOLIAGE);
    // TEXTURE_REWORK[masterforge:blue_slime_sapling]: replace the preliminary stem and tips.
    public static final DeferredBlock<community.masterforge.world.SlimeSaplingBlock> BLUE_SLIME_SAPLING = slimeSapling(
        "blue_slime_sapling", community.masterforge.world.SlimeTreeFeature.Kind.BLUE);
    public static final DeferredItem<BlockItem> BLUE_SLIME_SAPLING_ITEM = ITEMS.registerSimpleBlockItem("blue_slime_sapling", BLUE_SLIME_SAPLING);
    // TEXTURE_REWORK[masterforge:purple_slime_sapling]: replace the preliminary stem and tips.
    public static final DeferredBlock<community.masterforge.world.SlimeSaplingBlock> PURPLE_SLIME_SAPLING = slimeSapling(
        "purple_slime_sapling", community.masterforge.world.SlimeTreeFeature.Kind.PURPLE);
    public static final DeferredItem<BlockItem> PURPLE_SLIME_SAPLING_ITEM = ITEMS.registerSimpleBlockItem("purple_slime_sapling", PURPLE_SLIME_SAPLING);
    // TEXTURE_REWORK[masterforge:magma_slime_sapling]: replace the preliminary stem and tips.
    public static final DeferredBlock<community.masterforge.world.SlimeSaplingBlock> MAGMA_SLIME_SAPLING = slimeSapling(
        "magma_slime_sapling", community.masterforge.world.SlimeTreeFeature.Kind.MAGMA);
    public static final DeferredItem<BlockItem> MAGMA_SLIME_SAPLING_ITEM = ITEMS.registerSimpleBlockItem("magma_slime_sapling", MAGMA_SLIME_SAPLING);

    // TEXTURE_REWORK[masterforge:blue_slime_liquid]: revise pale-blue pool surface.
    public static final DeferredBlock<net.minecraft.world.level.block.LiquidBlock> BLUE_SLIME_LIQUID = slimeLiquid(
        "blue_slime_liquid", community.masterforge.smeltery.Metal.BLUE_SLIME, MapColor.COLOR_CYAN);
    // TEXTURE_REWORK[masterforge:purple_slime_liquid]: revise purple pool surface.
    public static final DeferredBlock<net.minecraft.world.level.block.LiquidBlock> PURPLE_SLIME_LIQUID = slimeLiquid(
        "purple_slime_liquid", community.masterforge.smeltery.Metal.PURPLE_SLIME, MapColor.COLOR_PURPLE);
    // TEXTURE_REWORK[masterforge:blue_slime_bucket]: refine the provisional bucket icon.
    public static final DeferredItem<net.minecraft.world.item.BucketItem> BLUE_SLIME_BUCKET = slimeBucket(
        "blue_slime_bucket", community.masterforge.smeltery.Metal.BLUE_SLIME);
    // TEXTURE_REWORK[masterforge:purple_slime_bucket]: refine the provisional bucket icon.
    public static final DeferredItem<net.minecraft.world.item.BucketItem> PURPLE_SLIME_BUCKET = slimeBucket(
        "purple_slime_bucket", community.masterforge.smeltery.Metal.PURPLE_SLIME);

    private static DeferredBlock<net.minecraft.world.level.block.LiquidBlock> slimeLiquid(String id,
            community.masterforge.smeltery.Metal material, MapColor color) {
        return BLOCKS.registerBlock(id, properties -> new net.minecraft.world.level.block.LiquidBlock(
            (net.minecraft.world.level.material.FlowingFluid)community.masterforge.smeltery.MoltenFluids.source(material), properties),
            properties -> properties.mapColor(color).replaceable().noCollision().strength(100F).noLootTable().liquid()
                .pushReaction(net.minecraft.world.level.material.PushReaction.POPPED).sound(net.minecraft.world.level.block.SoundType.EMPTY));
    }

    private static DeferredItem<net.minecraft.world.item.BucketItem> slimeBucket(String id, community.masterforge.smeltery.Metal fluid) {
        return ITEMS.registerItem(id, properties -> new net.minecraft.world.item.BucketItem(
            community.masterforge.smeltery.MoltenFluids.source(fluid), properties.stacksTo(1).craftRemainder(net.minecraft.world.item.Items.BUCKET)));
    }

    private static DeferredBlock<net.minecraft.world.level.block.SlimeBlock> slimeGel(String id, MapColor color) {
        return BLOCKS.registerBlock(id, net.minecraft.world.level.block.SlimeBlock::new,
            properties -> properties.mapColor(color).strength(.5F).friction(.8F).bounceRestitution(1F)
                .sound(net.minecraft.world.level.block.SoundType.SLIME_BLOCK));
    }

    private static DeferredBlock<net.minecraft.world.level.block.LeavesBlock> slimeLeaves(String id, MapColor color) {
        return BLOCKS.registerBlock(id, properties -> new net.minecraft.world.level.block.LeavesBlock(
            net.minecraft.world.level.block.sounds.AmbientLeavesBlockSoundPlayer.noAmbientSound(), properties),
            properties -> properties.mapColor(color).strength(.25F).noOcclusion().randomTicks()
                .sound(net.minecraft.world.level.block.SoundType.GRASS));
    }

    private static DeferredBlock<community.masterforge.world.SlimeSaplingBlock> slimeSapling(String id,
            community.masterforge.world.SlimeTreeFeature.Kind kind) {
        return BLOCKS.registerBlock(id, properties -> new community.masterforge.world.SlimeSaplingBlock(properties, kind),
            properties -> properties.noCollision().strength(0F).randomTicks().sound(net.minecraft.world.level.block.SoundType.GRASS));
    }

    // TEXTURE_REWORK[masterforge:blue_slime_grass]: review the foliage palette with the other island plants.
    public static final DeferredBlock<community.masterforge.world.SlimyPlantBlock> BLUE_SLIME_GRASS =
        slimyPlant("blue_slime_grass", MapColor.COLOR_CYAN);
    public static final DeferredItem<BlockItem> BLUE_SLIME_GRASS_ITEM = ITEMS.registerSimpleBlockItem("blue_slime_grass", BLUE_SLIME_GRASS);
    // TEXTURE_REWORK[masterforge:blue_slime_fern]: review the foliage palette with the other island plants.
    public static final DeferredBlock<community.masterforge.world.SlimyPlantBlock> BLUE_SLIME_FERN =
        slimyPlant("blue_slime_fern", MapColor.COLOR_CYAN);
    public static final DeferredItem<BlockItem> BLUE_SLIME_FERN_ITEM = ITEMS.registerSimpleBlockItem("blue_slime_fern", BLUE_SLIME_FERN);
    // TEXTURE_REWORK[masterforge:purple_slime_grass]: review the foliage palette with the other island plants.
    public static final DeferredBlock<community.masterforge.world.SlimyPlantBlock> PURPLE_SLIME_GRASS =
        slimyPlant("purple_slime_grass", MapColor.COLOR_PURPLE);
    public static final DeferredItem<BlockItem> PURPLE_SLIME_GRASS_ITEM = ITEMS.registerSimpleBlockItem("purple_slime_grass", PURPLE_SLIME_GRASS);
    // TEXTURE_REWORK[masterforge:purple_slime_fern]: review the foliage palette with the other island plants.
    public static final DeferredBlock<community.masterforge.world.SlimyPlantBlock> PURPLE_SLIME_FERN =
        slimyPlant("purple_slime_fern", MapColor.COLOR_PURPLE);
    public static final DeferredItem<BlockItem> PURPLE_SLIME_FERN_ITEM = ITEMS.registerSimpleBlockItem("purple_slime_fern", PURPLE_SLIME_FERN);
    // TEXTURE_REWORK[masterforge:orange_slime_grass]: review the foliage palette with the other island plants.
    public static final DeferredBlock<community.masterforge.world.SlimyPlantBlock> ORANGE_SLIME_GRASS =
        slimyPlant("orange_slime_grass", MapColor.COLOR_ORANGE);
    public static final DeferredItem<BlockItem> ORANGE_SLIME_GRASS_ITEM = ITEMS.registerSimpleBlockItem("orange_slime_grass", ORANGE_SLIME_GRASS);
    // TEXTURE_REWORK[masterforge:orange_slime_fern]: review the foliage palette with the other island plants.
    public static final DeferredBlock<community.masterforge.world.SlimyPlantBlock> ORANGE_SLIME_FERN =
        slimyPlant("orange_slime_fern", MapColor.COLOR_ORANGE);
    public static final DeferredItem<BlockItem> ORANGE_SLIME_FERN_ITEM = ITEMS.registerSimpleBlockItem("orange_slime_fern", ORANGE_SLIME_FERN);

    private static DeferredBlock<community.masterforge.world.SlimyPlantBlock> slimyPlant(String id, MapColor color) {
        return BLOCKS.registerBlock(id, community.masterforge.world.SlimyPlantBlock::new,
            properties -> properties.mapColor(color).noCollision().replaceable().instabreak()
                .sound(net.minecraft.world.level.block.SoundType.GRASS)
                .pushReaction(net.minecraft.world.level.material.PushReaction.POPPED));
    }

    // TEXTURE_REWORK[masterforge:blue_slime_vine]: refine the hanging vine texture.
    public static final DeferredBlock<community.masterforge.world.SlimeVineBlock> BLUE_SLIME_VINE =
        BLOCKS.registerBlock("blue_slime_vine", community.masterforge.world.SlimeVineBlock::new,
            properties -> properties.mapColor(MapColor.COLOR_CYAN).strength(.2F).noCollision().replaceable()
                .randomTicks().sound(net.minecraft.world.level.block.SoundType.VINE));
    public static final DeferredItem<BlockItem> BLUE_SLIME_VINE_ITEM = ITEMS.registerSimpleBlockItem("blue_slime_vine", BLUE_SLIME_VINE);
    // TEXTURE_REWORK[masterforge:purple_slime_vine]: refine the hanging vine texture.
    public static final DeferredBlock<community.masterforge.world.SlimeVineBlock> PURPLE_SLIME_VINE =
        BLOCKS.registerBlock("purple_slime_vine", community.masterforge.world.SlimeVineBlock::new,
            properties -> properties.mapColor(MapColor.COLOR_PURPLE).strength(.2F).noCollision().replaceable()
                .randomTicks().sound(net.minecraft.world.level.block.SoundType.VINE));
    public static final DeferredItem<BlockItem> PURPLE_SLIME_VINE_ITEM = ITEMS.registerSimpleBlockItem("purple_slime_vine", PURPLE_SLIME_VINE);
    // TEXTURE_REWORK[masterforge:expander_width]: replace temporary piston art.
    public static final DeferredItem<Item> EXPANDER_WIDTH = ITEMS.registerSimpleItem("expander_width");
    // TEXTURE_REWORK[masterforge:expander_height]: replace temporary piston art.
    public static final DeferredItem<Item> EXPANDER_HEIGHT = ITEMS.registerSimpleItem("expander_height");
    // TEXTURE_REWORK[masterforge:creative_modifier]: replace the temporary palette icon.
    public static final DeferredItem<Item> CREATIVE_MODIFIER = ITEMS.registerSimpleItem("creative_modifier");
    public static final DeferredItem<Item> BLASTING_CHARGE = ITEMS.registerSimpleItem("blasting_charge");
    public static final Supplier<DataComponentType<Integer>> SHOT_WEAR = COMPONENTS.register("shot_wear",
        () -> DataComponentType.<Integer>builder().persistent(net.minecraft.util.ExtraCodecs.NON_NEGATIVE_INT)
            .networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final Supplier<DataComponentType<Material>> PACK_PART_MATERIAL = COMPONENTS.register("pack_part_material",
        () -> DataComponentType.<Material>builder().persistent(Material.CODEC)
            .networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(Material.CODEC)).build());

    public static final Supplier<DataComponentType<Material>> BOLT_SHAFT = COMPONENTS.register("bolt_shaft",
        () -> DataComponentType.<Material>builder().persistent(Material.CODEC)
            .networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(Material.CODEC)).build());

    public static final Supplier<DataComponentType<Material>> FORTIFIED_MATERIAL = COMPONENTS.register("fortified_material",
        () -> DataComponentType.<Material>builder().persistent(Material.CODEC)
            .networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(Material.CODEC)).build());
    public static final Supplier<DataComponentType<community.masterforge.tool.Embossment>> EMBOSSMENT = COMPONENTS.register("embossment",
        () -> DataComponentType.<community.masterforge.tool.Embossment>builder().persistent(community.masterforge.tool.Embossment.CODEC)
            .networkSynchronized(ByteBufCodecs.fromCodec(community.masterforge.tool.Embossment.CODEC)).build());
    public static final Supplier<DataComponentType<ToolModifiers>> MODIFIERS = COMPONENTS.register("modifiers",
        () -> DataComponentType.<ToolModifiers>builder().persistent(ToolModifiers.CODEC)
            .networkSynchronized(ByteBufCodecs.fromCodec(ToolModifiers.CODEC)).build());
    // TEXTURE_REWORK[masterforge:reinforcement]: revise the obsidian reinforcement plate sprite.
    public static final DeferredItem<Item> REINFORCEMENT = ITEMS.registerSimpleItem("reinforcement");
    // TEXTURE_REWORK[masterforge:necrotic_bone]: revise the withered bone sprite.
    public static final DeferredItem<Item> NECROTIC_BONE = ITEMS.registerSimpleItem("necrotic_bone");
    // TEXTURE_REWORK[masterforge:silky_cloth]: revise the silk wrapping sprite.
    public static final DeferredItem<Item> SILKY_CLOTH = ITEMS.registerSimpleItem("silky_cloth");
    // TEXTURE_REWORK[masterforge:silky_jewel]: revise the silk-wrapped emerald sprite.
    public static final DeferredItem<Item> SILKY_JEWEL = ITEMS.registerSimpleItem("silky_jewel");
    public static final Supplier<DataComponentType<community.masterforge.tool.AlienGrowth>> ALIEN_GROWTH =
        COMPONENTS.register("alien_growth", () -> DataComponentType.<community.masterforge.tool.AlienGrowth>builder()
            .persistent(community.masterforge.tool.AlienGrowth.CODEC).build());
    public static final Supplier<DataComponentType<Integer>> OVERSLIME = COMPONENTS.register("overslime",
        () -> DataComponentType.<Integer>builder().persistent(com.mojang.serialization.Codec.intRange(0, ToolComposition.MAX_OVERSLIME))
            .networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final Supplier<DataComponentType<Boolean>> ARMOR_VISION = COMPONENTS.register("armor_vision",
        () -> DataComponentType.<Boolean>builder().persistent(com.mojang.serialization.Codec.BOOL)
            .networkSynchronized(ByteBufCodecs.BOOL).build());
    public static final Supplier<DataComponentType<Boolean>> BROKEN = COMPONENTS.register("broken",
        () -> DataComponentType.<Boolean>builder().persistent(com.mojang.serialization.Codec.BOOL)
            .networkSynchronized(ByteBufCodecs.BOOL).build());
    public static final Supplier<DataComponentType<java.util.List<net.neoforged.neoforge.fluids.FluidStack>>> STORED_TANK_FLUIDS =
        COMPONENTS.register("stored_tank_fluids", () -> DataComponentType.<java.util.List<net.neoforged.neoforge.fluids.FluidStack>>builder()
            .persistent(net.neoforged.neoforge.fluids.FluidStack.OPTIONAL_CODEC.listOf(0, TinkerTankMenu.FLUID_SLOTS))
            .networkSynchronized(net.neoforged.neoforge.fluids.FluidStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list(TinkerTankMenu.FLUID_SLOTS))).build());
    public static final Supplier<DataComponentType<Integer>> STORED_LAVA = COMPONENTS.register("stored_lava",
        () -> DataComponentType.<Integer>builder()
            .persistent(com.mojang.serialization.Codec.intRange(0, SearedTankEntity.CAPACITY))
            .networkSynchronized(ByteBufCodecs.VAR_INT).build());
    // TEXTURE_REWORK[masterforge:ball_of_moss]: revise the raw moss wrapping.
    public static final DeferredItem<community.masterforge.tool.MendingMoss> BALL_OF_MOSS = ITEMS.registerItem("ball_of_moss",
        community.masterforge.tool.MendingMoss::new);
    // TEXTURE_REWORK[masterforge:mending_moss]: revise the experience-infused moss sprite.
    public static final DeferredItem<Item> MENDING_MOSS = ITEMS.registerSimpleItem("mending_moss");
    public static final Supplier<DataComponentType<Integer>> MOSS_XP = COMPONENTS.register("moss_xp",
        () -> DataComponentType.<Integer>builder().persistent(com.mojang.serialization.Codec.intRange(0, 900))
            .networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final Supplier<DataComponentType<Long>> MOSS_LAST_REPAIR = COMPONENTS.register("moss_last_repair",
        () -> DataComponentType.<Long>builder().persistent(com.mojang.serialization.Codec.LONG)
            .networkSynchronized(ByteBufCodecs.VAR_LONG).build());
    public static final Supplier<DataComponentType<Boolean>> SPONGE_SILK_TOUCH = COMPONENTS.register("sponge_silk_touch",
        () -> DataComponentType.<Boolean>builder().persistent(com.mojang.serialization.Codec.BOOL)
            .networkSynchronized(ByteBufCodecs.BOOL).build());
    public static final Supplier<RecipeSerializer<RepairRecipe>> REPAIR = SERIALIZERS.register("repair",
        () -> new RecipeSerializer<>(MapCodec.unit(RepairRecipe::new), RepairRecipe.STREAM_CODEC));
    // TEXTURE_REWORK[masterforge:pickaxe]: replace provisional artwork; preserve registry ID.
    public static final DeferredItem<ModularTool> PICKAXE = ITEMS.registerItem("pickaxe",
        properties -> new ModularTool(properties.pickaxe(ToolMaterial.WOOD, 1F, -2.8F), ToolType.PICKAXE));
    // TEXTURE_REWORK[masterforge:axe]: replace provisional layered hatchet artwork.
    public static final DeferredItem<ModularTool> AXE = ITEMS.registerItem("axe",
        properties -> new ModularTool(properties.axe(ToolMaterial.WOOD, 6F, -3.2F), ToolType.AXE));
    // TEXTURE_REWORK[masterforge:shovel]: replace provisional layered shovel artwork.
    public static final DeferredItem<ModularTool> SHOVEL = ITEMS.registerItem("shovel",
        properties -> new ModularTool(properties.shovel(ToolMaterial.WOOD, 1.5F, -3F), ToolType.SHOVEL));
    // TEXTURE_REWORK[masterforge:broadsword]: replace provisional layered sword artwork.
    public static final DeferredItem<ModularTool> BROADSWORD = ITEMS.registerItem("broadsword",
        properties -> new ModularTool(properties.sword(ToolMaterial.WOOD, 3F, -2.4F), ToolType.BROADSWORD));
    // TEXTURE_REWORK[masterforge:wood_shovel_head]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:wood_sword_blade]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:wood_wide_guard]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:stone_shovel_head]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:stone_sword_blade]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:stone_wide_guard]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:iron_shovel_head]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:iron_sword_blade]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:iron_wide_guard]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:flint_shovel_head]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:flint_sword_blade]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:flint_wide_guard]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:bone_shovel_head]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:bone_sword_blade]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:bone_wide_guard]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:wood_axe_head]: replace provisional tinted axe head.
    // TEXTURE_REWORK[masterforge:stone_axe_head]: replace provisional tinted axe head.
    // TEXTURE_REWORK[masterforge:iron_axe_head]: replace provisional tinted axe head.
    // TEXTURE_REWORK[masterforge:flint_axe_head]: replace provisional tinted axe head.
    // TEXTURE_REWORK[masterforge:bone_axe_head]: replace provisional tinted axe head.
    // TEXTURE_REWORK[masterforge:wood_head]: replace tinted prototype part artwork.
    // TEXTURE_REWORK[masterforge:wood_handle]: replace tinted prototype part artwork.
    // TEXTURE_REWORK[masterforge:wood_binding]: replace tinted prototype part artwork.
    // TEXTURE_REWORK[masterforge:stone_head]: replace tinted prototype part artwork.
    // TEXTURE_REWORK[masterforge:stone_handle]: replace tinted prototype part artwork.
    // TEXTURE_REWORK[masterforge:stone_binding]: replace tinted prototype part artwork.
    // TEXTURE_REWORK[masterforge:iron_head]: replace tinted prototype part artwork.
    // TEXTURE_REWORK[masterforge:iron_handle]: replace tinted prototype part artwork.
    // TEXTURE_REWORK[masterforge:iron_binding]: replace tinted prototype part artwork.
    // TEXTURE_REWORK[masterforge:flint_head]: replace tinted prototype artwork.
    // TEXTURE_REWORK[masterforge:flint_handle]: replace tinted prototype artwork.
    // TEXTURE_REWORK[masterforge:flint_binding]: replace tinted prototype artwork.
    // TEXTURE_REWORK[masterforge:bone_head]: replace tinted prototype artwork.
    // TEXTURE_REWORK[masterforge:bone_handle]: replace tinted prototype artwork.
    // TEXTURE_REWORK[masterforge:bone_binding]: replace tinted prototype artwork.
    // TEXTURE_REWORK[masterforge:cactus_head]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:cactus_handle]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:cactus_binding]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:cactus_axe_head]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:cactus_shovel_head]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:cactus_sword_blade]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:cactus_wide_guard]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:paper_head]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:paper_handle]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:paper_binding]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:paper_axe_head]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:paper_shovel_head]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:paper_sword_blade]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:paper_wide_guard]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:sponge_head]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:sponge_handle]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:sponge_binding]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:sponge_axe_head]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:sponge_shovel_head]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:sponge_sword_blade]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:sponge_wide_guard]: replace provisional tinted part artwork.
    // TEXTURE_REWORK[masterforge:wood_sharpening_kit]: replace provisional repair kit sprite.
    // TEXTURE_REWORK[masterforge:stone_sharpening_kit]: replace provisional repair kit sprite.
    // TEXTURE_REWORK[masterforge:flint_sharpening_kit]: replace provisional repair kit sprite.
    // TEXTURE_REWORK[masterforge:bone_sharpening_kit]: replace provisional repair kit sprite.
    // TEXTURE_REWORK[masterforge:iron_sharpening_kit]: replace provisional repair kit sprite.
    // TEXTURE_REWORK[masterforge:cactus_sharpening_kit]: replace provisional repair kit sprite.
    // TEXTURE_REWORK[masterforge:paper_sharpening_kit]: replace provisional repair kit sprite.
    // TEXTURE_REWORK[masterforge:sponge_sharpening_kit]: replace provisional repair kit sprite.
    private static final List<DeferredItem<ToolPartItem>> PARTS = new ArrayList<>();
    // TEXTURE_REWORK[masterforge:head_pattern]: replace the silhouette for this stencil.
    // TEXTURE_REWORK[masterforge:handle_pattern]: replace the silhouette for this stencil.
    // TEXTURE_REWORK[masterforge:binding_pattern]: replace the silhouette for this stencil.
    // TEXTURE_REWORK[masterforge:axe_head_pattern]: replace the silhouette for this stencil.
    // TEXTURE_REWORK[masterforge:shovel_head_pattern]: replace the silhouette for this stencil.
    // TEXTURE_REWORK[masterforge:sword_blade_pattern]: replace the silhouette for this stencil.
    // TEXTURE_REWORK[masterforge:wide_guard_pattern]: replace the silhouette for this stencil.
    // TEXTURE_REWORK[masterforge:sharpening_kit_pattern]: replace repair kit stencil silhouette.
    private static final EnumMap<ToolPartItem.Kind, DeferredItem<PatternItem>> PATTERNS =
        new EnumMap<>(ToolPartItem.Kind.class);
    // TEXTURE_REWORK[masterforge:head_cast]: replace provisional gold cast silhouette.
    // TEXTURE_REWORK[masterforge:handle_cast]: replace provisional gold cast silhouette.
    // TEXTURE_REWORK[masterforge:binding_cast]: replace provisional gold cast silhouette.
    // TEXTURE_REWORK[masterforge:axe_head_cast]: replace provisional gold cast silhouette.
    // TEXTURE_REWORK[masterforge:shovel_head_cast]: replace provisional gold cast silhouette.
    // TEXTURE_REWORK[masterforge:sword_blade_cast]: replace provisional gold cast silhouette.
    // TEXTURE_REWORK[masterforge:wide_guard_cast]: replace provisional gold cast silhouette.
    // TEXTURE_REWORK[masterforge:sharpening_kit_cast]: replace provisional gold cast silhouette.
    // TEXTURE_REWORK[masterforge:ingot_cast]: revise the gold ingot mold sprite.
    public static final DeferredItem<Item> INGOT_CAST = ITEMS.registerItem("ingot_cast", properties -> new Item(properties.stacksTo(1)));
    // TEXTURE_REWORK[masterforge:gem_cast]: review the gem recess alongside ingot molds.
    public static final DeferredItem<Item> BLANK_GOLD_CAST = ITEMS.registerSimpleItem("blank_gold_cast");
    public static final DeferredItem<Item> BLAZE_HEAD = ITEMS.registerSimpleItem("blaze_head");
    public static final DeferredItem<Item> GEM_CAST = ITEMS.registerItem("gem_cast", properties -> new Item(properties.stacksTo(1)));
    // TEXTURE_REWORK[masterforge:copper_head]: revise copper pickaxe head.
    // TEXTURE_REWORK[masterforge:copper_handle]: revise copper handle.
    // TEXTURE_REWORK[masterforge:copper_binding]: revise copper binding.
    // TEXTURE_REWORK[masterforge:copper_axe_head]: revise copper axe head.
    // TEXTURE_REWORK[masterforge:copper_shovel_head]: revise copper shovel head.
    // TEXTURE_REWORK[masterforge:copper_sword_blade]: revise copper sword blade.
    // TEXTURE_REWORK[masterforge:copper_wide_guard]: revise copper wide guard.
    // TEXTURE_REWORK[masterforge:copper_sharpening_kit]: revise copper sharpening kit.
    // TEXTURE_REWORK[masterforge:bronze_head]: revise bronze pickaxe head.
    // TEXTURE_REWORK[masterforge:bronze_handle]: revise bronze handle.
    // TEXTURE_REWORK[masterforge:bronze_binding]: revise bronze binding.
    // TEXTURE_REWORK[masterforge:bronze_axe_head]: revise bronze axe head.
    // TEXTURE_REWORK[masterforge:bronze_shovel_head]: revise bronze shovel head.
    // TEXTURE_REWORK[masterforge:bronze_sword_blade]: revise bronze sword blade.
    // TEXTURE_REWORK[masterforge:bronze_wide_guard]: revise bronze wide guard.
    // TEXTURE_REWORK[masterforge:bronze_sharpening_kit]: revise bronze sharpening kit.
    // TEXTURE_REWORK[masterforge:obsidian_head]: revise this tinted tool part.
    // TEXTURE_REWORK[masterforge:obsidian_handle]: revise this tinted tool part.
    // TEXTURE_REWORK[masterforge:obsidian_binding]: revise this tinted tool part.
    // TEXTURE_REWORK[masterforge:obsidian_axe_head]: revise this tinted tool part.
    // TEXTURE_REWORK[masterforge:obsidian_shovel_head]: revise this tinted tool part.
    // TEXTURE_REWORK[masterforge:obsidian_sword_blade]: revise this tinted tool part.
    // TEXTURE_REWORK[masterforge:obsidian_wide_guard]: revise this tinted tool part.
    // TEXTURE_REWORK[masterforge:obsidian_sharpening_kit]: revise this tinted tool part.
    // TEXTURE_REWORK[masterforge:prismarine_head]: revise this tinted tool part.
    // TEXTURE_REWORK[masterforge:prismarine_handle]: revise this tinted tool part.
    // TEXTURE_REWORK[masterforge:prismarine_binding]: revise this tinted tool part.
    // TEXTURE_REWORK[masterforge:prismarine_axe_head]: revise this tinted tool part.
    // TEXTURE_REWORK[masterforge:prismarine_shovel_head]: revise this tinted tool part.
    // TEXTURE_REWORK[masterforge:prismarine_sword_blade]: revise this tinted tool part.
    // TEXTURE_REWORK[masterforge:prismarine_wide_guard]: revise this tinted tool part.
    // TEXTURE_REWORK[masterforge:prismarine_sharpening_kit]: revise this tinted tool part.
    // TEXTURE_REWORK[masterforge:netherrack_head]: revise this tinted tool part.
    // TEXTURE_REWORK[masterforge:netherrack_handle]: revise this tinted tool part.
    // TEXTURE_REWORK[masterforge:netherrack_binding]: revise this tinted tool part.
    // TEXTURE_REWORK[masterforge:netherrack_axe_head]: revise this tinted tool part.
    // TEXTURE_REWORK[masterforge:netherrack_shovel_head]: revise this tinted tool part.
    // TEXTURE_REWORK[masterforge:netherrack_sword_blade]: revise this tinted tool part.
    // TEXTURE_REWORK[masterforge:netherrack_wide_guard]: revise this tinted tool part.
    // TEXTURE_REWORK[masterforge:netherrack_sharpening_kit]: revise this tinted tool part.
    // TEXTURE_REWORK[masterforge:firewood_head]: revise the firewood tool-part sprite.
    // TEXTURE_REWORK[masterforge:firewood_handle]: revise the firewood tool-part sprite.
    // TEXTURE_REWORK[masterforge:firewood_binding]: revise the firewood tool-part sprite.
    // TEXTURE_REWORK[masterforge:firewood_axe_head]: revise the firewood tool-part sprite.
    // TEXTURE_REWORK[masterforge:firewood_shovel_head]: revise the firewood tool-part sprite.
    // TEXTURE_REWORK[masterforge:firewood_sword_blade]: revise the firewood tool-part sprite.
    // TEXTURE_REWORK[masterforge:firewood_wide_guard]: revise the firewood tool-part sprite.
    // TEXTURE_REWORK[masterforge:firewood_sharpening_kit]: revise the firewood tool-part sprite.
    // TEXTURE_REWORK[masterforge:hammer_head_pattern]: revise the template silhouette.
    // TEXTURE_REWORK[masterforge:hammer_head_cast]: revise the cast silhouette.
    // TEXTURE_REWORK[masterforge:bone_hammer_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:bronze_hammer_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:cactus_hammer_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:copper_hammer_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:firewood_hammer_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:flint_hammer_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:iron_hammer_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:netherrack_hammer_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:obsidian_hammer_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:paper_hammer_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:prismarine_hammer_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:sponge_hammer_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:stone_hammer_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:wood_hammer_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:tough_tool_rod_pattern]: revise the template silhouette.
    // TEXTURE_REWORK[masterforge:tough_tool_rod_cast]: revise the cast silhouette.
    // TEXTURE_REWORK[masterforge:bone_tough_tool_rod]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:bronze_tough_tool_rod]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:cactus_tough_tool_rod]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:copper_tough_tool_rod]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:firewood_tough_tool_rod]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:flint_tough_tool_rod]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:iron_tough_tool_rod]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:netherrack_tough_tool_rod]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:obsidian_tough_tool_rod]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:paper_tough_tool_rod]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:prismarine_tough_tool_rod]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:sponge_tough_tool_rod]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:stone_tough_tool_rod]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:wood_tough_tool_rod]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:large_plate_pattern]: revise the template silhouette.
    // TEXTURE_REWORK[masterforge:large_plate_cast]: revise the cast silhouette.
    // TEXTURE_REWORK[masterforge:bone_large_plate]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:bronze_large_plate]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:cactus_large_plate]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:copper_large_plate]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:firewood_large_plate]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:flint_large_plate]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:iron_large_plate]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:netherrack_large_plate]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:obsidian_large_plate]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:paper_large_plate]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:prismarine_large_plate]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:sponge_large_plate]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:stone_large_plate]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:wood_large_plate]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:excavator_head_pattern]: revise the template silhouette.
    // TEXTURE_REWORK[masterforge:excavator_head_cast]: revise the cast silhouette.
    // TEXTURE_REWORK[masterforge:bone_excavator_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:bronze_excavator_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:cactus_excavator_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:copper_excavator_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:firewood_excavator_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:flint_excavator_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:iron_excavator_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:netherrack_excavator_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:obsidian_excavator_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:paper_excavator_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:prismarine_excavator_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:sponge_excavator_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:stone_excavator_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:wood_excavator_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:tough_binding_pattern]: revise the template silhouette.
    // TEXTURE_REWORK[masterforge:tough_binding_cast]: revise the cast silhouette.
    // TEXTURE_REWORK[masterforge:bone_tough_binding]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:bronze_tough_binding]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:cactus_tough_binding]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:copper_tough_binding]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:firewood_tough_binding]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:flint_tough_binding]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:iron_tough_binding]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:netherrack_tough_binding]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:obsidian_tough_binding]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:paper_tough_binding]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:prismarine_tough_binding]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:sponge_tough_binding]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:stone_tough_binding]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:wood_tough_binding]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:broad_axe_head_pattern]: revise the template silhouette.
    // TEXTURE_REWORK[masterforge:broad_axe_head_cast]: revise the cast silhouette.
    // TEXTURE_REWORK[masterforge:bone_broad_axe_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:bronze_broad_axe_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:cactus_broad_axe_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:copper_broad_axe_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:firewood_broad_axe_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:flint_broad_axe_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:iron_broad_axe_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:netherrack_broad_axe_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:obsidian_broad_axe_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:paper_broad_axe_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:prismarine_broad_axe_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:sponge_broad_axe_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:stone_broad_axe_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:wood_broad_axe_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:large_sword_blade_pattern]: revise the template silhouette.
    // TEXTURE_REWORK[masterforge:large_sword_blade_cast]: revise the cast silhouette.
    // TEXTURE_REWORK[masterforge:bone_large_sword_blade]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:bronze_large_sword_blade]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:cactus_large_sword_blade]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:copper_large_sword_blade]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:firewood_large_sword_blade]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:flint_large_sword_blade]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:iron_large_sword_blade]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:netherrack_large_sword_blade]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:obsidian_large_sword_blade]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:paper_large_sword_blade]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:prismarine_large_sword_blade]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:sponge_large_sword_blade]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:stone_large_sword_blade]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:wood_large_sword_blade]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:kama_head_pattern]: revise the silhouette.
    // TEXTURE_REWORK[masterforge:kama_head_cast]: revise the silhouette.
    // TEXTURE_REWORK[masterforge:bone_kama_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:bronze_kama_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:cactus_kama_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:copper_kama_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:firewood_kama_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:flint_kama_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:iron_kama_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:netherrack_kama_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:obsidian_kama_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:paper_kama_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:prismarine_kama_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:sponge_kama_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:stone_kama_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:wood_kama_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:scythe_head_pattern]: revise the silhouette.
    // TEXTURE_REWORK[masterforge:scythe_head_cast]: revise the silhouette.
    // TEXTURE_REWORK[masterforge:bone_scythe_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:bronze_scythe_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:cactus_scythe_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:copper_scythe_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:firewood_scythe_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:flint_scythe_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:iron_scythe_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:netherrack_scythe_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:obsidian_scythe_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:paper_scythe_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:prismarine_scythe_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:sponge_scythe_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:stone_scythe_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:wood_scythe_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:hand_guard_pattern]: revise the silhouette.
    // TEXTURE_REWORK[masterforge:hand_guard_cast]: revise the silhouette.
    // TEXTURE_REWORK[masterforge:bone_hand_guard]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:bronze_hand_guard]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:cactus_hand_guard]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:copper_hand_guard]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:firewood_hand_guard]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:flint_hand_guard]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:iron_hand_guard]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:netherrack_hand_guard]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:obsidian_hand_guard]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:paper_hand_guard]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:prismarine_hand_guard]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:sponge_hand_guard]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:stone_hand_guard]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:wood_hand_guard]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:cross_guard_pattern]: revise the silhouette.
    // TEXTURE_REWORK[masterforge:cross_guard_cast]: revise the silhouette.
    // TEXTURE_REWORK[masterforge:bone_cross_guard]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:bronze_cross_guard]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:cactus_cross_guard]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:copper_cross_guard]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:firewood_cross_guard]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:flint_cross_guard]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:iron_cross_guard]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:netherrack_cross_guard]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:obsidian_cross_guard]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:paper_cross_guard]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:prismarine_cross_guard]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:sponge_cross_guard]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:stone_cross_guard]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:wood_cross_guard]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:sign_head_pattern]: revise the silhouette.
    // TEXTURE_REWORK[masterforge:sign_head_cast]: revise the silhouette.
    // TEXTURE_REWORK[masterforge:bone_sign_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:bronze_sign_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:cactus_sign_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:copper_sign_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:firewood_sign_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:flint_sign_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:iron_sign_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:netherrack_sign_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:obsidian_sign_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:paper_sign_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:prismarine_sign_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:sponge_sign_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:stone_sign_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:wood_sign_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:pan_head_pattern]: revise the silhouette.
    // TEXTURE_REWORK[masterforge:pan_head_cast]: revise the silhouette.
    // TEXTURE_REWORK[masterforge:bone_pan_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:bronze_pan_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:cactus_pan_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:copper_pan_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:firewood_pan_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:flint_pan_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:iron_pan_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:netherrack_pan_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:obsidian_pan_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:paper_pan_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:prismarine_pan_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:sponge_pan_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:stone_pan_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:wood_pan_head]: revise the material-specific part sprite.
    // TEXTURE_REWORK[masterforge:bone_bow_limb]: revise the ranged part silhouette.
    // TEXTURE_REWORK[masterforge:bow_limb_cast]: revise the ranged part silhouette.
    // TEXTURE_REWORK[masterforge:bow_limb_pattern]: revise the ranged part silhouette.
    // TEXTURE_REWORK[masterforge:bowstring_pattern]: revise the ranged part silhouette.
    // TEXTURE_REWORK[masterforge:bronze_bow_limb]: revise the ranged part silhouette.
    // TEXTURE_REWORK[masterforge:cactus_bow_limb]: revise the ranged part silhouette.
    // TEXTURE_REWORK[masterforge:copper_bow_limb]: revise the ranged part silhouette.
    // TEXTURE_REWORK[masterforge:firewood_bow_limb]: revise the ranged part silhouette.
    // TEXTURE_REWORK[masterforge:flint_bow_limb]: revise the ranged part silhouette.
    // TEXTURE_REWORK[masterforge:iron_bow_limb]: revise the ranged part silhouette.
    // TEXTURE_REWORK[masterforge:netherrack_bow_limb]: revise the ranged part silhouette.
    // TEXTURE_REWORK[masterforge:obsidian_bow_limb]: revise the ranged part silhouette.
    // TEXTURE_REWORK[masterforge:paper_bow_limb]: revise the ranged part silhouette.
    // TEXTURE_REWORK[masterforge:prismarine_bow_limb]: revise the ranged part silhouette.
    // TEXTURE_REWORK[masterforge:sponge_bow_limb]: revise the ranged part silhouette.
    // TEXTURE_REWORK[masterforge:stone_bow_limb]: revise the ranged part silhouette.
    // TEXTURE_REWORK[masterforge:wood_bow_limb]: revise the ranged part silhouette.
    // TEXTURE_REWORK[masterforge:string_bowstring]: revise the ranged part silhouette.
    // TEXTURE_REWORK[masterforge:arrow_head_cast]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:arrow_head_pattern]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:arrow_shaft_pattern]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:bone_arrow_head]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:bone_arrow_shaft]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:bone_knife_blade]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:bronze_arrow_head]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:bronze_bolt_core]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:bronze_knife_blade]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:cactus_arrow_head]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:cactus_knife_blade]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:copper_arrow_head]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:copper_bolt_core]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:copper_knife_blade]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:feather_fletching]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:firewood_arrow_head]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:firewood_knife_blade]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:fletching_pattern]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:flint_arrow_head]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:flint_knife_blade]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:iron_arrow_head]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:iron_bolt_core]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:iron_knife_blade]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:knife_blade_cast]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:knife_blade_pattern]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:netherrack_arrow_head]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:netherrack_knife_blade]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:obsidian_arrow_head]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:obsidian_knife_blade]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:paper_arrow_head]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:paper_knife_blade]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:prismarine_arrow_head]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:prismarine_knife_blade]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:sponge_arrow_head]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:sponge_knife_blade]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:stone_arrow_head]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:stone_knife_blade]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:wood_arrow_head]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:wood_arrow_shaft]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:wood_knife_blade]: revise the projectile part silhouette.
    // TEXTURE_REWORK[masterforge:vine_bowstring]: revise material-specific ranged part.
    // TEXTURE_REWORK[masterforge:leaf_fletching]: revise material-specific ranged part.
    // TEXTURE_REWORK[masterforge:blaze_arrow_shaft]: revise material-specific ranged part.
    // TEXTURE_REWORK[masterforge:reed_arrow_shaft]: revise material-specific ranged part.
    // TEXTURE_REWORK[masterforge:ice_arrow_shaft]: revise material-specific ranged part.
    // TEXTURE_REWORK[masterforge:end_rod_arrow_shaft]: revise material-specific ranged part.
    // TEXTURE_REWORK[masterforge:ardite_arrow_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:ardite_axe_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:ardite_binding]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:ardite_bolt_core]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:ardite_bow_limb]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:ardite_broad_axe_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:ardite_cross_guard]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:ardite_excavator_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:ardite_hammer_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:ardite_hand_guard]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:ardite_handle]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:ardite_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:ardite_kama_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:ardite_knife_blade]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:ardite_large_plate]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:ardite_large_sword_blade]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:ardite_pan_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:ardite_scythe_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:ardite_sharpening_kit]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:ardite_shovel_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:ardite_sign_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:ardite_sword_blade]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:ardite_tough_binding]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:ardite_tough_tool_rod]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:ardite_wide_guard]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:cobalt_arrow_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:cobalt_axe_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:cobalt_binding]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:cobalt_bolt_core]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:cobalt_bow_limb]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:cobalt_broad_axe_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:cobalt_cross_guard]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:cobalt_excavator_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:cobalt_hammer_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:cobalt_hand_guard]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:cobalt_handle]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:cobalt_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:cobalt_kama_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:cobalt_knife_blade]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:cobalt_large_plate]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:cobalt_large_sword_blade]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:cobalt_pan_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:cobalt_scythe_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:cobalt_sharpening_kit]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:cobalt_shovel_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:cobalt_sign_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:cobalt_sword_blade]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:cobalt_tough_binding]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:cobalt_tough_tool_rod]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:cobalt_wide_guard]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:manyullyn_arrow_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:manyullyn_axe_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:manyullyn_binding]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:manyullyn_bolt_core]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:manyullyn_bow_limb]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:manyullyn_broad_axe_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:manyullyn_cross_guard]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:manyullyn_excavator_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:manyullyn_hammer_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:manyullyn_hand_guard]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:manyullyn_handle]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:manyullyn_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:manyullyn_kama_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:manyullyn_knife_blade]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:manyullyn_large_plate]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:manyullyn_large_sword_blade]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:manyullyn_pan_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:manyullyn_scythe_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:manyullyn_sharpening_kit]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:manyullyn_shovel_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:manyullyn_sign_head]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:manyullyn_sword_blade]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:manyullyn_tough_binding]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:manyullyn_tough_tool_rod]: revise Nether metal part sprite.
    // TEXTURE_REWORK[masterforge:manyullyn_wide_guard]: revise Nether metal part sprite.
    private static final EnumMap<ToolPartItem.Kind, DeferredItem<CastItem>> CASTS = new EnumMap<>(ToolPartItem.Kind.class);

    // TEXTURE_REWORK[masterforge:head_clay_cast]: refine the single-use clay impression.
    // TEXTURE_REWORK[masterforge:handle_clay_cast]: refine the single-use clay impression.
    // TEXTURE_REWORK[masterforge:binding_clay_cast]: refine the single-use clay impression.
    // TEXTURE_REWORK[masterforge:axe_head_clay_cast]: refine the single-use clay impression.
    // TEXTURE_REWORK[masterforge:shovel_head_clay_cast]: refine the single-use clay impression.
    // TEXTURE_REWORK[masterforge:sword_blade_clay_cast]: refine the single-use clay impression.
    // TEXTURE_REWORK[masterforge:wide_guard_clay_cast]: refine the single-use clay impression.
    // TEXTURE_REWORK[masterforge:sharpening_kit_clay_cast]: refine the single-use clay impression.
    // TEXTURE_REWORK[masterforge:hammer_head_clay_cast]: refine the single-use clay impression.
    // TEXTURE_REWORK[masterforge:tough_tool_rod_clay_cast]: refine the single-use clay impression.
    // TEXTURE_REWORK[masterforge:large_plate_clay_cast]: refine the single-use clay impression.
    // TEXTURE_REWORK[masterforge:excavator_head_clay_cast]: refine the single-use clay impression.
    // TEXTURE_REWORK[masterforge:tough_binding_clay_cast]: refine the single-use clay impression.
    // TEXTURE_REWORK[masterforge:broad_axe_head_clay_cast]: refine the single-use clay impression.
    // TEXTURE_REWORK[masterforge:large_sword_blade_clay_cast]: refine the single-use clay impression.
    // TEXTURE_REWORK[masterforge:kama_head_clay_cast]: refine the single-use clay impression.
    // TEXTURE_REWORK[masterforge:scythe_head_clay_cast]: refine the single-use clay impression.
    // TEXTURE_REWORK[masterforge:hand_guard_clay_cast]: refine the single-use clay impression.
    // TEXTURE_REWORK[masterforge:cross_guard_clay_cast]: refine the single-use clay impression.
    // TEXTURE_REWORK[masterforge:sign_head_clay_cast]: refine the single-use clay impression.
    // TEXTURE_REWORK[masterforge:pan_head_clay_cast]: refine the single-use clay impression.
    // TEXTURE_REWORK[masterforge:bow_limb_clay_cast]: refine the single-use clay impression.
    // TEXTURE_REWORK[masterforge:arrow_head_clay_cast]: refine the single-use clay impression.
    // TEXTURE_REWORK[masterforge:knife_blade_clay_cast]: refine the single-use clay impression.
    private static final EnumMap<ToolPartItem.Kind, DeferredItem<CastItem>> CLAY_CASTS = new EnumMap<>(ToolPartItem.Kind.class);

    // TEXTURE_REWORK[masterforge:shard_pattern]: refine the half-unit part silhouette.
    // TEXTURE_REWORK[masterforge:shard_cast]: refine the half-unit gold cast.
    // TEXTURE_REWORK[masterforge:shard_clay_cast]: refine the half-unit clay cast.
    // TEXTURE_REWORK[masterforge:stone_shard]: refine the stone material shard.
    // TEXTURE_REWORK[masterforge:flint_shard]: refine the flint material shard.
    // TEXTURE_REWORK[masterforge:bone_shard]: refine the bone material shard.
    // TEXTURE_REWORK[masterforge:iron_shard]: refine the iron material shard.
    // TEXTURE_REWORK[masterforge:cactus_shard]: refine the cactus material shard.
    // TEXTURE_REWORK[masterforge:paper_shard]: refine the paper material shard.
    // TEXTURE_REWORK[masterforge:sponge_shard]: refine the sponge material shard.
    // TEXTURE_REWORK[masterforge:copper_shard]: refine the copper material shard.
    // TEXTURE_REWORK[masterforge:bronze_shard]: refine the bronze material shard.
    // TEXTURE_REWORK[masterforge:obsidian_shard]: refine the obsidian material shard.
    // TEXTURE_REWORK[masterforge:prismarine_shard]: refine the prismarine material shard.
    // TEXTURE_REWORK[masterforge:netherrack_shard]: refine the netherrack material shard.
    // TEXTURE_REWORK[masterforge:endstone_shard]: refine the endstone material shard.
    // TEXTURE_REWORK[masterforge:slime_shard]: refine the slime material shard.
    // TEXTURE_REWORK[masterforge:blueslime_shard]: refine the blueslime material shard.
    // TEXTURE_REWORK[masterforge:magmaslime_shard]: refine the magmaslime material shard.
    // TEXTURE_REWORK[masterforge:firewood_shard]: refine the firewood material shard.
    // TEXTURE_REWORK[masterforge:cobalt_shard]: refine the cobalt material shard.
    // TEXTURE_REWORK[masterforge:ardite_shard]: refine the ardite material shard.
    // TEXTURE_REWORK[masterforge:manyullyn_shard]: refine the manyullyn material shard.
    // TEXTURE_REWORK[masterforge:pigiron_shard]: refine the pigiron material shard.
    // TEXTURE_REWORK[masterforge:knightslime_shard]: refine the knightslime material shard.
    static {
        for(var kind : ToolPartItem.Kind.values()) {
            if(kind.castable()) {
                CASTS.put(kind, ITEMS.registerItem(kind.id() + "_cast", properties -> new CastItem(properties, kind, false)));
                CLAY_CASTS.put(kind, ITEMS.registerItem(kind.id() + "_clay_cast", properties -> new CastItem(properties, kind, true)));
            }
            if(kind.patternable()) PATTERNS.put(kind, ITEMS.registerItem(kind.id() + "_pattern", properties -> new PatternItem(properties, kind)));
        }
        for(Material material : Material.values()) {
            for(ToolPartItem.Kind kind : ToolPartItem.Kind.values()) {
                if(!kind.supports(material)) continue;
                String id = material.id + "_" + kind.id();
                // TEXTURE_REWORK[masterforge:endstone_*]: revise the tint and part surface.
                // TEXTURE_REWORK[masterforge:slime_*]: replace green slime part surfaces.
                // TEXTURE_REWORK[masterforge:blueslime_*]: replace blue slime part surfaces.
                // TEXTURE_REWORK[masterforge:magmaslime_*]: replace magma slime part surfaces.
                // TEXTURE_REWORK[masterforge:pigiron_*]: replace pig iron part surfaces.
                // TEXTURE_REWORK[masterforge:knightslime_*]: replace knightslime part surfaces.
                // TEXTURE_REWORK[masterforge:slimevine_blue_bowstring]: revise blue vine fiber.
                // TEXTURE_REWORK[masterforge:slimevine_purple_bowstring]: revise purple vine fiber.
                // TEXTURE_REWORK[masterforge:slimeleaf_blue_fletching]: revise blue leaf fletching.
                // TEXTURE_REWORK[masterforge:slimeleaf_orange_fletching]: revise magma leaf fletching.
                // TEXTURE_REWORK[masterforge:slimeleaf_purple_fletching]: revise purple leaf fletching.
                if(kind == ToolPartItem.Kind.SHARD) {
                    if(material != Material.WOOD) PARTS.add(ITEMS.registerItem(id, properties -> new MaterialShardItem(properties, material)));
                } else {
                    PARTS.add(ITEMS.registerItem(id, properties -> new ToolPartItem(properties, material, kind)));
                }
            }
        }
    }

    public static ItemStack boltCore(Material tip, Material shaft) {
        var core = part(tip, ToolPartItem.Kind.BOLT_CORE);
        core.set(BOLT_SHAFT.get(), ToolPartItem.Kind.ARROW_SHAFT.defaultMaterial(shaft));
        return core;
    }

    public static ItemStack cast(ToolPartItem.Kind kind) {
        return CASTS.get(kind).get().getDefaultInstance();
    }

    public static ItemStack clayCast(ToolPartItem.Kind kind) {
        return CLAY_CASTS.get(kind).get().getDefaultInstance();
    }

    public static ItemStack pattern(ToolPartItem.Kind kind) {
        return PATTERNS.get(kind).get().getDefaultInstance();
    }

    public static ItemStack part(Material material, ToolPartItem.Kind kind) {
        if(material.fromPack()) {
            if(!kind.supports(material)) return ItemStack.EMPTY;
            ItemStack carrier = part(kind.defaultMaterial(Material.STONE), kind);
            if(!carrier.isEmpty()) {
                carrier.set(PACK_PART_MATERIAL.get(), material);
                carrier.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath(MOD_ID, "pack_part/" + kind.id()));
            }
            return carrier;
        }
        var id = Identifier.fromNamespaceAndPath(MOD_ID, material.id + "_" + kind.id());
        return kind.supports(material) ? BuiltInRegistries.ITEM.getValue(id).getDefaultInstance() : ItemStack.EMPTY;
    }

    // TEXTURE_REWORK[masterforge:hammer]: revise the handle, hammer head and both plates together.
    public static final DeferredItem<ModularTool> HAMMER = ITEMS.registerItem("hammer",
        properties -> new ModularTool(properties.pickaxe(ToolMaterial.WOOD, 1F, -3.2F), ToolType.HAMMER));

    // TEXTURE_REWORK[masterforge:excavator]: revise tool handle, plate, shovel head and binding layers.
    public static final DeferredItem<ModularTool> EXCAVATOR = ITEMS.registerItem("excavator",
        properties -> new ModularTool(properties.shovel(ToolMaterial.WOOD, 1F, -3.3F), ToolType.EXCAVATOR));

    // TEXTURE_REWORK[masterforge:lumberaxe]: revise the axe head, binding, shaft and large plate.
    public static final DeferredItem<ModularTool> LUMBERAXE = ITEMS.registerItem("lumberaxe",
        properties -> new ModularTool(properties.axe(ToolMaterial.WOOD, 1F, -3.2F), ToolType.LUMBERAXE));

    // TEXTURE_REWORK[masterforge:cleaver]: revise the blade, plate and both handle sprites.
    public static final DeferredItem<ModularTool> CLEAVER = ITEMS.registerItem("cleaver",
        properties -> new ModularTool(properties.sword(ToolMaterial.WOOD, 5F, -3.3F), ToolType.CLEAVER));

    // TEXTURE_REWORK[masterforge:kama]: revise the sickle blade, binding and handle sprites.
    public static final DeferredItem<ModularTool> KAMA = ITEMS.registerItem("kama",
        properties -> new ModularTool(properties.stacksTo(1).durability(100), ToolType.KAMA));

    // TEXTURE_REWORK[masterforge:scythe]: revise the blade, tough binding and both handle sprites.
    public static final DeferredItem<ModularTool> SCYTHE = ITEMS.registerItem("scythe",
        properties -> new ModularTool(properties.stacksTo(1).durability(100), ToolType.SCYTHE));

    // TEXTURE_REWORK[masterforge:mattock]: revise axe head, shovel head and handle layers.
    public static final DeferredItem<ModularTool> MATTOCK = ITEMS.registerItem("mattock",
        properties -> new ModularTool(properties.hoe(ToolMaterial.WOOD, 1F, -3.1F), ToolType.MATTOCK));

    // TEXTURE_REWORK[masterforge:longsword]: revise handle, sword blade and hand guard layers.
    public static final DeferredItem<ModularTool> KATANA = ITEMS.registerItem("katana",
        properties -> new ModularTool(properties.sword(ToolMaterial.WOOD, 3F, -2.2F), ToolType.KATANA));
    public static final DeferredItem<ModularTool> LONGSWORD = ITEMS.registerItem("longsword",
        properties -> new ModularTool(properties.sword(ToolMaterial.WOOD, 3F, -2.6F), ToolType.LONGSWORD));

    // TEXTURE_REWORK[masterforge:rapier]: revise handle, thin blade and cross guard layers.
    public static final DeferredItem<ModularTool> RAPIER = ITEMS.registerItem("rapier",
        properties -> new ModularTool(properties.sword(ToolMaterial.WOOD, 2F, -1F), ToolType.RAPIER));

    // TEXTURE_REWORK[masterforge:battle_sign]: revise shield face and handle layers.
    public static final DeferredItem<ModularTool> BATTLE_SIGN = ITEMS.registerItem("battle_sign",
        properties -> new ModularTool(properties.sword(ToolMaterial.WOOD, 1F, -2.8F)
            .delayedComponent(DataComponents.BLOCKS_ATTACKS, context -> new net.minecraft.world.item.component.BlocksAttacks(
                0.25F, 1F, List.of(new net.minecraft.world.item.component.BlocksAttacks.DamageReduction(90F, java.util.Optional.empty(), 0F, 0.65F)),
                new net.minecraft.world.item.component.BlocksAttacks.ItemDamageFunction(0F, 0F, 0.5F),
                java.util.Optional.of(context.getOrThrow(net.minecraft.tags.DamageTypeTags.BYPASSES_SHIELD)),
                java.util.Optional.of(net.minecraft.sounds.SoundEvents.SHIELD_BLOCK),
                java.util.Optional.of(net.minecraft.sounds.SoundEvents.SHIELD_BREAK))), ToolType.BATTLE_SIGN));

    // TEXTURE_REWORK[masterforge:fry_pan]: revise the shaped pan head and handle layers.
    public static final DeferredItem<ModularTool> FRY_PAN = ITEMS.registerItem("fry_pan",
        properties -> new ModularTool(properties.sword(ToolMaterial.WOOD, 1F, -2.6F), ToolType.FRY_PAN));

    // TEXTURE_REWORK[masterforge:shortbow]: revise limbs and all string draw stages together.
    public static final DeferredItem<ModularTool> SHORTBOW = ITEMS.registerItem("shortbow",
        properties -> new community.masterforge.tool.ModularBow(properties.durability(60)
            .component(DataComponents.USE_EFFECTS, new net.minecraft.world.item.component.UseEffects(false, true, .5F)), ToolType.SHORTBOW));

    // TEXTURE_REWORK[masterforge:longbow]: revise limbs, plate and all draw stages together.
    public static final DeferredItem<ModularTool> LONGBOW = ITEMS.registerItem("longbow",
        properties -> new community.masterforge.tool.ModularBow(properties.durability(80), ToolType.LONGBOW));

    // TEXTURE_REWORK[masterforge:crossbow]: revise stock, limb and loaded sprites together.
    public static final DeferredItem<ModularTool> CROSSBOW = ITEMS.registerItem("crossbow",
        properties -> new community.masterforge.tool.ModularBow(properties.durability(70)
            .component(DataComponents.USE_EFFECTS, new net.minecraft.world.item.component.UseEffects(false, true, .195F)), ToolType.CROSSBOW));

    // TEXTURE_REWORK[masterforge:arrow]: revise head, shaft and fletching layers.
    public static final DeferredItem<ModularTool> MODULAR_ARROW = ITEMS.registerItem("arrow",
        properties -> new community.masterforge.tool.ModularAmmo(properties.durability(80), ToolType.ARROW));

    // TEXTURE_REWORK[masterforge:shuriken]: revise each individually tinted blade.
    public static final DeferredItem<ModularTool> SHURIKEN = ITEMS.registerItem("shuriken",
        properties -> new community.masterforge.tool.ModularAmmo(properties.durability(80), ToolType.SHURIKEN));

    private static final DeferredRegister<net.minecraft.world.entity.EntityType<?>> ENTITIES =
        DeferredRegister.create(Registries.ENTITY_TYPE, MOD_ID);
    public static final Supplier<net.minecraft.world.entity.EntityType<PiggybackCarrier>> PIGGYBACK_CARRIER =
        ENTITIES.register("piggyback_carrier", id -> net.minecraft.world.entity.EntityType.Builder
            .<PiggybackCarrier>of(PiggybackCarrier::new, net.minecraft.world.entity.MobCategory.MISC).sized(.05F, .05F)
            .noSummon().clientTrackingRange(10).updateInterval(1)
            .build(net.minecraft.resources.ResourceKey.create(Registries.ENTITY_TYPE, id)));
    public static final Supplier<net.minecraft.world.entity.EntityType<FancyFrame>> FANCY_FRAME_ENTITY =
        ENTITIES.register("fancy_frame", id -> net.minecraft.world.entity.EntityType.Builder
            .<FancyFrame>of(FancyFrame::new, net.minecraft.world.entity.MobCategory.MISC).sized(.5F, .5F)
            .clientTrackingRange(10).updateInterval(Integer.MAX_VALUE)
            .build(net.minecraft.resources.ResourceKey.create(Registries.ENTITY_TYPE, id)));
    public static final Supplier<net.minecraft.world.entity.EntityType<Glowball>> GLOWBALL_PROJECTILE =
        ENTITIES.register("glowball", id -> net.minecraft.world.entity.EntityType.Builder
            .<Glowball>of(Glowball::new, net.minecraft.world.entity.MobCategory.MISC).sized(.25F, .25F)
            .clientTrackingRange(4).updateInterval(10).build(net.minecraft.resources.ResourceKey.create(Registries.ENTITY_TYPE, id)));
    // TEXTURE_REWORK[masterforge:blue_slime]: refine the procedural surface and face.
    public static final Supplier<net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.cubemob.Slime>> BLUE_SLIME =
        ENTITIES.register("blue_slime", id -> net.minecraft.world.entity.EntityType.Builder
            .<net.minecraft.world.entity.monster.cubemob.Slime>of(net.minecraft.world.entity.monster.cubemob.Slime::new,
                net.minecraft.world.entity.MobCategory.MONSTER)
            .sized(.52F, .52F).eyeHeight(.325F).spawnDimensionsScale(4F).clientTrackingRange(10).notInPeaceful()
            .build(net.minecraft.resources.ResourceKey.create(Registries.ENTITY_TYPE, id)));
    public static final Supplier<net.minecraft.world.entity.EntityType<community.masterforge.tool.ModularProjectile>> MODULAR_PROJECTILE =
        ENTITIES.register("modular_projectile", id -> net.minecraft.world.entity.EntityType.Builder
            .<community.masterforge.tool.ModularProjectile>of(community.masterforge.tool.ModularProjectile::new, net.minecraft.world.entity.MobCategory.MISC)
            .sized(.5F, .5F).clientTrackingRange(8).updateInterval(10)
            .build(net.minecraft.resources.ResourceKey.create(Registries.ENTITY_TYPE, id)));

    // TEXTURE_REWORK[masterforge:bolt]: revise shaft, cast tip and fletching layers.
    public static final DeferredItem<ModularTool> BOLT = ITEMS.registerItem("bolt",
        properties -> new community.masterforge.tool.ModularAmmo(properties.durability(80), ToolType.BOLT));

    public static ModularTool toolItem(ToolType type) {
        return switch(type) {
            case PICKAXE -> PICKAXE.get();
            case AXE -> AXE.get();
            case SHOVEL -> SHOVEL.get();
            case BROADSWORD -> BROADSWORD.get();
            case HAMMER -> HAMMER.get();
            case EXCAVATOR -> EXCAVATOR.get();
            case LUMBERAXE -> LUMBERAXE.get();
            case CLEAVER -> CLEAVER.get();
            case KAMA -> KAMA.get();
            case SCYTHE -> SCYTHE.get();
            case MATTOCK -> MATTOCK.get();
            case LONGSWORD -> LONGSWORD.get();
            case KATANA -> KATANA.get();
            case RAPIER -> RAPIER.get();
            case BATTLE_SIGN -> BATTLE_SIGN.get();
            case FRY_PAN -> FRY_PAN.get();
            case SHORTBOW -> SHORTBOW.get();
            case LONGBOW -> LONGBOW.get();
            case CROSSBOW -> CROSSBOW.get();
            case ARROW -> MODULAR_ARROW.get();
            case SHURIKEN -> SHURIKEN.get();
            case BOLT -> BOLT.get();
        };
    }

    public static ItemStack createTool(ToolComposition composition, ToolType type) {
        ItemStack stack = toolItem(type).getDefaultInstance();
        applyComposition(stack, composition);
        int startingShield = composition.startingOverslime();
        if (startingShield > 0) stack.set(OVERSLIME.get(), startingShield);
        stack.set(DataComponents.DAMAGE, 0);
        return stack;
    }

    public static void applyComposition(ItemStack stack, ToolComposition composition) {
        ModularTool tool = (ModularTool) stack.getItem();
        stack.set(COMPOSITION.get(), composition);
        int shield = stack.getOrDefault(OVERSLIME.get(), 0);
        if (shield > composition.overslimeCapacity()) stack.set(OVERSLIME.get(), composition.overslimeCapacity());
        stack.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath(MOD_ID, tool.type.id));
        var modifiers = ToolModifiers.of(stack);
        modifiers.applyNetheriteItemResistance(stack);
        stack.set(DataComponents.MAX_DAMAGE, tool.durability(stack, composition));
        stack.remove(DataComponents.REPAIRABLE);
        tool.updateAttack(stack, composition, stack.getOrDefault(BROKEN.get(), false));
        if(tool.type.mineable != null) {
            var rules = new java.util.ArrayList<Tool.Rule>();
            if(tool.type != ToolType.MATTOCK) {
                rules.add(Tool.Rule.deniesDrops(BuiltInRegistries.BLOCK.getOrThrow(
                    ToolModifiers.harvestLevel(stack, composition).incorrectBlocksForDrops())));
            }
            float speed = modifiers.miningSpeed(tool.type.miningSpeed(composition))
                + community.masterforge.tool.AlienGrowth.speed(stack, composition);
            rules.add(Tool.Rule.minesAndDrops(BuiltInRegistries.BLOCK.getOrThrow(tool.type.mineable), speed));
            if(tool.type == ToolType.MATTOCK) {
                rules.add(Tool.Rule.minesAndDrops(BuiltInRegistries.BLOCK.getOrThrow(net.minecraft.tags.BlockTags.MINEABLE_WITH_SHOVEL), speed));
            }
            stack.set(DataComponents.TOOL, new Tool(rules, 1F, 1, true));
        }
    }

    public MasterForge(IEventBus bus, net.neoforged.fml.ModContainer container) {
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.SYNCED, CommunityConfig.SPEC);
        bus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event) -> event.enqueueWork(
            () -> net.minecraft.world.level.block.DispenserBlock.registerProjectileBehavior(GLOWBALL.get())));
        bus.addListener(community.masterforge.tool.PackMaterial::register);
        if (net.neoforged.fml.ModList.get().isLoaded("ae2")) community.masterforge.compat.AeRouting.register();
        bus.addListener(community.masterforge.station.StationNamePayload::register);
        bus.addListener(community.masterforge.tool.ArmorVisionPayload::register);
        bus.addListener((net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent event) ->
            event.register(BLUE_SLIME.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                community.masterforge.world.SlimeIslandSpawns::canSpawnBlue,
                net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent.Operation.REPLACE));
        bus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent event) ->
            event.put(BLUE_SLIME.get(), net.minecraft.world.entity.monster.Monster.createMonsterAttributes().build()));
        bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event) -> {
            event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.Energy.BLOCK,
                POWER_CELL_ENTITY.get(), (cell, side) -> cell.handler);
            var capability = net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK;
            event.registerBlockEntity(capability, SEARED_FURNACE_ENTITY.get(), (furnace, side) -> furnace.items());
            event.registerBlockEntity(capability, SMELTERY_ENTITY.get(), (furnace, side) -> furnace.items());
            event.registerBlockEntity(capability, CASTING_ENTITY.get(), CastingEntity::items);
            event.registerBlockEntity(capability, RACK_ENTITY.get(), (rack, side) -> rack.automation());
            event.registerBlockEntity(capability, WOODEN_HOPPER_ENTITY.get(), (hopper, side) -> hopper.items());
            event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.Fluid.BLOCK,
                SEARED_TANK_ENTITY.get(), (tank, side) -> tank.fluids());
            event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.Fluid.BLOCK,
                TINKER_TANK_ENTITY.get(), (tank, side) -> tank.fluids());
            event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.Fluid.BLOCK,
                FLUID_CHANNEL_ENTITY.get(), community.masterforge.smeltery.FluidChannelEntity::fluids);
            event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.Fluid.BLOCK,
                CASTING_ENTITY.get(), CastingEntity::fluids);
            event.registerBlock(net.neoforged.neoforge.capabilities.Capabilities.Fluid.BLOCK,
                (level, pos, state, entity, side) -> community.masterforge.smeltery.FoundryPortBlock.fluidAt(level, pos),
                SMELTERY_DRAIN.get());
        });
        TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.masterforge"))
            .icon(() -> SEARED_BRICK.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(WORKSHOP_GUIDE.get());
                output.accept(CERTUS_UPGRADE.get());
                output.accept(FLUIX_UPGRADE.get());
                output.accept(POWER_CELL_ITEM.get());
                output.accept(PORTABLE_POWER_CELL.get());
                output.accept(STENCIL_TABLE_ITEM.get());
                output.accept(PART_BUILDER_ITEM.get());
                output.accept(PATTERN_CHEST_ITEM.get());
                output.accept(PART_CHEST_ITEM.get());
                output.accept(TOOL_STATION_ITEM.get());
                output.accept(CRAFTING_STATION_ITEM.get());
                for(var metal : community.masterforge.smeltery.Metal.values()) if(metal.canForge()) output.accept(ToolStationForgeBlock.stack(metal));
                output.accept(BLANK_PATTERN.get());
                output.accept(WOOD_SHARD.get());
                PATTERNS.values().forEach(pattern -> output.accept(pattern.get()));
                output.accept(GROUT.get());
                output.accept(SEARED_BRICK.get());
                output.accept(SEARED_BRICKS_ITEM.get());
                MASONRY.addCreativeItems(output);
                output.accept(SEARED_GLASS_ITEM.get());
                output.accept(CLEAR_GLASS_ITEM.get());
                CLEAR_GLASS_COLORS.forEach(item -> output.accept(item.get()));
                output.accept(MUD_BRICK.get());
                output.accept(MUD_BRICKS_ITEM.get());
                MUD_BRICK_SHAPES.forEach(item -> output.accept(item.get()));
                output.accept(SMELTERY_CONTROLLER_ITEM.get());
                output.accept(SEARED_FURNACE_ITEM.get());
                output.accept(TINKER_TANK_ITEM.get());
                output.accept(FLUID_CHANNEL_ITEM.get());
                SLIME_CHANNELS.forEach(item -> output.accept(item.get()));
                output.accept(CASTING_TABLE_ITEM.get());
                output.accept(CASTING_BASIN_ITEM.get());
                output.accept(TIN_ORE_ITEM.get());
                output.accept(RAW_TIN.get());
                output.accept(TIN_INGOT.get());
                output.accept(TIN_BLOCK_ITEM.get());
                output.accept(ALUMINUM_ORE_ITEM.get());
                output.accept(RAW_ALUMINUM.get());
                output.accept(ALUMINUM_INGOT.get());
                output.accept(ALUMINUM_BLOCK_ITEM.get());
                output.accept(ALUBRASS_INGOT.get());
                output.accept(ALUBRASS_BLOCK_ITEM.get());
                output.accept(BRONZE_INGOT.get());
                output.accept(BRONZE_BLOCK_ITEM.get());
                output.accept(COBALT_ORE_ITEM.get());
                output.accept(ARDITE_ORE_ITEM.get());
                output.accept(COBALT_INGOT.get());
                output.accept(ARDITE_INGOT.get());
                output.accept(MANYULLYN_INGOT.get());
                output.accept(COBALT_BLOCK_ITEM.get());
                output.accept(ARDITE_BLOCK_ITEM.get());
                output.accept(MANYULLYN_BLOCK_ITEM.get());
                output.accept(PIGIRON_INGOT.get());
                output.accept(PIGIRON_BLOCK_ITEM.get());
                output.accept(KNIGHTSLIME_INGOT.get());
                output.accept(KNIGHTSLIME_BLOCK_ITEM.get());
                output.accept(PURPLE_SLIMEBALL.get());
                output.accept(BLOOD_SLIMEBALL.get());
                output.accept(BACON.get());
                output.accept(SMELTERY_DRAIN_ITEM.get());
                output.accept(SEARED_TANK_ITEM.get());
                output.accept(SEARED_GAUGE_ITEM.get());
                output.accept(SEARED_WINDOW_ITEM.get());
                output.accept(FAUCET_ITEM.get());
                output.accept(INGOT_CAST.get());
                output.accept(GEM_CAST.get());
                output.accept(BLANK_GOLD_CAST.get());
                output.accept(BLAZE_HEAD.get());
                output.accept(REINFORCEMENT.get());
                output.accept(NECROTIC_BONE.get());
                output.accept(SILKY_CLOTH.get());
                output.accept(SILKY_JEWEL.get());
                output.accept(BALL_OF_MOSS.get());
                output.accept(MENDING_MOSS.get());
                output.accept(GLOWING_INGREDIENT.get());
                output.accept(GLOWBALL.get());
                output.accept(PUNJI_STICKS.get());
                output.accept(STONE_STICK.get());
                output.accept(STONE_LADDER_ITEM.get());
                output.accept(STONE_TORCH_ITEM.get());
                output.accept(DRYING_RACK_ITEM.get());
                output.accept(ITEM_RACK_ITEM.get());
                output.accept(WOODEN_HOPPER_ITEM.get());
                output.accept(WOOD_RAIL_ITEM.get());
                output.accept(WOOD_RAIL_TRAPDOOR_ITEM.get());
                FRAME_ITEMS.values().forEach(item -> output.accept(item.get()));
                output.accept(COBALT_NUGGET.get());
                output.accept(ARDITE_NUGGET.get());
                output.accept(MANYULLYN_NUGGET.get());
                output.accept(NUGGET_CAST.get());
                output.accept(PLATE_CAST.get());
                output.accept(GEAR_CAST.get());
                METAL_FORMS.forEach(item -> output.accept(item.get()));
                output.accept(DRIED_CLAY_ITEM.get());
                BROWNSTONE_MASONRY.addCreativeItems(output);
                output.accept(DRIED_BRICK.get());
                DRIED_FOODS.forEach(item -> output.accept(item.get()));
                output.accept(BLASTING_CHARGE.get());
                output.accept(CREATIVE_MODIFIER.get());
                output.accept(EXPANDER_WIDTH.get());
                output.accept(EXPANDER_HEIGHT.get());
                output.accept(GREEN_SLIME_CRYSTAL.get());
                output.accept(BLUE_SLIME_CRYSTAL.get());
                output.accept(MAGMA_SLIME_CRYSTAL.get());
                output.accept(GREEN_SLIMY_MUD.get());
                output.accept(BLUE_SLIMY_MUD.get());
                output.accept(MAGMA_SLIMY_MUD.get());
                output.accept(BLUE_SLIMEBALL.get());
                output.accept(MAGMA_SLIMEBALL.get());
                output.accept(CONGEALED_BLUE_SLIME.get());
                output.accept(SLIMY_SOIL_ITEM.get());
                output.accept(MAGMA_SLIMY_SOIL_ITEM.get());
                output.accept(SLIMY_DIRT_ITEM.get());
                output.accept(MAGMA_SLIMY_DIRT_ITEM.get());
                output.accept(CONGEALED_PURPLE_SLIME.get());
                output.accept(CONGEALED_MAGMA_SLIME.get());
                output.accept(CONGEALED_GREEN_SLIME.get());
                output.accept(CONGEALED_BLOOD_SLIME.get());
                FULL_SLIME_BLOCKS.forEach(item -> output.accept(item.get()));
                SLIME_GADGETS.forEach(item -> output.accept(item.get()));
                output.accept(PIGGYBACK_PACK.get());
                output.accept(BLUE_SLIME_SAPLING_ITEM.get());
                output.accept(PURPLE_SLIME_SAPLING_ITEM.get());
                output.accept(MAGMA_SLIME_SAPLING_ITEM.get());
                output.accept(BLUE_SLIME_BUCKET.get());
                output.accept(PURPLE_SLIME_BUCKET.get());
                MoltenFluids.buckets().forEach(output::accept);
                output.accept(PURPLE_SLIME_FOLIAGE_ITEM.get());
                output.accept(BLUE_SLIME_FOLIAGE_ITEM.get());
                output.accept(ORANGE_SLIME_FOLIAGE_ITEM.get());
                output.accept(BLUE_SLIME_GRASS_ITEM.get());
                output.accept(BLUE_SLIME_FERN_ITEM.get());
                output.accept(PURPLE_SLIME_GRASS_ITEM.get());
                output.accept(PURPLE_SLIME_FERN_ITEM.get());
                output.accept(ORANGE_SLIME_GRASS_ITEM.get());
                output.accept(ORANGE_SLIME_FERN_ITEM.get());
                output.accept(BLUE_SLIME_VINE_ITEM.get());
                output.accept(PURPLE_SLIME_VINE_ITEM.get());
                output.accept(LAVAWOOD_ITEM.get());
                output.accept(FIREWOOD_ITEM.get());
                FIREWOOD_SHAPES.forEach(item -> output.accept(item.get()));
                LAVAWOOD_SHAPES.forEach(item -> output.accept(item.get()));
                output.accept(GRAVEYARD_SOIL_ITEM.get());
                output.accept(CONSECRATED_SOIL_ITEM.get());
                CASTS.values().forEach(cast -> output.accept(cast.get()));
                CLAY_CASTS.values().forEach(cast -> output.accept(cast.get()));
                PARTS.forEach(part -> output.accept(part.get()));
                for(Material material : Material.values()) {
                    for(ToolType type : ToolType.values()) {
                        if(!type.head.supports(material)) continue;
                        var handle = type == ToolType.BOLT ? Material.WOOD : type.handle.defaultMaterial(material);
                        output.accept(createTool(type.composition(material, handle, material), type));
                    }
                }
            }).build());
        community.masterforge.smeltery.MoltenFluids.register(bus);
        registerWithLegacyAliases(FEATURES, bus);
        registerWithLegacyAliases(MENUS, bus);
        registerWithLegacyAliases(EFFECTS, bus);
        registerWithLegacyAliases(COMPONENTS, bus);
        registerWithLegacyAliases(ATTACHMENTS, bus);
        registerWithLegacyAliases(SERIALIZERS, bus);
        registerWithLegacyAliases(RECIPE_TYPES, bus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
            (net.neoforged.neoforge.event.OnDatapackSyncEvent event) -> event.sendRecipes(ALLOY_TYPE.get(), MELTING_TYPE.get(), DRYING_TYPE.get(), TABLE_CASTING_TYPE.get()));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
            (net.neoforged.neoforge.event.level.BlockEvent.FarmlandTrampleEvent event) -> {
                if (event.getEntity() instanceof net.minecraft.world.entity.player.Player) event.setCanceled(true);
            });
        net.neoforged.neoforge.common.NeoForgeMod.enableMilkFluid();
        MoltenFluids.registerContainers(BLOCKS, ITEMS);
        registerWithLegacyAliases(BLOCKS, bus);
        registerWithLegacyAliases(BLOCK_ENTITIES, bus);
        registerWithLegacyAliases(ENTITIES, bus);
        registerWithLegacyAliases(ITEMS, bus);
        registerWithLegacyAliases(TABS, bus);
    }
}
