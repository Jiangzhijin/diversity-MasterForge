package community.tinkers2.client;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import community.tinkers2.Tinkers2;
import community.tinkers2.tool.Material;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

record ToolMaterialTint(int layer) implements ItemTintSource {
    static final MapCodec<ToolMaterialTint> CODEC = Codec.intRange(0, 3).fieldOf("layer")
        .xmap(ToolMaterialTint::new, ToolMaterialTint::layer);

    @Override public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
        var composition = stack.get(Tinkers2.COMPOSITION.get());
        Material material = composition == null ? stack.getOrDefault(Tinkers2.PACK_PART_MATERIAL.get(), stack.getOrDefault(Tinkers2.BOLT_SHAFT.get(), Material.WOOD)) : switch(layer) {
            case 0 -> composition.handle();
            case 1 -> composition.binding();
            case 3 -> composition.fourth().orElse(composition.binding());
            default -> composition.head();
        };
        return material.color | 0xFF000000;
    }

    @Override public MapCodec<? extends ItemTintSource> type() { return CODEC; }
}
