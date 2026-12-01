package community.masterforge.client;

import community.masterforge.MasterForge;
import community.masterforge.station.ToolStationMenu;
import community.masterforge.tool.ToolType;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.Rect2i;
import java.util.List;
import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Items;

public final class ToolStationScreen extends AbstractContainerScreen<ToolStationMenu> {
    private int selectorHeight;

    public ToolStationScreen(ToolStationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 174);
    }

    @Override protected void init() {
        super.init();
        var name = new net.minecraft.client.gui.components.EditBox(font, leftPos + 70, topPos + 7, 98, 12,
            Component.translatable("gui.masterforge.station.name"));
        name.setBordered(false);
        name.setMaxLength(50);
        name.setResponder(value -> net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(
            new community.masterforge.station.StationNamePayload(menu.containerId, value)));
        addRenderableWidget(name);
        if (menu.armorForge()) return;
        var types = ToolType.values();
        int visible = 0;
        for(int i = 0; i <= ToolStationMenu.LAST_ARMOR_MODE; i++) {
            if(i > 0 && i <= types.length && types[i - 1].requiresForge() && !menu.forge()) continue;
            int mode = i;
            int position = visible++;
            var stack = i == 0 ? Items.IRON_INGOT.getDefaultInstance() : i >= ToolStationMenu.FIRST_ARMOR_MODE
                ? ToolStationMenu.armorIcon(i) : MasterForge.toolItem(types[i - 1]).getDefaultInstance();
            var icon = switch (mode - ToolStationMenu.FIRST_ARMOR_MODE) {
                case 0 -> Items.IRON_HELMET.getDefaultInstance();
                case 1 -> Items.IRON_CHESTPLATE.getDefaultInstance();
                case 2 -> Items.IRON_LEGGINGS.getDefaultInstance();
                case 3 -> Items.IRON_BOOTS.getDefaultInstance();
                default -> stack;
            };
            Component label = i == 0 ? Component.translatable("gui.masterforge.station.repair") : stack.getHoverName();
            var button = Button.builder(label, b -> {
                if(menu.clickMenuButton(minecraft.player, mode)) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, mode);
            }).bounds(leftPos - 108 + position % 5 * 22,
                topPos + 9 + position / 5 * 22, 18, 18).build(builder -> new Button(builder) {
                @Override protected void extractContents(GuiGraphicsExtractor g, int x, int y, float tick) {
                    int row = menu.forge() ? 198 : 180;
                    StationArt.choiceAt(g, getX(), getY(), menu.mode() == mode, isHoveredOrFocused(), row);
                    StationArt.draw(g, "toolstation", getX(), getY() - 2, menu.forge() ? 36 : 18, 176, 18, 2);
                    if(mode == 0) StationArt.draw(g, "icons", getX(), getY(), 54, 0, 18, 18);
                    else g.item(icon, getX() + 1, getY() + 1);
                }
            });
            button.setTooltip(Tooltip.create(label));
            addRenderableWidget(button);
        }
        selectorHeight = 27 + ((visible - 1) / 5) * 22;
    }

    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        return (!menu.armorForge() && StationArt.clickTab(minecraft, menu.containerId, menu.stationTabs(), menu.activeTab(),
            leftPos + 4, topPos - 20, event)) || super.mouseClicked(event, doubleClick);
    }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float tick) {
        super.extractBackground(g, mouseX, mouseY, tick);
        if (!menu.armorForge()) StationArt.tabs(g, leftPos + 4, topPos - 20, menu.stationTabs(), menu.activeTab());
        StationArt.draw(g, "toolstation", leftPos, topPos, 0, 0, 176, 174);
        for(int i = 0; i < menu.visibleInputCount(); i++) {
            var slot = menu.getSlot(i);
            StationArt.slot(g, leftPos + slot.x, topPos + slot.y);
        }
        int beamY = menu.forge() ? 187 : 180;
        if (!menu.armorForge()) StationArt.draw(g, "toolstation", leftPos - 110, topPos, 0, beamY, 110, 7);
        var stack = previewTool();
        if(stack.getItem() instanceof community.masterforge.tool.ModularTool) {
            StationArt.infoPanel(g, leftPos + 179, topPos + 8, panelWidth(), menu.forge());
            StationArt.draw(g, "toolstation", leftPos + 179, topPos, 0, beamY, panelWidth(), 7);
            g.textWithWordWrap(font, stack.getHoverName(), leftPos + 186, topPos + 17, panelWidth() - 14, 0xFFF4DB9A, false);
            g.text(font, Component.translatable("tooltip.masterforge.durability",
                stack.getMaxDamage() - stack.getDamageValue(), stack.getMaxDamage()),
                leftPos + 186, topPos + 30, 0xFFFFFFFF, false);
            var composition = stack.get(MasterForge.COMPOSITION.get());
            if(composition != null) {
                var modifiers = community.masterforge.tool.ToolModifiers.of(stack);
                g.textWithWordWrap(font, modifiers.slots(stack, composition), leftPos + 186, topPos + 44, panelWidth() - 14, 0xFFFFFFFF, false);
                var details = new java.util.ArrayList<Component>();
                modifiers.addTooltips(details::add);
                community.masterforge.tool.MaterialTraits.addTooltips(stack, composition, details::add);
                if(!details.isEmpty()) {
                    g.textWithWordWrap(font, details.getFirst(), leftPos + 186, topPos + 66, panelWidth() - 14, 0xFFFFFFFF, false);
                    if(isHovering(179, 44, panelWidth(), 40, mouseX, mouseY)) {
                        g.setComponentTooltipForNextFrame(font, details, mouseX, mouseY);
                    }
                }
            }
        }
        if (menu.armorForge() || menu.armorMode()) {
            StationArt.infoPanel(g, leftPos + 179, topPos + 8, panelWidth(), true);
            StationArt.draw(g, "toolstation", leftPos + 179, topPos, 0, beamY, panelWidth(), 7);
            var label = stack.isEmpty() && menu.armorMode() ? ToolStationMenu.armorIcon(menu.mode()).getHoverName()
                : stack.isEmpty() ? Component.translatable("screen.masterforge.forge_armor") : stack.getHoverName();
            g.textWithWordWrap(font, label, leftPos + 186, topPos + 17, panelWidth() - 14, 0xFFF4DB9A, false);
            g.textWithWordWrap(font, Component.translatable(menu.armorMode() ? "screen.masterforge.armor_parts_hint" : "screen.masterforge.forge_armor_hint"),
                leftPos + 186, topPos + 46, panelWidth() - 14, 0xFFFFFFFF, false);
        }
        if(menu.mode() > 0) {
            ToolType type = menu.armorMode() ? null : ToolType.values()[menu.mode() - 1];
            if(stack.isEmpty() && type != null) {
                StationArt.infoPanel(g, leftPos + 179, topPos + 8, panelWidth(), menu.forge());
                StationArt.draw(g, "toolstation", leftPos + 179, topPos, 0, beamY, panelWidth(), 7);
                g.text(font, MasterForge.toolItem(type).getDefaultInstance().getHoverName(), leftPos + 186, topPos + 17, 0xFFF4DB9A, false);
                g.textWithWordWrap(font, Component.translatable("gui.masterforge.station.tool." + type.id),
                    leftPos + 186, topPos + 34, panelWidth() - 14, 0xFFFFFFFF, false);
            }
            var kinds = type == null ? community.masterforge.tool.ModularArmor.PARTS : type.parts;
            for(int i = 0; i < menu.visibleInputCount(); i++) {
                var slot = menu.getSlot(i);
                if(!slot.hasItem()) {
                    var texture = Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "textures/gui/parts/" + kinds.get(i).id() + ".png");
                    g.blit(RenderPipelines.GUI_TEXTURED, texture, leftPos + slot.x, topPos + slot.y,
                        0, 0, 16, 16, 16, 16, 0xBFFFFFFF);
                }
            }
        }
    }

    public List<Rect2i> jeiExtraAreas() {
        var areas = new java.util.ArrayList<Rect2i>();
        if (!menu.armorForge()) areas.add(new Rect2i(leftPos - 110, topPos, 110, selectorHeight));
        if(menu.armorForge() || menu.mode() != 0 || !previewTool().isEmpty()) {
            areas.add(new Rect2i(leftPos + 179, topPos, panelWidth(), 90));
        }
        return areas;
    }

    private int panelWidth() { return Math.clamp(width - leftPos - 179, 80, 125); }

    private net.minecraft.world.item.ItemStack previewTool() {
        var output = menu.getSlot(menu.inputCount()).getItem();
        if(!output.isEmpty() || menu.mode() != 0) return output;
        for(int slot = 0; slot < menu.visibleInputCount(); slot++) {
            var input = menu.getSlot(slot).getItem();
            if(input.getItem() instanceof community.masterforge.tool.ModularTool) return input;
        }
        return net.minecraft.world.item.ItemStack.EMPTY;
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int x, int y) {
        g.text(font, title, 8, 7, 0xFF404040, false);
        g.text(font, playerInventoryTitle, 8, 80, 0xFF404040, false);
    }
}
