package community.masterforge.smeltery;

import community.masterforge.MasterForge;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

public final class SearedTankItem extends BlockItem {
    public SearedTankItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                          Consumer<Component> tooltip, TooltipFlag flags) {
        int stored = stack.getOrDefault(MasterForge.STORED_LAVA.get(), 0);
        if(stored > 0) tooltip.accept(Component.translatable("smeltery.masterforge.tank_amount", stored, SearedTankEntity.CAPACITY)
            .withStyle(ChatFormatting.GRAY));
    }
}
