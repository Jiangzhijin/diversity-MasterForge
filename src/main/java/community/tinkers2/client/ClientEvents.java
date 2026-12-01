package community.tinkers2.client;

import community.tinkers2.Tinkers2;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@Mod(value = Tinkers2.MOD_ID, dist = Dist.CLIENT)
public final class ClientEvents {
    public ClientEvents(IEventBus bus) {
        community.tinkers2.guide.BookDefinition.setClientOpener(GuideBookScreen::open);
        bus.addListener(this::screens);
        bus.addListener(this::renderers);
        bus.addListener(this::fluidModels);
        bus.addListener(ArmorLayerTints::register);
        bus.addListener((net.neoforged.neoforge.client.event.RegisterSelectItemModelPropertyEvent event) ->
            event.register(net.minecraft.resources.Identifier.fromNamespaceAndPath(Tinkers2.MOD_ID, "part_skin"), PartSkin.TYPE));
        bus.addListener((net.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent event) ->
            event.register(net.minecraft.resources.Identifier.fromNamespaceAndPath(Tinkers2.MOD_ID, "bow_draw"), BowDraw.CODEC));
        bus.addListener((net.neoforged.neoforge.client.event.RegisterConditionalItemModelPropertyEvent event) -> {
            event.register(net.minecraft.resources.Identifier.fromNamespaceAndPath(Tinkers2.MOD_ID, "broken_tool"), BrokenToolModel.CODEC);
            event.register(net.minecraft.resources.Identifier.fromNamespaceAndPath(Tinkers2.MOD_ID, "tool_modifier"), ToolModifierModel.CODEC);
        });
        bus.addListener((net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.ItemTintSources event) ->
            event.register(net.minecraft.resources.Identifier.fromNamespaceAndPath(Tinkers2.MOD_ID, "tool_material"), ToolMaterialTint.CODEC));
    }

    private void fluidModels(net.neoforged.neoforge.client.event.RegisterFluidModelsEvent event) {
        var still = new net.minecraft.client.resources.model.sprite.Material(
            net.minecraft.resources.Identifier.fromNamespaceAndPath(Tinkers2.MOD_ID, "block/molten_metal"));
        var flowing = new net.minecraft.client.resources.model.sprite.Material(
            net.minecraft.resources.Identifier.fromNamespaceAndPath(Tinkers2.MOD_ID, "block/molten_metal_flow"));
        for(var metal : community.tinkers2.smeltery.Metal.values()) {
            if(metal == community.tinkers2.smeltery.Metal.WATER || metal == community.tinkers2.smeltery.Metal.LAVA
                || metal == community.tinkers2.smeltery.Metal.MILK) continue;
            var tint = net.neoforged.neoforge.client.fluid.FluidTintSources.constant(metal.color);
            boolean slime = community.tinkers2.smeltery.MoltenFluids.isIslandSlime(metal);
            var model = new net.minecraft.client.renderer.block.FluidModel.Unbaked(
                slime ? slimeTexture("slime_liquid") : still, slime ? slimeTexture("slime_liquid_flow") : flowing, null, tint);
            event.register(model, community.tinkers2.smeltery.MoltenFluids.source(metal),
                community.tinkers2.smeltery.MoltenFluids.flowing(metal));
        }
    }

    private static net.minecraft.client.resources.model.sprite.Material slimeTexture(String name) {
        return new net.minecraft.client.resources.model.sprite.Material(
            net.minecraft.resources.Identifier.fromNamespaceAndPath(Tinkers2.MOD_ID, "block/" + name));
    }

    private void renderers(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Tinkers2.PIGGYBACK_CARRIER.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(Tinkers2.FANCY_FRAME_ENTITY.get(), FancyFrameRenderer::new);
        event.registerEntityRenderer(Tinkers2.MODULAR_PROJECTILE.get(), ModularProjectileRenderer::new);
        event.registerEntityRenderer(Tinkers2.GLOWBALL_PROJECTILE.get(),
            context -> new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(context, .8F, true));
        event.registerEntityRenderer(Tinkers2.BLUE_SLIME.get(), BlueSlimeRenderer::new);
        event.registerBlockEntityRenderer(Tinkers2.CASTING_ENTITY.get(), CastingRenderer::new);
        event.registerBlockEntityRenderer(Tinkers2.FAUCET_ENTITY.get(), FaucetRenderer::new);
        event.registerBlockEntityRenderer(Tinkers2.RACK_ENTITY.get(), RackRenderer::new);
        event.registerBlockEntityRenderer(Tinkers2.SMELTERY_ENTITY.get(), SmelteryRenderer::new);
        event.registerBlockEntityRenderer(Tinkers2.SEARED_TANK_ENTITY.get(), SearedTankRenderer::new);
        event.registerBlockEntityRenderer(Tinkers2.TINKER_TANK_ENTITY.get(), TinkerTankRenderer::new);
        event.registerBlockEntityRenderer(Tinkers2.FLUID_CHANNEL_ENTITY.get(), FluidChannelRenderer::new);
    }
    private void screens(RegisterMenuScreensEvent event) {
        event.register(Tinkers2.WOODEN_HOPPER_MENU.get(), WoodenHopperScreen::new);
        event.register(Tinkers2.PATTERN_CHEST_MENU.get(), PartStorageScreen::new);
        event.register(Tinkers2.PART_CHEST_MENU.get(), PartStorageScreen::new);
        event.register(Tinkers2.SMELTERY_MENU.get(), SmelteryScreen::new);
        event.register(Tinkers2.SEARED_FURNACE_MENU.get(), SearedFurnaceScreen::new);
        event.register(Tinkers2.TINKER_TANK_MENU.get(), TinkerTankScreen::new);
        event.register(Tinkers2.STENCIL_MENU.get(), PartTableScreen::new);
        event.register(Tinkers2.PART_BUILDER_MENU.get(), PartTableScreen::new);
        event.register(Tinkers2.CRAFTING_STATION_MENU.get(), CraftingStationScreen::new);
        event.register(Tinkers2.TOOL_STATION_MENU.get(), ToolStationScreen::new);
        event.register(Tinkers2.TOOL_FORGE_MENU.get(), ToolStationScreen::new);
        event.register(Tinkers2.ARMOR_FORGE_MENU.get(), ToolStationScreen::new);
    }
}
