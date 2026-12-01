package community.masterforge.tool;

import community.masterforge.MasterForge;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;

@EventBusSubscriber(modid = MasterForge.MOD_ID)
final class WeaponActions {
    private static final Identifier PAN_CHARGE = Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "pan_charge");

    private WeaponActions() {}

    static InteractionResult startCharge(Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    static InteractionResult dodge(Player player, InteractionHand hand, ItemStack stack) {
        if(!player.onGround() || player.isFallFlying()) return InteractionResult.PASS;
        if(hand == InteractionHand.MAIN_HAND && player.getOffhandItem().has(DataComponents.BLOCKS_ATTACKS)) {
            return InteractionResult.PASS;
        }
        Vec3 look = player.getLookAngle();
        player.setDeltaMovement(-look.x * .5, player.getDeltaMovement().y + .32, -look.z * .5);
        player.needsSync = true;
        if(!player.level().isClientSide()) {
            player.causeFoodExhaustion(.1F);
            player.getCooldowns().addCooldown(stack, 4);
        }
        return InteractionResult.SUCCESS;
    }

    static boolean lunge(LivingEntity user, ItemStack stack, int ticks) {
        if(ticks <= 5 || user.isFallFlying()) return false;
        if(user instanceof Player player && !player.level().isClientSide()) {
            player.causeFoodExhaustion(.2F);
            player.getCooldowns().addCooldown(stack, 3);
        }
        user.setSprinting(true);
        Vec3 look = user.getLookAngle();
        double speed = Math.min(.925, ticks * .05);
        user.setDeltaMovement(look.x * speed, user.getDeltaMovement().y + Math.min(.56, .2 + .02 * ticks), look.z * speed);
        user.needsSync = true;
        return true;
    }

    static boolean swingPan(Level level, LivingEntity user, int ticks) {
        if(!(level instanceof ServerLevel server) || !(user instanceof Player player) || ticks <= 0) return false;
        var eye = user.getEyePosition();
        var look = user.getLookAngle();
        HitResult blockHit = user.pick(3.2, 1F, false);
        double reach = blockHit.getType() == HitResult.Type.MISS ? 3.2 : eye.distanceTo(blockHit.getLocation());
        Vec3 delta = look.scale(reach);
        var hit = ProjectileUtil.getEntityHitResult(user, eye, eye.add(delta), user.getBoundingBox().expandTowards(delta).inflate(1),
            target -> target.isPickable() && target.isAttackable() && !target.isSpectator(), reach * reach);
        if(hit == null) return false;
        Entity target = hit.getEntity();
        if(target instanceof Player other && !player.canHarmPlayer(other)) return false;
        float charge = Math.min(1F, ticks / 30F);
        var attack = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if(attack == null) return false;
        attack.addTransientModifier(new AttributeModifier(PAN_CHARGE, charge * 5F, AttributeModifier.Operation.ADD_VALUE));
        boolean ignite = charge >= 1F && !target.isOnFire();
        int before = target.getRemainingFireTicks();
        try {
            if(ignite) target.igniteForSeconds(1F);
            player.attack(target);
        } finally {
            attack.removeModifier(PAN_CHARGE);
            if(ignite && target.isAlive() && target.getRemainingFireTicks() <= 20) target.setRemainingFireTicks(before);
        }
        double power = .1 + 2.5 * charge * charge;
        target.push(look.x * power, look.y * power / 3 + .1 + .4 * charge, look.z * power);
        target.needsSync = true;
        server.playSound(null, user.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, .5F, 1.3F);
        return true;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void reflect(ProjectileImpactEvent event) {
        if(event.getProjectile().level().isClientSide()
            || !(event.getRayTraceResult() instanceof EntityHitResult hit)
            || !(hit.getEntity() instanceof Player player)) return;
        ItemStack sign = player.getItemBlockingWith();
        if(sign == null || !sign.is(MasterForge.BATTLE_SIGN.get()) || sign.getOrDefault(MasterForge.BROKEN.get(), false)) return;
        var projectile = event.getProjectile();
        if(!(projectile instanceof AbstractArrow)
            && !(projectile instanceof net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile)) return;
        var velocity = projectile.getDeltaMovement();
        if(projectile.getOwner() == player || player.getLookAngle().dot(velocity.normalize()) > -.1) return;
        if(!projectile.deflect(ProjectileDeflection.AIM_DEFLECT, player, EntityReference.<Entity>of(player), true, velocity.length() + .2)) return;
        event.setCanceled(true);
        int wear = projectile instanceof AbstractArrow
            ? (int)Math.ceil(velocity.length() * 2) : 2;
        sign.hurtAndBreak(Math.max(1, wear), player, player.getUsedItemHand().asEquipmentSlot());
        player.playSound(SoundEvents.SHIELD_BLOCK.value(), 1F, 1F);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void shieldStrike(LivingShieldBlockEvent event) {
        if(!event.getBlocked() || event.getBlockedDamage() <= 0F || !(event.getEntity() instanceof Player player)) return;
        var sign = player.getItemBlockingWith();
        var source = event.getDamageSource();
        if(sign == null || !sign.is(MasterForge.BATTLE_SIGN.get()) || sign.getOrDefault(MasterForge.BROKEN.get(), false)
            || source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypeTags.IS_EXPLOSION)
            || source.is(net.minecraft.world.damagesource.DamageTypes.THORNS)
            || !(source.getDirectEntity() instanceof LivingEntity attacker) || attacker == player
            || !(player.level() instanceof ServerLevel level)) return;
        attacker.hurtServer(level, level.damageSources().thorns(player), event.getBlockedDamage() * .5F);
    }
}
