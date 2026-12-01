package community.masterforge.tool;

import community.masterforge.MasterForge;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

@EventBusSubscriber(modid = MasterForge.MOD_ID)
public final class MaterialTraits {
    private static final ResourceKey<DamageType> CACTUS_THORNS =
        ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "cactus_thorns"));

    private MaterialTraits() {}

    record Sources(ToolComposition composition, ToolType type, Embossment embossment, boolean embossedHead) {
        boolean head(Material material) {
            if(composition.head().base() == material || embossedHead && embossment.material() == material) return true;
            if(type == null) return false;
            return type.isHeadPart(type.parts.getFirst()) && composition.handle().base() == material
                || type.parts.size() > 2 && type.isHeadPart(type.parts.get(2)) && composition.binding().base() == material
                || type.parts.size() > 3 && type.isHeadPart(type.parts.get(3)) && composition.fourthOrBinding().base() == material;
        }

        boolean has(Material material) {
            if(type == null) {
                return composition.handle().base() == material || composition.binding().base() == material
                    || composition.fourth().map(Material::base).orElse(null) == material
                    || composition.head().base() == material && !overridesDefaultOnHead(material);
            }
            if(composition.handle().base() == material && defaultPart(type.parts.getFirst(), material)
                    || composition.head().base() == material && defaultPart(type.head, material)
                    || type.parts.size() > 2 && composition.binding().base() == material && defaultPart(type.parts.get(2), material)
                    || type.parts.size() > 3 && composition.fourthOrBinding().base() == material && defaultPart(type.parts.get(3), material)) return true;
            return embossment != null && embossment.material() == material && defaultPart(embossment.part(), material);
        }

        private boolean defaultPart(ToolPartItem.Kind part, Material material) {
            if(part == ToolPartItem.Kind.ARROW_SHAFT && material == Material.BONE) return false;
            if(!type.isHeadPart(part) || !overridesDefaultOnHead(material)) return true;
            // These parts also request a second stat with the standard traits.
            return part == ToolPartItem.Kind.BOW_LIMB || part == ToolPartItem.Kind.ARROW_HEAD || type == ToolType.SHURIKEN;
        }

        private static boolean overridesDefaultOnHead(Material material) {
            return switch(material.builtin()) {
                case BONE, COBALT, ARDITE, MANYULLYN, ENDSTONE, STONE, PAPER, IRON, CACTUS, KNIGHTSLIME, FLINT -> true;
                default -> false;
            };
        }

    }

    static Sources sources(ItemStack stack, ToolComposition composition) {
        var embossment = stack.get(MasterForge.EMBOSSMENT.get());
        ToolType type = stack.getItem() instanceof ModularTool tool ? tool.type : null;
        return new Sources(composition, type, embossment,
            embossment != null && stack.getItem() instanceof ModularTool modular && modular.type.isHeadPart(embossment.part()));
    }

    static boolean has(ItemStack stack, ToolComposition composition, Material material) {
        return sources(stack, composition).has(material);
    }

    static boolean head(ItemStack stack, ToolComposition composition, Material material) {
        return sources(stack, composition).head(material);
    }

    private static int crudeLevel(Sources traits) {
        return traits.head(Material.FLINT) ? 2 : traits.has(Material.FLINT) ? 1 : 0;
    }

    public static int repair(ItemStack stack, ToolComposition composition, int amount) {
        return sources(stack, composition).has(Material.STONE) ? amount + amount * 5 / 100 : amount;
    }

    public static float baseAttack(ItemStack stack, ToolComposition composition, ToolType type) {
        float fractured = sources(stack, composition).has(Material.BONE) ? 1.5F : 0F;
        return (type.attack(composition) + type.attackBonus + fractured) * type.damageMultiplier;
    }

    private static final java.util.List<java.util.function.Function<Material, java.util.List<Component>>> GUIDE_TRAITS =
        new java.util.ArrayList<>();

    public static void registerGuideTraits(java.util.function.Function<Material, java.util.List<Component>> provider) {
        GUIDE_TRAITS.add(provider);
    }

    public static void addGuideTraits(Material material, Consumer<Component> output) {
        GUIDE_TRAITS.forEach(provider -> provider.apply(material).forEach(output));
    }

    public static void addTooltips(ItemStack stack, ToolComposition composition, Consumer<Component> output) {
        var traits = sources(stack, composition);
        var embossment = stack.get(MasterForge.EMBOSSMENT.get());
        if(embossment != null) output.accept(Component.translatable("tooltip.masterforge.embossment",
            embossment.material().displayName()));
        if(traits.has(Material.WOOD)) output.accept(tooltip("ecological"));
        if(traits.head(Material.STONE)) output.accept(tooltip("cheapskate"));
        if(traits.has(Material.STONE)) output.accept(tooltip("cheap"));
        if(traits.has(Material.BONE)) output.accept(tooltip("fractured"));
        if(traits.head(Material.BONE)) output.accept(tooltip("splintering"));
        if(traits.has(Material.IRON) || traits.head(Material.IRON)) output.accept(tooltip("magnetic"));
        if(traits.has(Material.SPONGE)) output.accept(tooltip("squeaky"));
        if(traits.has(Material.PAPER) || traits.head(Material.PAPER)) output.accept(tooltip("writable"));
        if(traits.head(Material.CACTUS)) output.accept(tooltip("prickly"));
        if(traits.has(Material.CACTUS)) output.accept(tooltip("spiky"));
        if(traits.has(Material.COPPER)) output.accept(tooltip("established"));
        if(traits.has(Material.BRONZE)) output.accept(tooltip("dense"));
        if(traits.has(Material.SLIME) || traits.has(Material.BLUESLIME)) output.accept(tooltip("slimey"));
        if(traits.head(Material.MAGMASLIME)) output.accept(tooltip("superheat"));
        if(traits.has(Material.MAGMASLIME)) output.accept(tooltip("flammable"));
        if(traits.head(Material.ENDSTONE)) output.accept(tooltip("alien"));
        if(traits.has(Material.ENDSTONE) || traits.head(Material.ENDSTONE)) output.accept(tooltip("enderference"));
        if(traits.has(Material.FIREWOOD)) output.accept(tooltip("autosmelt"));
        if(traits.has(Material.PIGIRON)) output.accept(tooltip("tasty"));
        if(traits.head(Material.PIGIRON)) output.accept(tooltip("baconlicious"));
        if(traits.has(Material.KNIGHTSLIME)) {
            output.accept(tooltip("unnatural"));
            output.accept(tooltip("duritae"));
        }
        if(traits.head(Material.KNIGHTSLIME)) output.accept(tooltip("crumbling"));
        if(traits.has(Material.OBSIDIAN)) output.accept(tooltip("duritos"));
        if(traits.has(Material.PRISMARINE)) output.accept(tooltip("aquadynamic"));
        if(traits.head(Material.PRISMARINE) || traits.head(Material.FLINT)) output.accept(tooltip("jagged"));
        if(traits.has(Material.NETHERRACK)) output.accept(tooltip("hellish"));
        if(traits.head(Material.NETHERRACK)) output.accept(tooltip("aridiculous"));
        if(traits.head(Material.COBALT)) output.accept(tooltip("momentum"));
        if(traits.has(Material.COBALT)) output.accept(tooltip("lightweight"));
        if(traits.head(Material.ARDITE) || traits.head(Material.STONE)) output.accept(tooltip("stonebound"));
        if(traits.has(Material.ARDITE)) output.accept(tooltip("petramor"));
        if(traits.head(Material.MANYULLYN)) output.accept(tooltip("insatiable"));
        if(traits.has(Material.MANYULLYN)) output.accept(tooltip("coldblooded"));
        if(ProjectileMaterials.hasShaftTrait(stack, composition, Material.BONE)) output.accept(tooltip("splitting"));
        if(ProjectileMaterials.hasShaftTrait(stack, composition, Material.BLAZE)) output.accept(tooltip("hovering"));
        if(ProjectileMaterials.hasShaftTrait(stack, composition, Material.REED)) output.accept(tooltip("breakable"));
        if(ProjectileMaterials.hasShaftTrait(stack, composition, Material.ICE)) output.accept(tooltip("freezing"));
        if(ProjectileMaterials.hasShaftTrait(stack, composition, Material.END_ROD)) output.accept(tooltip("endspeed"));
        PackTrait.of(composition)
            .forEach(trait -> output.accept(trait.tooltip().withStyle(ChatFormatting.GRAY)));
        int crude = crudeLevel(traits);
        if(crude > 0) output.accept(tooltip("crude", crude * 5));
    }

    private static Component tooltip(String key, Object... args) {
        return Component.translatable("trait.masterforge." + key, args).withStyle(ChatFormatting.GRAY);
    }

    private static ToolComposition meleeComposition(DamageSource source) {
        if(!source.isDirect() || (!source.is(DamageTypes.PLAYER_ATTACK) && !source.is(DamageTypes.MOB_ATTACK))) return null;
        ItemStack weapon = source.getWeaponItem();
        if(weapon == null || !(weapon.getItem() instanceof ModularTool)
            || weapon.getOrDefault(MasterForge.BROKEN.get(), false)) return null;
        return weapon.get(MasterForge.COMPOSITION.get());
    }

    @SubscribeEvent
    public static void onMeleeDamage(LivingIncomingDamageEvent event) {
        PackTrait.guard(event);
        ToolComposition composition = meleeComposition(event.getSource());
        if(composition == null || event.getAmount() <= 0F) return;
        var traits = sources(event.getSource().getWeaponItem(), composition);
        if(traits.has(Material.SPONGE)) {
            var attacker = event.getSource().getEntity();
            if(attacker != null) attacker.playSound(SoundEvents.SLIME_SQUISH_SMALL, 1F, 1.3F);
            event.setCanceled(true);
            return;
        }
        var weapon = event.getSource().getWeaponItem();
        var target = event.getEntity();
        if(weapon.is(MasterForge.RAPIER.get())) event.addReductionModifier(
            net.neoforged.neoforge.common.damagesource.DamageContainer.Reduction.ARMOR, (damage, reduction) -> reduction * .5F);
        var attacker = event.getSource().getEntity();
        float extra = ModifierCombat.damageBonus(weapon, target)
            + damageBonus(weapon, traits, attacker instanceof LivingEntity owner ? owner : null, target, event.getAmount());
        if(extra != 0F) event.setAmount(Math.max(0, event.getAmount() + extra));
    }

    @SubscribeEvent
    public static void protectWithArmor(LivingDamageEvent.Pre event) {
        float damage = event.getNewDamage();
        if (damage <= 0F) return;
        float protection = ModularArmor.damageProtection(event.getEntity(), event.getSource());
        if (protection > 0F) event.setNewDamage(damage * (1F - protection));
    }

    static float damageBonus(ItemStack weapon, Sources traits, LivingEntity attacker, LivingEntity target, float damage) {
        float extra = 0F;
        if(traits.head(Material.MAGMASLIME) && target.isOnFire()) extra += damage * .35F;
        int wear = weapon.getOrDefault(MasterForge.SHOT_WEAR.get(), weapon.getDamageValue());
        if(traits.head(Material.PRISMARINE)) extra += (float)(Math.log1p(wear / 72D) * 2);
        if(traits.head(Material.FLINT)) extra += Math.clamp((float) wear / Math.max(1, weapon.getMaxDamage()), 0F, 1F);
        if(traits.has(Material.NETHERRACK) && !target.fireImmune()) extra += 4F;
        if(traits.head(Material.NETHERRACK) && attacker != null) extra += 2F * aridBonus(attacker, attacker.blockPosition());
        if(target.getArmorValue() == 0) extra += damage * 0.05F * crudeLevel(traits);
        if(traits.head(Material.BONE)) {
            MobEffectInstance splinters = target.getEffect(MasterForge.SPLINTERED);
            if(splinters != null) extra += 0.3F * (splinters.getAmplifier() + 1);
        }
        if(traits.has(Material.MANYULLYN) && target.getHealth() == target.getMaxHealth()) extra += damage / 2F;
        if(traits.head(Material.MANYULLYN) && attacker != null) extra += effectLevel(attacker, MasterForge.INSATIABLE) / 3F;
        return extra;
    }

    @SubscribeEvent
    public static void onMeleeHit(LivingDamageEvent.Post event) {
        if(event.getHealthDamage() <= 0F) return;
        retaliate(event);
        igniteAttacker(event);
        ToolComposition composition = meleeComposition(event.getSource());
        if(event.getSource().getDirectEntity() instanceof ModularProjectile projectile) {
            composition = projectile.ammoComposition();
        }
        if(composition == null) return;
        var traits = sources(event.getSource().getDirectEntity() instanceof ModularProjectile projectile ? projectile.ammoStack()
            : event.getSource().getWeaponItem(), composition);
        if((traits.has(Material.ENDSTONE) || traits.head(Material.ENDSTONE))
            && event.getEntity() instanceof net.minecraft.world.entity.monster.Enderman) {
            event.getEntity().addEffect(new MobEffectInstance(MasterForge.ENDERFERENCE, 100, 0), event.getSource().getEntity());
        }
        if(event.getSource().getEntity() instanceof LivingEntity attacker) {
            if(!(event.getSource().getDirectEntity() instanceof ModularProjectile)) {
                PackTrait.hit(composition, attacker, event.getEntity());
                ModifierCombat.onHit(event.getSource().getWeaponItem(), attacker, event.getEntity(), event.getHealthDamage());
            }
            if(traits.head(Material.MANYULLYN)) boost(attacker, MasterForge.INSATIABLE, 100, 10);
            if(!event.getEntity().isAlive()) {
                if(attacker.level() instanceof ServerLevel level) {
                    var position = event.getEntity().position();
                    spawnSlime(attacker, traits, level, position);
                    dropBacon(attacker, traits, level, position, .05F);
                }
                return;
            }
            applyMagnetism(attacker, traits);
            if(traits.head(Material.CACTUS)) {
                float extra = Math.max(0F, 0.5F + (float) attacker.getRandom().nextGaussian() * 0.75F);
                traitDamage(attacker, event.getEntity(), extra);
            }
        }
        if(!traits.head(Material.BONE)) return;
        var target = event.getEntity();
        var previous = target.getEffect(MasterForge.SPLINTERED);
        int amplifier = previous == null ? 0 : Math.min(5, previous.getAmplifier() + 1);
        target.addEffect(new MobEffectInstance(MasterForge.SPLINTERED, 40, amplifier, false, true, false),
            event.getSource().getEntity());
    }

    @SubscribeEvent
    public static void onEnderTeleport(net.neoforged.neoforge.event.entity.EntityTeleportEvent.EnderEntity event) {
        if(event.getEntityLiving().hasEffect(MasterForge.ENDERFERENCE)) event.setCanceled(true);
    }

    private static void dropBacon(LivingEntity owner, Sources traits, ServerLevel level,
                                  net.minecraft.world.phys.Vec3 position, float chance) {
        if(!traits.head(Material.PIGIRON) || owner.getRandom().nextFloat() >= chance
            || !level.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.MOB_DROPS)) return;
        var bacon = new net.minecraft.world.entity.item.ItemEntity(level, position.x, position.y, position.z,
            MasterForge.BACON.get().getDefaultInstance());
        bacon.setDefaultPickUpDelay();
        level.addFreshEntity(bacon);
    }

    static void eatHeldTool(ItemStack tool, Player player, ServerLevel level) {
        var hand = net.minecraft.world.entity.EquipmentSlot.MAINHAND;
        var food = player.getFoodData();
        if(!food.needsFood() || player.hasInfiniteMaterials() || player.getMainHandItem() != tool
            || tool.getMaxDamage() - tool.getDamageValue() < 5) return;
        float chance = player.getHealth() < player.getMaxHealth() ? .03F : .01F;
        if(food.getFoodLevel() <= 10) chance += (10 - food.getFoodLevel()) * .0025F - food.getSaturationLevel() * .005F;
        if(player.getRandom().nextFloat() >= chance) return;
        food.eat(1, 0F);
        tool.hurtAndBreak(5, player, hand);
        level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EAT.value(), net.minecraft.sounds.SoundSource.PLAYERS, .8F, 1F);
    }

    private static void igniteAttacker(LivingDamageEvent.Post event) {
        if(!(event.getEntity() instanceof Player defender)
            || !(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == defender) return;
        var held = defender.getMainHandItem();
        var parts = held.get(MasterForge.COMPOSITION.get());
        if(parts != null && has(held, parts, Material.MAGMASLIME) && !held.getOrDefault(MasterForge.BROKEN.get(), false)) {
            attacker.igniteForSeconds(3);
        }
    }

    private static void spawnSlime(LivingEntity owner, Sources traits, ServerLevel level,
                                   net.minecraft.world.phys.Vec3 position) {
        if(traits.has(Material.SLIME)) {
            spawnSmallSlime(owner, level, position, net.minecraft.world.entity.EntityTypes.SLIME);
        }
        if(traits.has(Material.BLUESLIME)) {
            spawnSmallSlime(owner, level, position, MasterForge.BLUE_SLIME.get());
        }
    }

    private static void spawnSmallSlime(LivingEntity owner, ServerLevel level, net.minecraft.world.phys.Vec3 position,
            net.minecraft.world.entity.EntityType<net.minecraft.world.entity.monster.cubemob.Slime> type) {
        if(owner.getRandom().nextFloat() >= .0033F) return;
        var slime = type.create(level, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        if(slime == null) return;
        slime.setSize(1, true);
        slime.setPos(position);
        level.addFreshEntity(slime);
    }

    @SubscribeEvent
    public static void magmaSlimeDrop(net.neoforged.neoforge.event.entity.living.LivingDropsEvent event) {
        if(!(event.getEntity() instanceof net.minecraft.world.entity.monster.cubemob.MagmaCube magma)
            || magma.getSize() != 1 || !event.isRecentlyHit() || !magma.getRandom().nextBoolean()
            || !(magma.level() instanceof ServerLevel level)
            || !level.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.MOB_DROPS)) return;
        event.getDrops().add(new net.minecraft.world.entity.item.ItemEntity(level, magma.getX(), magma.getY(), magma.getZ(),
            new ItemStack(MasterForge.MAGMA_SLIMEBALL.get())));
    }

    @SubscribeEvent
    public static void suppressFireDamage(net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent event) {
        if(!event.getBlocked() || !(event.getEntity() instanceof Player player)) return;
        var tool = player.getItemBlockingWith();
        var parts = tool == null ? null : tool.get(MasterForge.COMPOSITION.get());
        if(parts == null || !has(tool, parts, Material.MAGMASLIME) || tool.getOrDefault(MasterForge.BROKEN.get(), false)) return;
        if(event.getDamageSource().getEntity() instanceof LivingEntity attacker && attacker != player) attacker.igniteForSeconds(3);
        if(event.getDamageSource().is(net.minecraft.tags.DamageTypeTags.IS_FIRE)) {
            event.setBlockedDamage(event.getOriginalBlockedDamage());
        }
    }

    private static void retaliate(LivingDamageEvent.Post event) {
        if(event.getSource().is(CACTUS_THORNS) || event.getSource().is(DamageTypes.THORNS)
            || !(event.getEntity() instanceof Player defender)
            || !(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == defender) return;
        if (event.getInflictedDamage() <= 0F) return;
        ItemStack guard = defender.getMainHandItem();
        float damage = 0F;
        var composition = guard.get(MasterForge.COMPOSITION.get());
        if (guard.getItem() instanceof ModularTool tool && !guard.getOrDefault(MasterForge.BROKEN.get(), false)
                && composition != null && has(guard, composition, Material.CACTUS)) {
            damage = (1F + baseAttack(guard, composition, tool.type)) * 0.5F;
        }
        for (var slot : ModularArmor.SLOTS) {
            var stack = defender.getItemBySlot(slot);
            var parts = stack.get(MasterForge.COMPOSITION.get());
            if (stack.getItem() instanceof ModularArmor && parts != null
                    && !stack.getOrDefault(MasterForge.BROKEN.get(), false)
                    && has(stack, parts, Material.CACTUS)) {
                damage += 0.5F;
            }
        }
        traitDamage(defender, attacker, damage);
    }

    static void traitDamage(LivingEntity owner, LivingEntity target, float amount) {
        if(amount <= 0F || !target.isAlive() || !(target.level() instanceof ServerLevel level)) return;
        var type = level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(CACTUS_THORNS);
        int cooldown = target.damageCooldownTime;
        target.hurtServer(level, new DamageSource(type, owner), amount);
        target.damageCooldownTime = cooldown;
    }

    @SubscribeEvent public static void miningSpeed(net.neoforged.neoforge.event.entity.player.PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        var tool = player.getMainHandItem();
        if(!(tool.getItem() instanceof ModularTool) || tool.getOrDefault(MasterForge.BROKEN.get(), false)) return;
        var composition = tool.get(MasterForge.COMPOSITION.get());
        if(composition == null) return;
        var traits = sources(tool, composition);
        float bonus = 0;
        if(traits.has(Material.PRISMARINE)) {
            bonus += 1F + (player.isInWater() ? 5.5F : 0F);
            if(player.level().isRaining()) bonus += rainfall(player) / 1.6F;
        }
        if(traits.head(Material.NETHERRACK)) bonus += aridBonus(player, event.getPosition().orElse(player.blockPosition())) / 10F;
        if(traits.head(Material.COBALT)) bonus += effectLevel(player, MasterForge.MOMENTUM) / 80F;
        float speed = event.getNewSpeed() + event.getOriginalSpeed() * bonus;
        if(traits.has(Material.COBALT)) speed *= 1.1F;
        var state = event.getState();
        if(traits.head(Material.KNIGHTSLIME) && !state.requiresCorrectToolForDrops()) {
            speed *= ((ModularTool)tool.getItem()).type.miningSpeed(composition) * .5F;
        }
        if(traits.has(Material.KNIGHTSLIME) && tool.isCorrectToolForDrops(state)) {
            int required = state.is(net.minecraft.tags.BlockTags.INCORRECT_FOR_DIAMOND_TOOL) ? 4
                : state.is(net.minecraft.tags.BlockTags.INCORRECT_FOR_IRON_TOOL) ? 3
                : state.is(net.minecraft.tags.BlockTags.INCORRECT_FOR_STONE_TOOL) ? 2
                : state.is(net.minecraft.tags.BlockTags.INCORRECT_FOR_WOODEN_TOOL) ? 1 : 0;
            speed += Math.max(0, ToolModifiers.harvestRank(ToolModifiers.harvestLevel(tool, composition)) - required);
        }
        if (traits.head(Material.STONE) && tool.isCorrectToolForDrops(state)) {
            float wear = (float) tool.getDamageValue() / Math.max(1, tool.getMaxDamage());
            speed *= 1F + 0.25F * Math.clamp(wear, 0F, 1F);
        }
        if(traits.head(Material.ARDITE) && tool.isCorrectToolForDrops(event.getState())) {
            speed += (float)(Math.log1p(tool.getDamageValue() / 72D) * 2);
        }
        if (!state.requiresCorrectToolForDrops() || tool.isCorrectToolForDrops(state)) speed *= 1 + PackTrait.speed(composition, player, state);
        event.setNewSpeed(Math.max(0F, speed));
    }

    private static float rainfall(LivingEntity holder) {
        var biome = holder.level().getBiome(holder.blockPosition()).value();
        return biome.getModifiedClimateSettings().downfall();
    }

    private static float aridBonus(LivingEntity holder, net.minecraft.core.BlockPos pos) {
        var biome = holder.level().getBiome(pos).value();
        float rain = biome.getModifiedClimateSettings().downfall();
        float wet = holder.level().isRaining() ? rain / 2F : 0;
        return (float)(Math.pow(1.25, 3D * (.5F + biome.getBaseTemperature() - rain)) - 1.25D) - wet;
    }

    @SubscribeEvent
    public static void onBlockDrops(BlockDropsEvent event) {
        if(!(event.getBreaker() instanceof LivingEntity owner) || !(event.getTool().getItem() instanceof ModularTool)
            || event.getTool().getOrDefault(MasterForge.BROKEN.get(), false)) return;
        var composition = event.getTool().get(MasterForge.COMPOSITION.get());
        if(composition == null) return;
        var traits = sources(event.getTool(), composition);
        applyMagnetism(owner, traits);
        if(traits.head(Material.COBALT)) {
            float speed = event.getTool().getDestroySpeed(event.getState());
            boost(owner, MasterForge.MOMENTUM, Math.max(1, (int)(300F / Math.max(.1F, speed))), 32);
        }
        if(traits.has(Material.ARDITE) && event.getState().is(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE)
            && owner.getRandom().nextFloat() < .1F) {
            var held = owner.getMainHandItem();
            if(held.is(event.getTool().getItem()) && composition.equals(held.get(MasterForge.COMPOSITION.get()))
                && !held.getOrDefault(MasterForge.BROKEN.get(), false)) {
                held.setDamageValue(Math.max(0, held.getDamageValue() - 5));
            }
        }
        if(event.getTool().isCorrectToolForDrops(event.getState())) {
            spawnSlime(owner, traits, event.getLevel(), net.minecraft.world.phys.Vec3.atBottomCenterOf(event.getPos()));
        }
        if(event.getLevel().getGameRules().get(net.minecraft.world.level.gamerules.GameRules.BLOCK_DROPS)) {
            dropBacon(owner, traits, event.getLevel(), net.minecraft.world.phys.Vec3.atCenterOf(event.getPos()), .005F);
        }
        ToolModifiers.rewardLuck(event.getTool(), owner.getRandom(), 1);
        if(traits.has(Material.FIREWOOD) && !ToolModifiers.hasSilkTouch(event.getTool())
            && event.getTool().isCorrectToolForDrops(event.getState())) smeltDrops(event);
        if(owner instanceof Player && traits.has(Material.COPPER)) {
            int xp = event.getDroppedExperience();
            if(owner.getRandom().nextFloat() < (xp == 0 ? 0.03F : 0.33F)) event.setDroppedExperience(xp + 1);
        }
        PackTrait.mined(composition, owner, event);
    }

    private static void smeltDrops(BlockDropsEvent event) {
        var level = event.getLevel();
        int xp = 0;
        var additionalDrops = new java.util.ArrayList<net.minecraft.world.entity.item.ItemEntity>();
        for(var drop : event.getDrops()) {
            var input = new net.minecraft.world.item.crafting.SingleRecipeInput(drop.getItem().copyWithCount(1));
            var recipe = level.recipeAccess().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMELTING, input, level);
            if(recipe.isEmpty()) continue;
            var smelted = recipe.get().value().assemble(input);
            if(smelted.isEmpty()) continue;
            int inputCount = drop.getItem().getCount();
            // Fortune has already determined the number of items in this drop.
            long remaining = (long) smelted.getCount() * inputCount;
            int stackLimit = smelted.getMaxStackSize();
            int firstCount = (int) Math.min(stackLimit, remaining);
            drop.setItem(smelted.copyWithCount(firstCount));
            remaining -= firstCount;
            while (remaining > 0) {
                int count = (int) Math.min(stackLimit, remaining);
                var extra = new net.minecraft.world.entity.item.ItemEntity(level, drop.getX(), drop.getY(), drop.getZ(),
                    smelted.copyWithCount(count));
                extra.setDeltaMovement(drop.getDeltaMovement());
                additionalDrops.add(extra);
                remaining -= count;
            }
            float experience = recipe.get().value().experience() * inputCount;
            xp += (int)experience;
            if(level.getRandom().nextFloat() < experience % 1) xp++;
        }
        event.getDrops().addAll(additionalDrops);
        event.setDroppedExperience(event.getDroppedExperience() + xp);
    }

    @SubscribeEvent
    public static void onMobExperience(LivingExperienceDropEvent event) {
        Player player = event.getAttackingPlayer();
        if(player == null) return;
        ItemStack held = player.getMainHandItem();
        if(!(held.getItem() instanceof ModularTool) || held.getOrDefault(MasterForge.BROKEN.get(), false)) return;
        var composition = held.get(MasterForge.COMPOSITION.get());
        if(composition == null || !has(held, composition, Material.COPPER)) return;
        int xp = event.getDroppedExperience();
        float roll = player.getRandom().nextFloat();
        event.setDroppedExperience(xp == 0 ? (roll < 0.03F ? 1 : 0) : 1 + Math.round(xp * 1.25F + roll * 0.25F));
    }

    static int effectLevel(LivingEntity entity, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect) {
        var active = entity.getEffect(effect);
        return active == null ? 0 : active.getAmplifier() + 1;
    }

    private static void boost(LivingEntity entity, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect,
                              int duration, int maximum) {
        int amplifier = Math.min(maximum - 1, effectLevel(entity, effect));
        entity.addEffect(new MobEffectInstance(effect, duration, amplifier, false, false, false));
    }

    private static void applyMagnetism(LivingEntity owner, Sources traits) {
        if(traits.has(Material.IRON) || traits.head(Material.IRON)) {
            int amplifier = traits.head(Material.IRON) ? 1 : 0;
            owner.addEffect(new MobEffectInstance(MasterForge.MAGNETIC, 30, amplifier, false, false, false));
        }
    }
}
