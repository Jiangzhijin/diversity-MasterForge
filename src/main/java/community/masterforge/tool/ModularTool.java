package community.masterforge.tool;

import community.masterforge.MasterForge;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.item.ItemExpireEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.state.BlockState;
import java.util.function.Consumer;

@EventBusSubscriber(modid = MasterForge.MOD_ID)
public class ModularTool extends Item {
    private static final net.minecraft.resources.Identifier MODIFIER_KNOCKBACK =
        net.minecraft.resources.Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "modifier_knockback");
    public final ToolType type;

    public ModularTool(Properties properties, ToolType type) {
        super(type == ToolType.ARROW || type == ToolType.BOLT || type == ToolType.SHURIKEN
            ? properties : properties.enchantable(15));
        this.type = type;
    }

    @Override
    public boolean canBeHurtBy(ItemStack stack, DamageSource source) {
        return source.is(DamageTypes.FELL_OUT_OF_WORLD) || source.is(DamageTypes.GENERIC_KILL);
    }

    @SubscribeEvent
    public static void preserveDroppedTools(ItemExpireEvent event) {
        if(event.getEntity().getItem().getItem() instanceof ModularTool) {
            event.getEntity().setUnlimitedLifetime();
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if(context.getItemInHand().getOrDefault(MasterForge.BROKEN.get(), false)) return InteractionResult.PASS;
        if (net.neoforged.fml.ModList.get().isLoaded("ae2")) {
            var ae = community.masterforge.compat.AeRouting.use(context, type);
            if (ae != InteractionResult.PASS) return ae;
        }
        if (context.getPlayer() != null && context.getPlayer().isShiftKeyDown()) {
            var charge = community.masterforge.power.PowerCell.charge(context);
            if (charge != InteractionResult.PASS) return charge;
        }
        return switch(type) {
            case KAMA, SCYTHE -> CropTools.reap(context, type);
            case MATTOCK -> {
                var result = CropTools.reap(context, type);
                yield result == InteractionResult.PASS ? super.useOn(context) : result;
            }
            default -> super.useOn(context);
        };
    }

    @Override
    public boolean canPerformAction(ItemInstance stack, ItemAbility ability) {
        if(stack.getOrDefault(MasterForge.BROKEN.get(), false)) return false;
        return switch(type) {
            case AXE, LUMBERAXE -> Items.IRON_AXE.canPerformAction(stack, ability);
            case SHOVEL, EXCAVATOR -> Items.IRON_SHOVEL.canPerformAction(stack, ability);
            case PICKAXE, HAMMER -> super.canPerformAction(stack, ability);
            case BROADSWORD -> ability == ItemAbilities.SWORD_SWEEP;
            case CLEAVER, LONGSWORD, RAPIER, KATANA, FRY_PAN, SHORTBOW, LONGBOW, CROSSBOW, ARROW, SHURIKEN, BOLT -> false;
            case BATTLE_SIGN -> Items.SHIELD.canPerformAction(stack, ability);
            case MATTOCK -> Items.IRON_AXE.canPerformAction(stack, ability)
                || Items.IRON_SHOVEL.canPerformAction(stack, ability) || Items.IRON_HOE.canPerformAction(stack, ability);
            case KAMA -> Items.SHEARS.canPerformAction(stack, ability);
            case SCYTHE -> ability == ItemAbilities.SWORD_SWEEP
                || (ability != ItemAbilities.SHEARS_DIG || stack.getOrDefault(MasterForge.MODIFIERS.get(), ToolModifiers.EMPTY).points(ToolModifiers.Upgrade.SILKTOUCH) > 0)
                    && Items.SHEARS.canPerformAction(stack, ability);
        };
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, net.minecraft.world.entity.player.Player player,
            LivingEntity target, net.minecraft.world.InteractionHand hand) {
        return switch(type) {
            case KAMA, SCYTHE -> CropTools.shear(stack, player, target, hand, type == ToolType.SCYTHE);
            default -> super.interactLivingEntity(stack, player, target, hand);
        };
    }

    @Override
    public InteractionResult use(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player,
            net.minecraft.world.InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if(stack.getOrDefault(MasterForge.BROKEN.get(), false)) return InteractionResult.PASS;
        return switch(type) {
            case LONGSWORD -> player.isFallFlying() ? InteractionResult.PASS : WeaponActions.startCharge(player, hand);
            case FRY_PAN, KATANA -> WeaponActions.startCharge(player, hand);
            case RAPIER -> WeaponActions.dodge(player, hand, stack);
            case CLEAVER -> InteractionResult.CONSUME;
            default -> super.use(level, player, hand);
        };
    }

    @Override
    public net.minecraft.world.item.ItemUseAnimation getUseAnimation(ItemStack stack) {
        return switch(type) {
            case LONGSWORD, FRY_PAN, KATANA -> net.minecraft.world.item.ItemUseAnimation.BOW;
            case BATTLE_SIGN -> net.minecraft.world.item.ItemUseAnimation.BLOCK;
            default -> super.getUseAnimation(stack);
        };
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return switch(type) {
            case LONGSWORD -> 200;
            case KATANA -> 72000;
            case FRY_PAN -> 100;
            case BATTLE_SIGN -> 72000;
            default -> super.getUseDuration(stack, user);
        };
    }

    @Override
    public boolean releaseUsing(ItemStack stack, net.minecraft.world.level.Level level, LivingEntity user, int remaining) {
        if(stack.getOrDefault(MasterForge.BROKEN.get(), false)) return false;
        int charged = getUseDuration(stack, user) - remaining;
        return switch(type) {
            case LONGSWORD -> WeaponActions.lunge(user, stack, charged);
            case KATANA -> KatanaSlash.release(stack, level, user, charged);
            case FRY_PAN -> WeaponActions.swingPan(level, user, charged);
            default -> super.releaseUsing(stack, level, user, remaining);
        };
    }

    public void updateAttack(ItemStack stack, ToolComposition composition, boolean broken) {
        var attributes = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        var modifiers = ToolModifiers.of(stack);
        double damage = broken ? 0F : modifiers.attack(MaterialTraits.baseAttack(stack, composition, type == ToolType.KATANA ? ToolType.BROADSWORD : type)) + AlienGrowth.attack(stack, composition);
        if (type == ToolType.KATANA && !broken) damage -= 2;
        double speed = broken ? 0F : modifiers.attackSpeed(type) * (MaterialTraits.has(stack, composition, Material.COBALT) ? 1.1F : 1F) - 4F;
        double knockback = broken ? 0 : modifiers.points(ToolModifiers.Upgrade.KNOCKBACK) * 0.1;
        boolean hasKnockback = attributes.modifiers().stream().anyMatch(entry ->
            entry.matches(Attributes.ATTACK_KNOCKBACK, MODIFIER_KNOCKBACK));
        if((knockback == 0 ? !hasKnockback : hasBaseAttribute(attributes, Attributes.ATTACK_KNOCKBACK, MODIFIER_KNOCKBACK, knockback))
            && hasBaseAttribute(attributes, Attributes.ATTACK_DAMAGE, BASE_ATTACK_DAMAGE_ID, damage)
            && hasBaseAttribute(attributes, Attributes.ATTACK_SPEED, BASE_ATTACK_SPEED_ID, speed)) return;
        attributes = attributes.withModifierAdded(Attributes.ATTACK_DAMAGE,
            new AttributeModifier(BASE_ATTACK_DAMAGE_ID, damage, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        attributes = attributes.withModifierAdded(Attributes.ATTACK_SPEED,
            new AttributeModifier(BASE_ATTACK_SPEED_ID, speed, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        if(knockback > 0) {
            attributes = attributes.withModifierAdded(Attributes.ATTACK_KNOCKBACK,
                new AttributeModifier(MODIFIER_KNOCKBACK, knockback, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        } else if(hasKnockback) {
            attributes = new ItemAttributeModifiers(attributes.modifiers().stream()
                .filter(entry -> !entry.matches(Attributes.ATTACK_KNOCKBACK, MODIFIER_KNOCKBACK)).toList());
        }
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, attributes);
    }

    private static boolean hasBaseAttribute(ItemAttributeModifiers attributes,
            net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> type,
            net.minecraft.resources.Identifier id, double value) {
        for(var entry : attributes.modifiers()) {
            if(entry.attribute().equals(type) && entry.modifier().id().equals(id)
                && entry.modifier().operation() == AttributeModifier.Operation.ADD_VALUE
                && entry.slot() == EquipmentSlotGroup.MAINHAND && entry.modifier().amount() == value) return true;
        }
        return false;
    }

    private void updateSpongeEnchanting(ItemStack stack, ToolComposition composition, ServerLevel level) {
        var silkTouch = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH);
        boolean ownsSilkTouch = stack.getOrDefault(MasterForge.SPONGE_SILK_TOUCH.get(), false);
        boolean wantsSilkTouch = MaterialTraits.has(stack, composition, Material.SPONGE);
        int silkLevel = stack.getOrDefault(DataComponents.ENCHANTMENTS, net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY).getLevel(silkTouch);
        if(wantsSilkTouch && silkLevel == 0) {
            stack.enchant(silkTouch, 1);
            stack.set(MasterForge.SPONGE_SILK_TOUCH.get(), true);
        } else if(!wantsSilkTouch && ownsSilkTouch) {
            if(silkLevel == 1) EnchantmentHelper.updateEnchantments(stack, enchantments -> enchantments.removeIf(silkTouch::equals));
            stack.remove(MasterForge.SPONGE_SILK_TOUCH.get());
        }
    }

    public int durability(ItemStack stack, ToolComposition composition) {
        int base = type.durability(composition);
        if(composition.head() != Material.STONE && MaterialTraits.head(stack, composition, Material.STONE)) {
            base = (int) Math.max(1L, base * 80L / 100);
        }
        long upgraded = (long) ToolModifiers.of(stack).durability(base) + AlienGrowth.durability(stack, composition);
        return (int) Math.clamp(5 * upgraded, 1L, Integer.MAX_VALUE);
    }

    @Override
    public Component getName(ItemStack stack) {
        ToolComposition composition = stack.get(MasterForge.COMPOSITION.get());
        return composition == null ? super.getName(stack)
            : Component.translatable("item.masterforge.material_equipment", composition.head().displayName(),
                Component.translatable("item.masterforge." + type.id));
    }

    @Override
    public void inventoryTick(ItemStack stack, net.minecraft.server.level.ServerLevel level,
                              net.minecraft.world.entity.Entity owner, net.minecraft.world.entity.EquipmentSlot slot) {
        ToolComposition composition = stack.get(MasterForge.COMPOSITION.get());
        if(composition != null) {
            boolean broken = stack.getOrDefault(MasterForge.BROKEN.get(), false);
            // Apply updated material statistics to legacy stacks without discarding their components.
            if(!broken) AlienGrowth.tick(stack, composition, owner);
            int maxDamage = durability(stack, composition);
            if(stack.getMaxDamage() != maxDamage) {
                stack.set(DataComponents.MAX_DAMAGE, maxDamage);
                if(stack.getDamageValue() >= maxDamage) {
                    stack.setDamageValue(maxDamage - 1);
                    stack.set(MasterForge.BROKEN.get(), true);
                    broken = true;
                }
            }
            updateAttack(stack, composition, broken);
            if(!broken && slot == net.minecraft.world.entity.EquipmentSlot.MAINHAND && owner instanceof LivingEntity living
                && living.tickCount % 10 == 0) ModifierGlowBlock.illuminate(stack, level, living);
            if(!broken && owner instanceof net.minecraft.world.entity.player.Player player) {
                MendingMoss.repair(stack, level, player);
                if(MaterialTraits.has(stack, composition, Material.PIGIRON)) MaterialTraits.eatHeldTool(stack, player, level);
            }
            if(MaterialTraits.has(stack, composition, Material.SPONGE) || stack.has(MasterForge.SPONGE_SILK_TOUCH.get())) {
                updateSpongeEnchanting(stack, composition, level);
            }
            if(MaterialTraits.has(stack, composition, Material.WOOD) && owner instanceof LivingEntity living
                && living.getUseItem() != stack && stack.isDamaged()
                && !broken && level.getRandom().nextInt(800) == 0) {
                stack.setDamageValue(stack.getDamageValue() - 1);
            }
            var model = net.minecraft.resources.Identifier.fromNamespaceAndPath(MasterForge.MOD_ID,
                type.id);
            if(!model.equals(stack.get(net.minecraft.core.component.DataComponents.ITEM_MODEL))) {
                stack.set(net.minecraft.core.component.DataComponents.ITEM_MODEL, model);
            }
        }
    }

    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, @org.jspecify.annotations.Nullable T entity, Consumer<ItemStack> onBroken) {
        if(stack.getOrDefault(MasterForge.BROKEN.get(), false)) return 0;
        if (entity != null && entity.hasInfiniteMaterials()) return 0;
        if (type == ToolType.KATANA && amount > 0) amount = (int) Math.min(Integer.MAX_VALUE, amount * 2L);
        if (community.masterforge.power.PowerCell.pay(stack, amount)) return 0;
        int reinforced = ToolModifiers.of(stack).points(ToolModifiers.Upgrade.REINFORCED);
        if(amount > 0 && reinforced > 0 && (reinforced == 5 || java.util.concurrent.ThreadLocalRandom.current().nextFloat() < reinforced * 0.2F)) return 0;
        var composition = stack.get(MasterForge.COMPOSITION.get());
        if(amount > 0 && composition != null && MaterialTraits.has(stack, composition, Material.BRONZE) && stack.isDamaged()) {
            float wear = 0.75F * stack.getDamageValue() / stack.getMaxDamage();
            if(java.util.concurrent.ThreadLocalRandom.current().nextFloat() < wear * wear * wear) amount -= Math.max(1, amount / 2);
        }
        if (amount > 0 && composition != null && MaterialTraits.has(stack, composition, Material.KNIGHTSLIME)
                && java.util.concurrent.ThreadLocalRandom.current().nextFloat() < 0.12F) return 0;
        if(amount > 0 && composition != null && MaterialTraits.has(stack, composition, Material.OBSIDIAN)) {
            float roll = java.util.concurrent.ThreadLocalRandom.current().nextFloat();
            if(roll < .1F) amount = (int)Math.min(Integer.MAX_VALUE, (long)amount * 2);
            else if(roll < .5F) amount = 0;
        }
        if(amount > 0 && entity != null && composition != null && MaterialTraits.head(stack, composition, Material.MANYULLYN)) {
            amount = (int) Math.min(Integer.MAX_VALUE,
                (long) amount + MaterialTraits.effectLevel(entity, MasterForge.INSATIABLE) / 3);
        }
        amount = absorbOverslime(stack, amount);
        if (amount == 0) return 0;
        int remaining = stack.getMaxDamage() - stack.getDamageValue();
        if(amount >= remaining) {
            stack.set(MasterForge.BROKEN.get(), true);
            if(composition != null) updateAttack(stack, composition, true);
            if(entity != null && entity.getUseItem() == stack) entity.stopUsingItem();
            return Math.max(0, remaining - 1);
        }
        return amount;
    }

    private static java.util.function.BooleanSupplier tooltipDetails = () -> false;

    public static void setTooltipDetails(java.util.function.BooleanSupplier details) {
        tooltipDetails = details;
    }

    static boolean showsTooltipDetails(TooltipFlag flag) {
        return flag.isAdvanced() || tooltipDetails.getAsBoolean();
    }

    static void appendOverslimeTooltip(ItemStack stack, Consumer<Component> output) {
        int shield = stack.getOrDefault(MasterForge.OVERSLIME.get(), 0);
        var parts = stack.get(MasterForge.COMPOSITION.get());
        if (parts != null && (shield > 0 || parts.startingOverslime() > 0)) {
            output.accept(Component.translatable("tooltip.masterforge.overslime_charge", shield, parts.overslimeCapacity()));
        }
    }

    static int absorbOverslime(ItemStack stack, int damage) {
        if (damage <= 0) return damage;
        int shield = stack.getOrDefault(MasterForge.OVERSLIME.get(), 0);
        int absorbed = Math.min(shield, damage);
        if (absorbed == 0) return damage;
        if (absorbed == shield) stack.remove(MasterForge.OVERSLIME.get());
        else stack.set(MasterForge.OVERSLIME.get(), shield - absorbed);
        return damage - absorbed;
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return stack.getOrDefault(MasterForge.BROKEN.get(), false) ? 0.1F : super.getDestroySpeed(stack, state);
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        if(stack.getOrDefault(MasterForge.BROKEN.get(), false)) return false;
        if(type == ToolType.MATTOCK) {
            var composition = stack.get(MasterForge.COMPOSITION.get());
            if(composition == null) return false;
            if(state.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_AXE)) {
                return !state.is(ToolModifiers.harvestLevel(stack, composition.head()).incorrectBlocksForDrops());
            }
            return state.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_SHOVEL)
                && !state.is(ToolModifiers.harvestLevel(stack, composition.binding()).incorrectBlocksForDrops());
        }
        return super.isCorrectToolForDrops(stack, state);
    }

    private static Component partName(Material material, ToolPartItem.Kind kind) {
        if(material.fromPack()) return ToolPartItem.packName(material, kind);
        return Component.translatable("item.masterforge." + material.id + "_" + kind.id());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> output, TooltipFlag flag) {
        appendOverslimeTooltip(stack, output);
        community.masterforge.power.PowerCell.tooltip(stack, output);
        switch (stack.getOrDefault(MasterForge.AE_UPGRADE.get(), 0)) {
            case 1 -> output.accept(Component.translatable("tooltip.masterforge.certus_upgrade"));
            case 2 -> output.accept(Component.translatable("tooltip.masterforge.fluix_upgrade"));
            default -> { }
        }
        ToolComposition composition = stack.get(MasterForge.COMPOSITION.get());
        if(composition != null && showsTooltipDetails(flag)) {
            var head = partName(composition.head(), type.head);
            var handle = partName(composition.handle(), type.handle);
            if(type == ToolType.BOLT) output.accept(Component.translatable("tooltip.masterforge.parts", head,
                Component.translatable("item.masterforge." + composition.handle().id + "_arrow_shaft"),
                Component.translatable("item.masterforge.feather_fletching")));
            else if(type.extra == null) output.accept(Component.translatable("tooltip.masterforge.two_parts", head, handle));
            else output.accept(Component.translatable("tooltip.masterforge.parts", head, handle,
                partName(composition.binding(), type.extra)));
            composition.fourth().ifPresent(plate -> output.accept(Component.translatable("tooltip.masterforge.fourth_part",
                partName(plate, type.parts.get(3)))));
        }
        if(composition != null && showsTooltipDetails(flag)) {
            if(composition.head().fromPack()) {
                output.accept(Component.translatable("tooltip.masterforge.pack_repair", composition.head().displayName()));
            } else {
                output.accept(Component.translatable("tooltip.masterforge.repair." + composition.head().id));
            }
            MaterialTraits.addTooltips(stack, composition, output);
            if(type == ToolType.CLEAVER) output.accept(Component.translatable("tooltip.masterforge.cleaver_beheading"));
            var modifiers = ToolModifiers.of(stack);
            int mossLevel = modifiers.points(ToolModifiers.Upgrade.MENDING_MOSS);
            if(mossLevel > 0) output.accept(Component.translatable("tooltip.masterforge.moss_xp",
                stack.getOrDefault(MasterForge.MOSS_XP.get(), 0), MendingMoss.capacity(mossLevel)));
            var fortified = stack.get(MasterForge.FORTIFIED_MATERIAL.get());
            if(fortified != null) output.accept(Component.translatable("tooltip.masterforge.fortified",
                fortified.displayName()));
            output.accept(modifiers.slots(stack, composition));
            output.accept(modifiers.abilitySlots(stack));
        }
        if (composition != null) {
            ToolModifiers.of(stack).addTooltips(output);
            if (!showsTooltipDetails(flag)) output.accept(Component.translatable("tooltip.masterforge.shift_details"));
        }
        if(stack.getOrDefault(MasterForge.BROKEN.get(), false)) {
            output.accept(Component.translatable("tooltip.masterforge.broken"));
        } else {
            output.accept(Component.translatable("tooltip.masterforge.durability", stack.getMaxDamage() - stack.getDamageValue(), stack.getMaxDamage()));
        }
    }
}
