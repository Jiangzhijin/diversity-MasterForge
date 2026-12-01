package community.masterforge.gadget;

import community.masterforge.MasterForge;
import community.masterforge.tool.ModifierGlowBlock;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public final class Glowball extends ThrowableItemProjectile {
    public Glowball(EntityType<Glowball> type, Level level) {
        super(type, level);
    }

    private Glowball(Level level, LivingEntity owner, ItemStack stack) {
        super(MasterForge.GLOWBALL_PROJECTILE.get(), owner, level, stack);
    }

    private Glowball(Level level, Position pos, ItemStack stack) {
        super(MasterForge.GLOWBALL_PROJECTILE.get(), pos.x(), pos.y(), pos.z(), level, stack);
    }

    @Override
    protected Item getDefaultItem() {
        return MasterForge.GLOWBALL.get();
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if(!(level() instanceof ServerLevel level)) return;
        if(hit instanceof BlockHitResult block) {
            var side = block.getDirection();
            ModifierGlowBlock.place(level, block.getBlockPos().relative(side), side.getOpposite(), getOwner());
        } else if(hit instanceof EntityHitResult target) {
            ModifierGlowBlock.place(level, target.getEntity().blockPosition(), Direction.DOWN, getOwner());
        }
        discard();
    }

    public static final class ThrowableItem extends Item implements ProjectileItem {
        public ThrowableItem(Properties properties) {
            super(properties.stacksTo(16));
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            var stack = player.getItemInHand(hand);
            if(level instanceof ServerLevel server) {
                Projectile.spawnProjectileFromRotation(Glowball::new, server, stack, player, 0F, 1.5F, 1F);
                level.playSound(null, player.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, .5F, 1.15F);
                player.awardStat(Stats.ITEM_USED.get(this));
                stack.consume(1, player);
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public Projectile asProjectile(Level level, Position pos, ItemStack stack, Direction direction) {
            return new Glowball(level, pos, stack);
        }
    }
}
