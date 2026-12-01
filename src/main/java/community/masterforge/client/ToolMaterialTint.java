package community.masterforge.client;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import community.masterforge.MasterForge;
import community.masterforge.tool.Material;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

record ToolMaterialTint(int layer) implements ItemTintSource {
    static final MapCodec<ToolMaterialTint> CODEC = Codec.intRange(0, 3).fieldOf("layer")
        .xmap(ToolMaterialTint::new, ToolMaterialTint::layer);

    @Override public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
        var composition = stack.get(MasterForge.COMPOSITION.get());
        Material material = composition == null ? stack.getOrDefault(MasterForge.PACK_PART_MATERIAL.get(), stack.getOrDefault(MasterForge.BOLT_SHAFT.get(), Material.WOOD)) : switch(layer) {
            case 0 -> composition.handle();
            case 1 -> composition.binding();
            case 3 -> composition.fourth().orElse(composition.binding());
            default -> composition.head();
        };
        return material.color | 0xFF000000;
    }

    @Override public MapCodec<? extends ItemTintSource> type() { return CODEC; }
}
