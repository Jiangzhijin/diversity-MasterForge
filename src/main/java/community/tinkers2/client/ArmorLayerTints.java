package community.tinkers2.client;

import community.tinkers2.Tinkers2;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

final class ArmorLayerTints implements IClientItemExtensions {
    static void register(RegisterClientExtensionsEvent event) {
        event.registerItem(new ArmorLayerTints(), Tinkers2.FORGED_HELMET.get(), Tinkers2.FORGED_CHESTPLATE.get(),
            Tinkers2.FORGED_LEGGINGS.get(), Tinkers2.FORGED_BOOTS.get());
    }

    @Override
    public int getArmorLayerTintColor(ItemStack stack, EquipmentClientInfo.Layer layer, int index, int fallbackColor) {
        var parts = stack.get(Tinkers2.COMPOSITION.get());
        if (parts != null && layer.textureId().getNamespace().equals(Tinkers2.MOD_ID)) {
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
