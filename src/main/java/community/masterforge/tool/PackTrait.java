package community.masterforge.tool;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import community.masterforge.MasterForge;
import java.util.stream.Stream;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

public record PackTrait(String name, String description, String trigger, String condition, String effect, int strength) {
    public static final Codec<PackTrait> CODEC = RecordCodecBuilder.create(fields -> fields.group(
        Codec.STRING.fieldOf("name").forGetter(PackTrait::name),
        Codec.STRING.fieldOf("description").forGetter(PackTrait::description),
        Codec.STRING.fieldOf("trigger").forGetter(PackTrait::trigger),
        Codec.STRING.fieldOf("condition").forGetter(PackTrait::condition),
        Codec.STRING.fieldOf("effect").forGetter(PackTrait::effect),
        Codec.intRange(1, 600).fieldOf("strength").forGetter(PackTrait::strength)
    ).apply(fields, PackTrait::new));

    public net.minecraft.network.chat.MutableComponent tooltip() {
        return Component.literal(name + " · ").append(effect.equals("vein")
            ? Component.translatable("tooltip.masterforge.vein_limit", VEIN_LIMIT) : Component.literal(description));
    }

    static Stream<PackTrait> of(ToolComposition parts) {
        return Stream.concat(Stream.of(parts.head(), parts.handle(), parts.binding()), parts.fourth().stream())
            .distinct().flatMap(Material::packTraits);
    }

    private static Stream<PackTrait> worn(LivingEntity owner) {
        return java.util.Arrays.stream(ModularArmor.SLOTS).map(owner::getItemBySlot)
            .filter(stack -> stack.getItem() instanceof ModularArmor
                && !stack.getOrDefault(MasterForge.BROKEN.get(), false))
            .map(stack -> stack.get(MasterForge.COMPOSITION.get())).filter(java.util.Objects::nonNull)
            .flatMap(PackTrait::of);
    }

    static void guard(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
        if (event.getAmount() <= 0 || event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        var wearer = event.getEntity();
        var held = wearer.getMainHandItem();
        var parts = held.get(MasterForge.COMPOSITION.get());
        var equipped = parts == null || !(held.getItem() instanceof ModularTool) || held.getOrDefault(MasterForge.BROKEN.get(), false)
            ? worn(wearer) : Stream.concat(worn(wearer), of(parts));
        var applicable = equipped.distinct().filter(trait -> trait.trigger.equals("guard"))
            .filter(trait -> trait.matchesDamage(event)).toList();
        int protection = applicable.stream().filter(trait -> trait.effect.equals("guard"))
            .mapToInt(PackTrait::strength).max().orElse(0);
        int boundedProtection = Math.clamp(protection, 0, 80);
        if (boundedProtection > 0) event.setAmount(event.getAmount() * (1F - boundedProtection / 100F));
        var attacker = event.getSource().getEntity() instanceof LivingEntity entity ? entity : null;
        applicable.forEach(trait -> trait.apply(wearer, attacker));
    }

    private boolean matchesDamage(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
        var damage = event.getSource();
        if (condition.startsWith("#")) {
            return damage.is(TagKey.create(Registries.DAMAGE_TYPE, Identifier.parse(condition.substring(1))));
        }
        if (condition.equals("melee")) {
            return damage.isDirect() && damage.getEntity() instanceof LivingEntity;
        }
        if (condition.equals("magic")) {
            return damage.is(net.minecraft.world.damagesource.DamageTypes.MAGIC)
                || damage.is(net.minecraft.world.damagesource.DamageTypes.INDIRECT_MAGIC);
        }
        return matches(event.getEntity(), null, damage.getEntity() instanceof LivingEntity attacker ? attacker : null);
    }

    private boolean matches(LivingEntity owner, BlockState state, LivingEntity target) {
        return switch (condition) {
            case "always" -> true;
            case "water" -> owner.isInWater();
            case "airborne" -> !owner.onGround() && !owner.isInWater();
            case "dark" -> owner.level().getMaxLocalRawBrightness(owner.blockPosition()) <= 7;
            case "deep" -> owner.getY() < 0;
            case "nether" -> owner.level().dimension() == net.minecraft.world.level.Level.NETHER;
            case "end" -> owner.level().dimension() == net.minecraft.world.level.Level.END;
            case "hurt" -> owner.getHealth() <= owner.getMaxHealth() / 2;
            case "burning" -> owner.isOnFire();
            case "crouching" -> owner.isShiftKeyDown();
            case "sprinting" -> owner.isSprinting();
            case "undead" -> target != null && target.getType().builtInRegistryHolder().is(net.minecraft.tags.EntityTypeTags.UNDEAD);
            case "arthropod" -> target != null && target.getType().builtInRegistryHolder().is(net.minecraft.tags.EntityTypeTags.ARTHROPOD);
            case "wet_target" -> target != null && target.isInWaterOrRain();
            case "wounded_target" -> target != null && target.getHealth() <= target.getMaxHealth() / 2;
            default -> state != null && Stream.of(condition.split(",")).anyMatch(key ->
                key.startsWith("#")
                    ? state.is(TagKey.create(Registries.BLOCK, Identifier.parse(key.substring(1))))
                    : state.is(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(Identifier.parse(key))));
        };
    }

    static float speed(ToolComposition parts, Player owner, BlockState state) {
        return (float)Stream.concat(of(parts), worn(owner)).distinct().filter(trait -> trait.trigger.equals("speed") && trait.matches(owner, state, null))
            .mapToDouble(PackTrait::strength).max().orElse(0) / 100;
    }

    private static final int VEIN_LIMIT = 320;
    private static final ThreadLocal<Boolean> BREAKING_VEIN = ThreadLocal.withInitial(() -> false);

    private static void vein(LivingEntity owner, BlockDropsEvent event) {
        int limit = VEIN_LIMIT;
        if (!(owner instanceof net.minecraft.server.level.ServerPlayer player) || !player.isShiftKeyDown()
            || BREAKING_VEIN.get() || player.isCreative()) return;
        var level = event.getLevel();
        var block = event.getState().getBlock();
        var held = owner.getMainHandItem();
        if (held != event.getTool() && !held.is(event.getTool().getItem())) return;
        var frontier = new java.util.ArrayDeque<net.minecraft.core.BlockPos>();
        var visited = new java.util.HashSet<net.minecraft.core.BlockPos>();
        frontier.add(event.getPos());
        visited.add(event.getPos());
        BREAKING_VEIN.set(true);
        try {
            while (!frontier.isEmpty() && limit > 0) {
                var pos = frontier.removeFirst();
                for (var direction : Direction.values()) {
                    if (limit == 0 || held != owner.getMainHandItem() || held.getOrDefault(MasterForge.BROKEN.get(), false)) return;
                    var next = pos.relative(direction);
                    if (!visited.add(next) || !level.hasChunkAt(next) || !level.mayInteract(player, next)) continue;
                    var state = level.getBlockState(next);
                    if (!state.is(block) || !state.canHarvestBlock(level, next, player)
                        || state.getDestroySpeed(level, next) < 0) continue;
                    if (player.gameMode.destroyBlock(next) && !level.getBlockState(next).is(block)) {
                        limit--;
                        frontier.addLast(next);
                    }
                }
            }
        } finally {
            BREAKING_VEIN.remove();
        }
    }

    static void mined(ToolComposition parts, LivingEntity owner, BlockDropsEvent event) {
        if (event.getState().requiresCorrectToolForDrops() && !event.getTool().isCorrectToolForDrops(event.getState())) return;
        var applicable = Stream.concat(of(parts), worn(owner)).distinct()
            .filter(trait -> trait.trigger.equals("mine") && trait.matches(owner, event.getState(), null)).toList();
        applicable.forEach(trait -> {
            switch (trait.effect) {
                case "vein" -> { }
                case "menril" -> {
                    var held = owner.getMainHandItem();
                    if (held.getItem() instanceof ModularTool && parts.equals(held.get(MasterForge.COMPOSITION.get()))
                        && !held.getOrDefault(MasterForge.BROKEN.get(), false)) {
                        held.setDamageValue(Math.max(0, held.getDamageValue() - trait.strength));
                    }
                }
                case "xp_mend" -> {
                    int xp = event.getDroppedExperience();
                    var held = owner.getMainHandItem();
                    if (xp > 0 && held.isDamaged() && parts.equals(held.get(MasterForge.COMPOSITION.get()))
                        && !held.getOrDefault(MasterForge.BROKEN.get(), false)) {
                        int spent = Math.min(xp, Math.ceilDiv(held.getDamageValue(), trait.strength));
                        held.setDamageValue(Math.max(0, held.getDamageValue() - spent * trait.strength));
                        event.setDroppedExperience(xp - spent);
                    }
                }
                case "collect" -> {
                    if (owner instanceof Player player) {
                        for (var drop : event.getDrops()) player.getInventory().add(drop.getItem());
                        event.getDrops().removeIf(drop -> drop.getItem().isEmpty());
                    }
                }
                case "probe" -> {
                    if (!(owner instanceof net.minecraft.server.level.ServerPlayer player)) return;
                    for (var direction : Direction.values()) {
                        var next = event.getPos().relative(direction);
                        if (event.getLevel().hasChunkAt(next) && event.getLevel().getBlockState(next).is(event.getState().getBlock())) {
                            var marker = net.minecraft.world.phys.Vec3.atCenterOf(next).subtract(direction.getStepX() * .51,
                                direction.getStepY() * .51, direction.getStepZ() * .51);
                            event.getLevel().sendParticles(player, ParticleTypes.END_ROD, false, false,
                                marker.x, marker.y, marker.z, 5, .08, .08, .08, 0);
                        }
                    }
                }
                case "repair" -> {
                    var held = owner.getMainHandItem();
                    if (held.is(event.getTool().getItem()) && parts.equals(held.get(MasterForge.COMPOSITION.get()))
                        && !held.getOrDefault(MasterForge.BROKEN.get(), false)
                        && owner.getRandom().nextInt(5) == 0) {
                        held.setDamageValue(Math.max(0, held.getDamageValue() - trait.strength));
                    }
                }
                case "xp" -> {
                    if (event.getDroppedExperience() > 0 && owner.getRandom().nextInt(4) == 0)
                        event.setDroppedExperience(event.getDroppedExperience() + trait.strength);
                }
                default -> trait.apply(owner, null);
            }
        });
        if (applicable.stream().anyMatch(trait -> trait.effect.equals("vein"))) vein(owner, event);
    }

    static void hit(ToolComposition parts, LivingEntity attacker, LivingEntity target) {
        Stream.concat(of(parts), worn(attacker)).distinct().filter(trait -> trait.trigger.equals(target.isAlive() ? "hit" : "kill")
            && trait.matches(attacker, null, target))
            .forEach(trait -> trait.apply(attacker, target));
    }

    private void apply(LivingEntity owner, LivingEntity target) {
        var recipient = owner;
        var status = switch (effect) {
            case "haste" -> MobEffects.HASTE;
            case "speed" -> MobEffects.SPEED;
            case "breath" -> MobEffects.WATER_BREATHING;
            case "vision" -> MobEffects.NIGHT_VISION;
            case "fireproof" -> MobEffects.FIRE_RESISTANCE;
            case "slowfall" -> MobEffects.SLOW_FALLING;
            case "resist" -> MobEffects.RESISTANCE;
            case "dolphin" -> MobEffects.DOLPHINS_GRACE;
            case "jump" -> MobEffects.JUMP_BOOST;
            case "slow" -> MobEffects.SLOWNESS;
            case "weak" -> MobEffects.WEAKNESS;
            case "glow" -> MobEffects.GLOWING;
            default -> null;
        };
        if (effect.equals("slow") || effect.equals("weak") || effect.equals("glow")) recipient = target;
        if (status != null && recipient != null) {
            recipient.addEffect(new MobEffectInstance(status, strength, 0, false, false, true), owner);
        }
        if (target != null && target.isAlive() && effect.equals("launch")) {
            target.knockback(strength / 10D, owner.getX() - target.getX(), owner.getZ() - target.getZ(),
                owner.damageSources().mobAttack(owner), 0F);
        }
        if (target != null && target.isAlive() && effect.equals("siphon") && owner.getHealth() < owner.getMaxHealth()) {
            owner.heal(strength / 2F);
        }
        if (target != null && effect.equals("shockwave") && target.level() instanceof net.minecraft.server.level.ServerLevel level) {
            var center = net.minecraft.world.phys.Vec3.atCenterOf(target.blockPosition());
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y, center.z, 30, .8, .45, .8, .1);
            level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(3),
                other -> other != owner && other != target && other.isAlive()
                    && other instanceof net.minecraft.world.entity.monster.Enemy && !owner.isAlliedTo(other))
                .forEach(other -> MaterialTraits.traitDamage(owner, other, strength));
        }
        if (effect.equals("heal")) owner.heal(strength);
        if (effect.equals("food") && owner instanceof Player player) player.getFoodData().eat(strength, .2F);
    }
}
