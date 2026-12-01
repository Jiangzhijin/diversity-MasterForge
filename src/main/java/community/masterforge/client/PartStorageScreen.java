package community.masterforge.client;

import community.masterforge.parts.PartStorageMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

final class PartStorageScreen extends AbstractContainerScreen<PartStorageMenu> {
    PartStorageScreen(PartStorageMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 166);
    }

    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        return StationArt.clickTab(minecraft, menu.containerId, menu.stationTabs(), menu.patterns() ? 3 : 4,
            leftPos + 4, topPos - 20, event) || super.mouseClicked(event, doubleClick);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float tick) {
        super.extractBackground(g, mouseX, mouseY, tick);
        StationArt.tabs(g, leftPos + 4, topPos - 20, menu.stationTabs(), menu.patterns() ? 3 : 4);
        StationArt.draw(g, "blank", leftPos, topPos, 0, 0, 176, 166);
        for(int i = 0; i < 27; i++) {
            var slot = menu.getSlot(i);
            StationArt.slot(g, leftPos + slot.x, topPos + slot.y);
        }
    }
}
