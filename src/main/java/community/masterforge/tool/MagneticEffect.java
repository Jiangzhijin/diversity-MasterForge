package community.masterforge.tool;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;

public final class MagneticEffect extends MobEffect {
    public MagneticEffect() { super(MobEffectCategory.BENEFICIAL, 0xDDDDDD); }

    @Override public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 2 == 0;
    }

    @Override public boolean applyEffectTick(ServerLevel level, LivingEntity owner, int amplifier) {
        double range = 1.8 + 0.3 * (amplifier + 1);
        int moved = 0;
        for(ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, owner.getBoundingBox().inflate(range), ItemEntity::isAlive)) {
            drop.setDeltaMovement(drop.getDeltaMovement().add(owner.position().subtract(drop.position()).normalize().scale(0.07)));
            if(++moved >= 200) break;
        }
        int orbsMoved = 0;
        for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, owner.getBoundingBox().inflate(range), ExperienceOrb::isAlive)) {
            orb.setDeltaMovement(orb.getDeltaMovement().add(owner.position().subtract(orb.position()).normalize().scale(0.07)));
            if (++orbsMoved >= 200) break;
        }
        return true;
    }
}
