package community.masterforge.client;

import community.masterforge.MasterForge;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@Mod(value = MasterForge.MOD_ID, dist = Dist.CLIENT)
public final class ClientEvents {
    private static final net.minecraft.client.KeyMapping NIGHT_VISION = new net.minecraft.client.KeyMapping(
        "key.masterforge.night_vision", com.mojang.blaze3d.platform.InputConstants.KEY_N,
        net.minecraft.client.KeyMapping.Category.GAMEPLAY);

    public ClientEvents(IEventBus bus) {
        community.masterforge.guide.BookDefinition.setClientOpener(GuideBookScreen::open);
        community.masterforge.tool.ModularTool.setTooltipDetails(() ->
            com.mojang.blaze3d.platform.InputConstants.isKeyDown(com.mojang.blaze3d.platform.InputConstants.KEY_LSHIFT)
            || com.mojang.blaze3d.platform.InputConstants.isKeyDown(com.mojang.blaze3d.platform.InputConstants.KEY_RSHIFT));
        bus.addListener((net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent event) -> event.register(NIGHT_VISION));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post event) -> {
            if (net.minecraft.client.Minecraft.getInstance().getConnection() == null) return;
            while (NIGHT_VISION.consumeClick()) {
                net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(community.masterforge.tool.ArmorVisionPayload.TOGGLE);
            }
        });
        bus.addListener(this::screens);
        bus.addListener(this::renderers);
        bus.addListener(this::fluidModels);
        bus.addListener(ArmorLayerTints::register);
        bus.addListener((net.neoforged.neoforge.client.event.RegisterSelectItemModelPropertyEvent event) ->
            event.register(net.minecraft.resources.Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "part_skin"), PartSkin.TYPE));
        bus.addListener((net.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent event) ->
            event.register(net.minecraft.resources.Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "bow_draw"), BowDraw.CODEC));
        bus.addListener((net.neoforged.neoforge.client.event.RegisterConditionalItemModelPropertyEvent event) -> {
            event.register(net.minecraft.resources.Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "broken_tool"), BrokenToolModel.CODEC);
            event.register(net.minecraft.resources.Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "tool_modifier"), ToolModifierModel.CODEC);
        });
        bus.addListener((net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.ItemTintSources event) ->
            event.register(net.minecraft.resources.Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "tool_material"), ToolMaterialTint.CODEC));
    }

    private void fluidModels(net.neoforged.neoforge.client.event.RegisterFluidModelsEvent event) {
        var still = new net.minecraft.client.resources.model.sprite.Material(
            net.minecraft.resources.Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "block/molten_metal"));
        var flowing = new net.minecraft.client.resources.model.sprite.Material(
            net.minecraft.resources.Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "block/molten_metal_flow"));
        for(var metal : community.masterforge.smeltery.Metal.values()) {
            if(metal == community.masterforge.smeltery.Metal.WATER || metal == community.masterforge.smeltery.Metal.LAVA
                || metal == community.masterforge.smeltery.Metal.MILK) continue;
            var tint = net.neoforged.neoforge.client.fluid.FluidTintSources.constant(metal.color);
            boolean slime = community.masterforge.smeltery.MoltenFluids.isIslandSlime(metal);
            var model = new net.minecraft.client.renderer.block.FluidModel.Unbaked(
                slime ? slimeTexture("slime_liquid") : still, slime ? slimeTexture("slime_liquid_flow") : flowing, null, tint);
            event.register(model, community.masterforge.smeltery.MoltenFluids.source(metal),
                community.masterforge.smeltery.MoltenFluids.flowing(metal));
        }
    }

    private static net.minecraft.client.resources.model.sprite.Material slimeTexture(String name) {
        return new net.minecraft.client.resources.model.sprite.Material(
            net.minecraft.resources.Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "block/" + name));
    }

    private void renderers(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MasterForge.PIGGYBACK_CARRIER.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(MasterForge.FANCY_FRAME_ENTITY.get(), FancyFrameRenderer::new);
        event.registerEntityRenderer(MasterForge.MODULAR_PROJECTILE.get(), ModularProjectileRenderer::new);
        event.registerEntityRenderer(MasterForge.GLOWBALL_PROJECTILE.get(),
            context -> new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(context, .8F, true));
        event.registerEntityRenderer(MasterForge.BLUE_SLIME.get(), BlueSlimeRenderer::new);
        event.registerBlockEntityRenderer(MasterForge.CASTING_ENTITY.get(), CastingRenderer::new);
        event.registerBlockEntityRenderer(MasterForge.FAUCET_ENTITY.get(), FaucetRenderer::new);
        event.registerBlockEntityRenderer(MasterForge.RACK_ENTITY.get(), RackRenderer::new);
        event.registerBlockEntityRenderer(MasterForge.SMELTERY_ENTITY.get(), SmelteryRenderer::new);
        event.registerBlockEntityRenderer(MasterForge.SEARED_TANK_ENTITY.get(), SearedTankRenderer::new);
        event.registerBlockEntityRenderer(MasterForge.TINKER_TANK_ENTITY.get(), TinkerTankRenderer::new);
        event.registerBlockEntityRenderer(MasterForge.FLUID_CHANNEL_ENTITY.get(), FluidChannelRenderer::new);
    }
    private void screens(RegisterMenuScreensEvent event) {
        event.register(MasterForge.WOODEN_HOPPER_MENU.get(), WoodenHopperScreen::new);
        event.register(MasterForge.PATTERN_CHEST_MENU.get(), PartStorageScreen::new);
        event.register(MasterForge.PART_CHEST_MENU.get(), PartStorageScreen::new);
        event.register(MasterForge.SMELTERY_MENU.get(), SmelteryScreen::new);
        event.register(MasterForge.SEARED_FURNACE_MENU.get(), SearedFurnaceScreen::new);
        event.register(MasterForge.TINKER_TANK_MENU.get(), TinkerTankScreen::new);
        event.register(MasterForge.STENCIL_MENU.get(), PartTableScreen::new);
        event.register(MasterForge.PART_BUILDER_MENU.get(), PartTableScreen::new);
        event.register(MasterForge.CRAFTING_STATION_MENU.get(), CraftingStationScreen::new);
        event.register(MasterForge.TOOL_STATION_MENU.get(), ToolStationScreen::new);
        event.register(MasterForge.TOOL_FORGE_MENU.get(), ToolStationScreen::new);
        event.register(MasterForge.ARMOR_FORGE_MENU.get(), ToolStationScreen::new);
    }
}
