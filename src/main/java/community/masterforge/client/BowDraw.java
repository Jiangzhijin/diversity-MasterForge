package community.masterforge.client;

import com.mojang.serialization.MapCodec;
import community.masterforge.tool.ModularBow;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

record BowDraw() implements RangeSelectItemModelProperty {
    static final MapCodec<BowDraw> CODEC = MapCodec.unit(new BowDraw());

    @Override
    public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        var entity = owner == null ? null : owner.asLivingEntity();
        if(entity == null || entity.getUseItem() != stack || !(stack.getItem() instanceof ModularBow bow)) return 0;
        return Math.max(.01F, entity.getTicksUsingItem() / (float)bow.drawTime(stack));
    }

    @Override public MapCodec<BowDraw> type() { return CODEC; }
}
