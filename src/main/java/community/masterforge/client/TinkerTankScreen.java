package community.masterforge.client;

import com.mojang.blaze3d.platform.InputConstants;
import community.masterforge.smeltery.TinkerTankMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluids;

final class TinkerTankScreen extends AbstractContainerScreen<TinkerTankMenu> {
    TinkerTankScreen(TinkerTankMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 122, 130);
    }

    private final int[] layerTop = new int[TinkerTankMenu.FLUID_SLOTS];
    private final int[] layerBottom = new int[TinkerTankMenu.FLUID_SLOTS];

    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        if(event.button() == InputConstants.MOUSE_BUTTON_LEFT && menu.capacity() > 0) {
            for(int slot = 0; slot < TinkerTankMenu.FLUID_SLOTS; slot++) {
                int height = layerBottom[slot] - layerTop[slot];
                if(height > 0 && isHovering(8, layerTop[slot], 106, height, event.x(), event.y())) {
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, slot);
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF626262);
        graphics.fill(leftPos + 1, topPos + 1, leftPos + imageWidth - 1, topPos + imageHeight - 1, 0xFFF1F1F1);
        graphics.fill(leftPos + 3, topPos + 3, leftPos + imageWidth - 3, topPos + imageHeight - 3, 0xFFC7C7C7);
        graphics.fill(leftPos + 8, topPos + 16, leftPos + 114, topPos + 122, 0xFF898989);
        if(menu.capacity() == 0) {
            graphics.textWithWordWrap(font, menu.diagnostic(), leftPos + 14, topPos + 26, 94, 0xFF642923, false);
            return;
        }
        java.util.Arrays.fill(layerBottom, 0);
        int total = 0;
        for(int slot = 0; slot < TinkerTankMenu.FLUID_SLOTS; slot++) total += menu.amount(slot);
        int bottom = 122;
        int used = 0;
        for(int slot = 0; slot < TinkerTankMenu.FLUID_SLOTS; slot++) {
            int amount = menu.amount(slot);
            if(amount == 0) continue;
            used += amount;
            int top = Math.max(16, Math.min(bottom - 1, 122 - (int)(106L * used / Math.max(menu.capacity(), total))));
            if(top >= bottom) break;
            layerTop[slot] = top;
            layerBottom[slot] = bottom;
            var fluid = menu.fluid(slot);
            var key = BuiltInRegistries.FLUID.getKey(fluid);
            var metal = community.masterforge.smeltery.MoltenFluids.metal(fluid);
            int color = metal != null ? metal.color : fluid == Fluids.WATER ? 0xFF417BCC : fluid == Fluids.LAVA ? 0xFFFF7734
                : 0xFF000000 | ((key.hashCode() & 0x007F7F7F) + 0x00404040);
            graphics.fill(leftPos + 8, topPos + top, leftPos + 114, topPos + bottom, color);
            if(fluid == Fluids.LAVA || metal != null) {
                graphics.enableScissor(leftPos + 8, topPos + top, leftPos + 114, topPos + bottom);
                var sprite = minecraft.getAtlasManager().get(metal == null ? MoltenGeometry.LAVA : MoltenGeometry.still(metal));
                for(int x = 8; x < 114; x += 16) for(int y = bottom - 16; y > top - 16; y -= 16) {
                    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, leftPos + x, topPos + y, 16, 16, metal == null ? 0xFFFFFFFF : MoltenGeometry.tint(metal));
                }
                graphics.disableScissor();
            }
            if(isHovering(8, top, 106, bottom - top, mouseX, mouseY)) {
                graphics.setComponentTooltipForNextFrame(font, java.util.List.of(
                    fluid.getFluidType().getDescription().copy().append(" · " + amount + " mB"),
                    Component.translatable("gui.masterforge.tank.prioritize")), mouseX, mouseY);
            }
            bottom = top;
        }
        for(int tick = 0; tick <= 10; tick++) {
            int y = topPos + 17 + tick * 104 / 10;
            graphics.fill(leftPos + 9, y, leftPos + (tick % 5 == 0 ? 33 : 15), y + 1, 0xFF494B52);
        }
        if(isHovering(8, 16, 106, 106, mouseX, mouseY) && mouseY < topPos + bottom) {
            graphics.setTooltipForNextFrame(Component.literal(total + " / " + menu.capacity() + " mB"), mouseX, mouseY);
        }
    }

    @Override protected void extractLabels(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.text(font, title, 8, 5, 0xFF383838, false);
    }
}
