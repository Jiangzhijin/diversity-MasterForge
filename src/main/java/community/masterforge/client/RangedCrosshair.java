package community.masterforge.client;

import community.masterforge.MasterForge;
import community.masterforge.tool.ModularBow;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid = MasterForge.MOD_ID, value = Dist.CLIENT)
final class RangedCrosshair {
    private static final Identifier SQUARE = Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "textures/gui/crosshair/square.png");
    private static final Identifier T = Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "textures/gui/crosshair/t.png");
    private static final Identifier ATTACK_BACKGROUND = Identifier.withDefaultNamespace("hud/crosshair_attack_indicator_background");
    private static final Identifier ATTACK_PROGRESS = Identifier.withDefaultNamespace("hud/crosshair_attack_indicator_progress");

    private RangedCrosshair() {}

    @SubscribeEvent
    public static void render(RenderGuiLayerEvent.Pre event) {
        if(!VanillaGuiLayers.CROSSHAIR.equals(event.getName())) return;
        var client = Minecraft.getInstance();
        var player = client.player;
        if(player == null || player.isSpectator() || client.gui.hud.isHidden()
            || !client.options.getCameraType().isFirstPerson() || client.gui.screen() != null
            || client.debugEntries.isCurrentlyEnabled(DebugScreenEntries.THREE_DIMENSIONAL_CROSSHAIR)) return;
        ItemStack weapon = player.getUseItem();
        if(!(weapon.getItem() instanceof ModularBow)) weapon = player.getMainHandItem();
        if(!(weapon.getItem() instanceof ModularBow)) weapon = player.getOffhandItem();
        if(!(weapon.getItem() instanceof ModularBow bow) || weapon.getOrDefault(MasterForge.BROKEN.get(), false)) return;
        boolean crossbow = weapon.is(MasterForge.CROSSBOW.get());
        float charge = weapon == player.getUseItem() ? player.getTicksUsingItem() / (float)bow.drawTime(weapon) : 0F;
        if(crossbow && weapon.has(DataComponents.CHARGED_PROJECTILES)) charge = 1F;
        int spread = Math.round((1F - Math.clamp(charge, 0F, 1F)) * 25F);
        var graphics = event.getGuiGraphics();
        graphics.nextStratum();
        int x = graphics.guiWidth() / 2;
        int y = graphics.guiHeight() / 2;
        if(crossbow) drawCrossbow(graphics, x, y, spread);
        else drawBow(graphics, x, y, spread);
        if(client.options.attackIndicator().get() == AttackIndicatorStatus.CROSSHAIR) {
            float attack = player.getAttackStrengthScale(0F);
            if(attack < 1F) {
                graphics.blitSprite(RenderPipelines.CROSSHAIR, ATTACK_BACKGROUND, x - 8, y + 9, 16, 4);
                graphics.blitSprite(RenderPipelines.CROSSHAIR, ATTACK_PROGRESS, 16, 4, 0, 0, x - 8, y + 9,
                    (int)(attack * 17F), 4);
            }
        }
        event.setCanceled(true);
    }

    private static void drawBow(GuiGraphicsExtractor graphics, int x, int y, int spread) {
        graphics.blit(RenderPipelines.CROSSHAIR, SQUARE, x - 8 - spread, y - 8 - spread, 0, 0, 8, 8, 16, 16);
        graphics.blit(RenderPipelines.CROSSHAIR, SQUARE, x + spread, y - 8 - spread, 8, 0, 8, 8, 16, 16);
        graphics.blit(RenderPipelines.CROSSHAIR, SQUARE, x - 8 - spread, y + spread, 0, 8, 8, 8, 16, 16);
        graphics.blit(RenderPipelines.CROSSHAIR, SQUARE, x + spread, y + spread, 8, 8, 8, 8, 16, 16);
    }

    private static void drawCrossbow(GuiGraphicsExtractor graphics, int x, int y, int spread) {
        graphics.blit(RenderPipelines.CROSSHAIR, T, x, y - 7 - spread, 7, 0, 1, 7, 16, 16);
        graphics.blit(RenderPipelines.CROSSHAIR, T, x - 7 - spread, y, 0, 7, 7, 1, 16, 16);
        graphics.blit(RenderPipelines.CROSSHAIR, T, x + 1 + spread, y, 8, 7, 7, 1, 16, 16);
    }
}
