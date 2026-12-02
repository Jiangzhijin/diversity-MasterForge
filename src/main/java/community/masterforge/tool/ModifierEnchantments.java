package community.masterforge.tool;

import community.masterforge.MasterForge;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.enchanting.GetEnchantmentLevelEvent;

@EventBusSubscriber(modid = MasterForge.MOD_ID)
final class ModifierEnchantments {
    private ModifierEnchantments() {}

    @SubscribeEvent public static void apply(GetEnchantmentLevelEvent event) {
        var stack = event.getStack();
        if (stack.getOrDefault(MasterForge.BROKEN.get(), false)) return;
        var modifiers = stack.get(MasterForge.MODIFIERS.get());
        if (modifiers == null) return;
        if (stack.is(MasterForge.FORGED_BOOTS.get())) {
            int frostWalker = modifiers.points(ToolModifiers.Upgrade.FROST_WALKER);
            if (frostWalker > 0) enchant(event, Enchantments.FROST_WALKER, frostWalker);
            return;
        }
        if (!(stack.typeHolder().value() instanceof ModularTool tool)) return;
        if(modifiers.points(ToolModifiers.Upgrade.SILKTOUCH) > 0) {
            enchant(event, Enchantments.SILK_TOUCH, 1);
        }
        int luck = modifiers.fortuneLevel();
        if(luck > 0) {
            if(tool.type.mineable != null) enchant(event, Enchantments.FORTUNE, luck);
            if(tool.type.isMeleeWeapon()) enchant(event, Enchantments.LOOTING, luck);
        }
    }

    private static void enchant(GetEnchantmentLevelEvent event, ResourceKey<Enchantment> key, int level) {
        if(event.isTargetting(key)) event.getHolder(key).ifPresent(holder -> event.getEnchantments().upgrade(holder, level));
    }
}
