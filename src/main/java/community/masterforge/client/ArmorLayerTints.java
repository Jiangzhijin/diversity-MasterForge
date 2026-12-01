package community.masterforge.client;

import community.masterforge.MasterForge;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

final class ArmorLayerTints implements IClientItemExtensions {
    static void register(RegisterClientExtensionsEvent event) {
        event.registerItem(new ArmorLayerTints(), MasterForge.FORGED_HELMET.get(), MasterForge.FORGED_CHESTPLATE.get(),
            MasterForge.FORGED_LEGGINGS.get(), MasterForge.FORGED_BOOTS.get());
    }

    @Override
    public int getArmorLayerTintColor(ItemStack stack, EquipmentClientInfo.Layer layer, int index, int fallbackColor) {
        var parts = stack.get(MasterForge.COMPOSITION.get());
        if (parts != null && layer.textureId().getNamespace().equals(MasterForge.MOD_ID)) {
            return switch (layer.textureId().getPath()) {
                case "forged_core" -> parts.head().color | 0xFF000000;
                case "forged_plate" -> parts.binding().color | 0xFF000000;
                case "forged_trim" -> parts.handle().color | 0xFF000000;
                default -> IClientItemExtensions.super.getArmorLayerTintColor(stack, layer, index, fallbackColor);
            };
        }
        return IClientItemExtensions.super.getArmorLayerTintColor(stack, layer, index, fallbackColor);
    }
}
