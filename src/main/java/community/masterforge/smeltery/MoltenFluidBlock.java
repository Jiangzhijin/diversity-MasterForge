package community.masterforge.smeltery;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.InsideBlockEffectType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

final class MoltenFluidBlock extends LiquidBlock {
    private final boolean hot;

    MoltenFluidBlock(FlowingFluid fluid, Properties properties, boolean hot) {
        super(fluid, properties);
        this.hot = hot;
    }

    @Override protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
            InsideBlockEffectApplier effects, boolean precise) {
        super.entityInside(state, level, pos, entity, effects, precise);
        if(hot) {
            effects.apply(InsideBlockEffectType.CLEAR_FREEZE);
            effects.apply(InsideBlockEffectType.FIRE_IGNITE);
            effects.runAfter(InsideBlockEffectType.FIRE_IGNITE, hit -> hit.hurt(hit.level().damageSources().lava(), 4F));
        }
    }
}
