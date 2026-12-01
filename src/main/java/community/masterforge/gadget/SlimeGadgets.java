package community.masterforge.gadget;

import community.masterforge.MasterForge;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = MasterForge.MOD_ID)
public final class SlimeGadgets {
    private SlimeGadgets() {}

    public static final class Boots extends Item {
        public Boots(Properties properties, String color) {
            super(properties.stacksTo(1).component(DataComponents.EQUIPPABLE,
                Equippable.builder(EquipmentSlot.FEET).setEquipSound(net.minecraft.core.Holder.direct(SoundEvents.SLIME_BLOCK_PLACE))
                    .setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "slime_boots_" + color)))
                    .setDamageOnHurt(false).build()));
        }
    }

    public static final class Sling extends Item {
        private static final int USE_DURATION = 72000;

        public Sling(Properties properties) {
            super(properties.stacksTo(1));
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            player.startUsingItem(hand);
            return InteractionResult.CONSUME;
        }

        @Override
        public ItemUseAnimation getUseAnimation(ItemStack stack) {
            return ItemUseAnimation.BOW;
        }

        @Override
        public int getUseDuration(ItemStack stack, LivingEntity entity) {
            return USE_DURATION;
        }

        @Override
        public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remaining) {
            int held = USE_DURATION - remaining;
            if(!(entity instanceof Player player) || held <= 0 || !player.onGround() || player.isPassenger()
                || player.pick(player.blockInteractionRange(), 1F, false).getType() != HitResult.Type.BLOCK) return false;
            float draw = held / 20F;
            double speed = Math.min(6D, (draw * draw + 2D * draw) * 4D / 3D);
            var look = player.getLookAngle();
            player.setDeltaMovement(player.getDeltaMovement().add(-look.x * speed, -look.y * speed / 3D, -look.z * speed));
            player.needsSync = true;
            if(!level.isClientSide()) {
                player.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));
                player.playSound(SoundEvents.SLIME_JUMP, 1F, .8F);
            }
            return true;
        }
    }

    @SubscribeEvent
    public static void protectLanding(LivingFallEvent event) {
        var entity = event.getEntity();
        if(!(entity.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof Boots)) return;
        if(entity.isSuppressingBounce()) {
            event.setDamageMultiplier(event.getDamageMultiplier() * .2F);
        } else if(event.getDistance() > 2D) {
            event.setDamageMultiplier(0F);
            Vec3 movement = entity.getDeltaMovement();
            if(entity.onGround() && movement.y < -.08D) {
                entity.setData(MasterForge.SLIME_BOUNCE.get(), -movement.y * .9D);
            }
        }
    }

    @SubscribeEvent
    public static void bounceAfterCollision(EntityTickEvent.Post event) {
        if(!(event.getEntity() instanceof LivingEntity entity) || !entity.hasData(MasterForge.SLIME_BOUNCE.get())) return;
        double bounce = entity.removeData(MasterForge.SLIME_BOUNCE.get());
        if(entity.getDeltaMovement().y < bounce) {
            entity.setDeltaMovement(entity.getDeltaMovement().with(net.minecraft.core.Direction.Axis.Y, bounce));
            entity.setOnGround(false);
            if(!(entity instanceof Player) || entity.level().isClientSide()) entity.needsSync = true;
        }
    }
}
