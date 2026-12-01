package community.masterforge.client;

import community.masterforge.station.CraftingStationMenu;
import community.masterforge.station.StationTabs;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

final class CraftingStationScreen extends AbstractContainerScreen<CraftingStationMenu> {
    CraftingStationScreen(CraftingStationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176 + menu.mainX(), 166);
        titleLabelX += menu.mainX();
        inventoryLabelX += menu.mainX();
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return StationArt.clickTab(minecraft, menu.containerId, menu.stationTabs(), StationTabs.CRAFTING_STATION,
            leftPos + menu.mainX() + 4, topPos - 20, event) || super.mouseClicked(event, doubleClick);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float time) {
        super.extractBackground(g, mouseX, mouseY, time);
        int main = leftPos + menu.mainX();
        StationArt.tabs(g, main + 4, topPos - 20, menu.stationTabs(), StationTabs.CRAFTING_STATION);
        StationArt.draw(g, "blank", main, topPos, 0, 0, 176, 166);
        for(int i = 0; i < 10; i++) {
            var slot = menu.getSlot(i);
            StationArt.slot(g, leftPos + slot.x, topPos + slot.y);
        }
        g.text(font, Component.literal("→"), main + 97, topPos + 38, 0xFF555555, false);
        if(menu.chestSlots() > 0) {
            int height = 26 + 18 * (menu.chestSlots() / 9);
            g.fill(leftPos, topPos, leftPos + 176, topPos + height, 0xFFC6C6C6);
            g.outline(leftPos, topPos, 176, height, 0xFF555555);
            g.text(font, Component.translatable("container.chest"), leftPos + 8, topPos + 6, 0xFF404040, false);
            for(int i = 0; i < menu.chestSlots(); i++) {
                StationArt.slot(g, leftPos + 8 + i % 9 * 18, topPos + 18 + i / 9 * 18);
            }
        }
    }
}
