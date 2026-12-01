package community.masterforge.tool;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class UndeadSoilBlock extends Block {
    private final boolean consecrated;

    public UndeadSoilBlock(Properties properties, boolean consecrated) {
        super(properties);
        this.consecrated = consecrated;
    }

    @Override public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        super.stepOn(level, pos, state, entity);
        if(!(level instanceof ServerLevel server) || !(entity instanceof Mob mob)
            || !mob.typeHolder().is(EntityTypeTags.SENSITIVE_TO_SMITE)) return;
        if(consecrated) {
            mob.hurtServer(server, level.damageSources().magic(), 1F);
            mob.igniteForSeconds(1);
        } else {
            mob.heal(1F);
        }
    }
}
