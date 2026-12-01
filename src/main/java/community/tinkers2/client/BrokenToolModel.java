package community.tinkers2.client;

import com.mojang.serialization.MapCodec;
import community.tinkers2.Tinkers2;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

record BrokenToolModel() implements ConditionalItemModelProperty {
    static final MapCodec<BrokenToolModel> CODEC = MapCodec.unit(new BrokenToolModel());

    @Override
    public boolean get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed, ItemDisplayContext context) {
        return stack.getOrDefault(Tinkers2.BROKEN.get(), false);
    }

    @Override
    public MapCodec<BrokenToolModel> type() {
        return CODEC;
    }
}
