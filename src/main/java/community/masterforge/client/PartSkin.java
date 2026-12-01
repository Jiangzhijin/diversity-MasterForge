package community.masterforge.client;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import community.masterforge.MasterForge;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

record PartSkin() implements SelectItemModelProperty<String> {
    static final Type<PartSkin, String> TYPE = Type.create(MapCodec.unit(new PartSkin()), Codec.STRING);

    @Override
    public @Nullable String get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner,
                                int seed, ItemDisplayContext context) {
        var material = stack.get(MasterForge.PACK_PART_MATERIAL.get());
        return material == null ? null : material.id;
    }

    @Override
    public Codec<String> valueCodec() {
        return Codec.STRING;
    }

    @Override
    public Type<PartSkin, String> type() {
        return TYPE;
    }
}
