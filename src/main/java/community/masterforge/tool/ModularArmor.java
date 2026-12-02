package community.masterforge.tool;

import community.masterforge.MasterForge;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

public final class ModularArmor extends Item {
    static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final ResourceKey<EquipmentAsset> FORGED_ASSET = ResourceKey.create(EquipmentAssets.ROOT_ID,
        Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "forged_armor"));
    private final ArmorType type;

    private static void updateEquipmentAsset(ItemStack stack) {
        var equip = stack.get(DataComponents.EQUIPPABLE);
        if (equip == null || equip.assetId().isEmpty()) return;
        var previous = equip.assetId().get();
        var id = previous.identifier();
        boolean legacyAsset = id.getNamespace().equals(MasterForge.LEGACY_MOD_ID)
            && (id.getPath().equals("forged_armor") || id.getPath().startsWith("forged_materials/"));
        boolean olderVariant = id.getNamespace().equals(MasterForge.MOD_ID) && id.getPath().startsWith("forged_materials/");
        if (!previous.equals(EquipmentAssets.LEATHER) && !legacyAsset && !olderVariant) return;
        stack.set(DataComponents.EQUIPPABLE, new Equippable(equip.slot(), equip.equipSound(),
            java.util.Optional.of(FORGED_ASSET), equip.cameraOverlay(), equip.allowedEntities(),
            equip.dispensable(), equip.swappable(), equip.damageOnHurt(), equip.equipOnInteract(),
            equip.canBeSheared(), equip.shearingSound()));
    }

    public ModularArmor(Properties properties, ArmorType type) {
        super(properties.humanoidArmor(ArmorMaterials.LEATHER, type).enchantable(15)
            .component(DataComponents.EQUIPPABLE, Equippable.builder(type.getSlot())
                .setEquipSound(ArmorMaterials.IRON.equipSound()).setAsset(FORGED_ASSET).build()));
        this.type = type;
    }

    public static final java.util.List<ToolPartItem.Kind> PARTS = java.util.List.of(
        ToolPartItem.Kind.ARMOR_CORE, ToolPartItem.Kind.ARMOR_PLATE, ToolPartItem.Kind.ARMOR_LINING);

    public static ItemStack assembleAtStation(CraftingInput input, int armorIndex) {
        var parts = new java.util.ArrayList<ItemStack>(4);
        parts.add(MasterForge.armorPattern(armorIndex));
        var found = java.util.EnumSet.noneOf(ToolPartItem.Kind.class);
        for (var stack : input.items()) {
            if (!(stack.getItem() instanceof ToolPartItem part) || !PARTS.contains(part.kind) || !found.add(part.kind)) {
                return ItemStack.EMPTY;
            }
            parts.add(stack);
        }
        return found.size() == PARTS.size() ? assemble(CraftingInput.of(4, 1, parts)) : ItemStack.EMPTY;
    }

    public static ItemStack assemble(CraftingInput input) {
        ItemStack shell = ItemStack.EMPTY;
        Material core = null;
        Material plate = null;
        Material lining = null;
        for (var stack : input.items()) {
            if (stack.isEmpty()) continue;
            if (stack.getItem() instanceof ToolPartItem part) {
                if ((part.kind == ToolPartItem.Kind.HEAD || part.kind == ToolPartItem.Kind.ARMOR_CORE) && core == null) {
                    core = ToolPartItem.materialOf(stack, part.material);
                } else if ((part.kind == ToolPartItem.Kind.LARGE_PLATE || part.kind == ToolPartItem.Kind.ARMOR_PLATE) && plate == null) {
                    plate = ToolPartItem.materialOf(stack, part.material);
                } else if ((part.kind == ToolPartItem.Kind.TOUGH_BINDING || part.kind == ToolPartItem.Kind.ARMOR_LINING) && lining == null) {
                    lining = ToolPartItem.materialOf(stack, part.material);
                } else return ItemStack.EMPTY;
            } else if (shell.isEmpty()) {
                shell = stack;
            } else return ItemStack.EMPTY;
        }
        boolean pattern = shell.getItem() instanceof Pattern;
        boolean reforge = shell.getItem() instanceof ModularArmor;
        if (plate == null || lining == null || (shell.isDamaged() && !reforge)
            || ((pattern || reforge) != (core != null))) return ItemStack.EMPTY;
        ModularArmor armor;
        if (reforge) armor = (ModularArmor) shell.getItem();
        else if (pattern) {
            var type = ((Pattern) shell.getItem()).type;
            armor = switch (type) {
                case HELMET -> MasterForge.FORGED_HELMET.get();
                case CHESTPLATE -> MasterForge.FORGED_CHESTPLATE.get();
                case LEGGINGS -> MasterForge.FORGED_LEGGINGS.get();
                case BOOTS -> MasterForge.FORGED_BOOTS.get();
                default -> throw new IllegalStateException("Unsupported armor slot");
            };
        } else {
            core = plate;
            if (shell.is(Items.LEATHER_HELMET)) armor = MasterForge.FORGED_HELMET.get();
            else if (shell.is(Items.LEATHER_CHESTPLATE)) armor = MasterForge.FORGED_CHESTPLATE.get();
            else if (shell.is(Items.LEATHER_LEGGINGS)) armor = MasterForge.FORGED_LEGGINGS.get();
            else if (shell.is(Items.LEATHER_BOOTS)) armor = MasterForge.FORGED_BOOTS.get();
            else return ItemStack.EMPTY;
        }

        var result = armor.getDefaultInstance();
        var composition = new ToolComposition(core, lining, plate, java.util.Optional.empty());
        result.set(MasterForge.COMPOSITION.get(), composition);
        result.set(DataComponents.DYED_COLOR, new DyedItemColor(plate.color));
        updateEquipmentAsset(result);
        var modifiers = ToolModifiers.of(shell);
        if (reforge && !modifiers.fits(shell, composition)) return ItemStack.EMPTY;
        result.set(DataComponents.MAX_DAMAGE, armor.durability(composition, modifiers));
        result.set(MasterForge.ARMOR_DURABILITY_UPGRADED.get(), true);
        result.set(MasterForge.MODIFIERS.get(), modifiers);
        modifiers.applyNetheriteItemResistance(result);
        if (reforge && shell.has(MasterForge.ARMOR_VISION.get())) {
            result.set(MasterForge.ARMOR_VISION.get(), shell.get(MasterForge.ARMOR_VISION.get()));
        }
        int shield = reforge ? Math.min(shell.getOrDefault(MasterForge.OVERSLIME.get(), 0), composition.overslimeCapacity())
            : composition.startingOverslime();
        if (shield > 0) result.set(MasterForge.OVERSLIME.get(), shield);
        if (shell.getOrDefault(MasterForge.BROKEN.get(), false)) {
            result.set(MasterForge.BROKEN.get(), true);
        }
        armor.updateArmorAttributes(result, plate, lining);
        result.set(DataComponents.ENCHANTMENTS, shell.getOrDefault(DataComponents.ENCHANTMENTS,
            net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY));
        var trim = shell.get(DataComponents.TRIM);
        if (trim != null) result.set(DataComponents.TRIM, trim);
        if (reforge) {
            long oldMax = (long) shell.getMaxDamage()
                * (shell.has(MasterForge.ARMOR_DURABILITY_UPGRADED.get()) ? 1 : 5);
            double wear = (double) shell.getDamageValue() / Math.max(1L, oldMax);
            result.setDamageValue((int) Math.clamp(Math.round(wear * result.getMaxDamage()),
                0L, result.getMaxDamage() - 1L));
        }
        var name = shell.get(DataComponents.CUSTOM_NAME);
        if (name != null) result.set(DataComponents.CUSTOM_NAME, name);
        return result;
    }

    private int durability(ToolComposition parts, ToolModifiers modifiers) {
        var core = parts.head();
        var plate = parts.binding();
        var lining = parts.handle();
        long grade = Math.max(8, Math.round(
            (core.armorStats().coreDurability().orElse(core.headDurability * .048F)
                + plate.armorStats().platesDurability().orElse(plate.extraDurability * .09F)
                + lining.armorStats().trimDurability().orElse(lining.handleDurability * .12F))
                * core.armorStats().coreMultiplier() * lining.handleMultiplier));
        long base = grade * type.getDurability(1);
        long upgraded = base + 250L * modifiers.points(ToolModifiers.Upgrade.DIAMOND)
            + (base / 2) * modifiers.points(ToolModifiers.Upgrade.EMERALD)
            + (base / 5) * modifiers.points(ToolModifiers.Upgrade.NETHERITE);
        return (int) Math.min(Integer.MAX_VALUE, 5 * upgraded);
    }

    private void updateArmorAttributes(ItemStack stack, Material plate, Material lining) {
        if (stack.getOrDefault(MasterForge.BROKEN.get(), false)) {
            stack.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder().build());
            return;
        }
        var modifiers = ToolModifiers.of(stack);
        int defense = switch (type) {
            case HELMET, BOOTS -> 1 + plate.headDurability / 375;
            case CHESTPLATE -> 3 + plate.headDurability / 260;
            case LEGGINGS -> 2 + plate.headDurability / 300;
            default -> throw new IllegalStateException("Unsupported armor slot");
        };
        var slot = EquipmentSlotGroup.bySlot(type.getSlot());
        var id = Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "forged_" + type.getName());
        var attributes = ItemAttributeModifiers.builder().add(Attributes.ARMOR,
            new AttributeModifier(id, plate.armorStats().platesArmor().orElse((float) defense) + modifiers.points(ToolModifiers.Upgrade.DIAMOND), AttributeModifier.Operation.ADD_VALUE), slot);
        float toughness = plate.armorStats().platesToughness().orElse(plate.headDurability / 400F)
            + lining.armorStats().trimToughness().orElse(lining.extraDurability / 140F);
        toughness += modifiers.points(ToolModifiers.Upgrade.EMERALD) + modifiers.points(ToolModifiers.Upgrade.NETHERITE);
        float knockback = lining.armorStats().trimKnockbackResistance() + .05F * modifiers.points(ToolModifiers.Upgrade.NETHERITE);
        if (knockback > 0F) {
            attributes.add(Attributes.KNOCKBACK_RESISTANCE,
                new AttributeModifier(id, knockback, AttributeModifier.Operation.ADD_VALUE), slot);
        }
        attributes.add(Attributes.ARMOR_TOUGHNESS,
            new AttributeModifier(id, toughness, AttributeModifier.Operation.ADD_VALUE), slot);
        if (modifiers.points(ToolModifiers.Upgrade.HIGH_STEP) > 0) {
            attributes.add(Attributes.STEP_HEIGHT,
                new AttributeModifier(id, 0.5, AttributeModifier.Operation.ADD_VALUE), slot);
        }
        int cushion = modifiers.points(ToolModifiers.Upgrade.FALL_CUSHION);
        if (cushion > 0) {
            attributes.add(Attributes.SAFE_FALL_DISTANCE,
                new AttributeModifier(id, cushion, AttributeModifier.Operation.ADD_VALUE), slot);
        }
        int respiration = modifiers.points(ToolModifiers.Upgrade.RESPIRATION);
        if (respiration > 0) attributes.add(Attributes.OXYGEN_BONUS,
            new AttributeModifier(id, respiration, AttributeModifier.Operation.ADD_VALUE), slot);
        if (modifiers.points(ToolModifiers.Upgrade.AQUA_AFFINITY) > 0) attributes.add(Attributes.SUBMERGED_MINING_SPEED,
            new AttributeModifier(id, 0.8, AttributeModifier.Operation.ADD_VALUE), slot);
        int depth = modifiers.points(ToolModifiers.Upgrade.DEPTH_STRIDER);
        if (depth > 0) attributes.add(Attributes.WATER_MOVEMENT_EFFICIENCY,
            new AttributeModifier(id, depth / 3.0, AttributeModifier.Operation.ADD_VALUE), slot);
        int swiftness = modifiers.points(ToolModifiers.Upgrade.SWIFTNESS);
        if (swiftness > 0) attributes.add(Attributes.MOVEMENT_SPEED,
            new AttributeModifier(id, swiftness * 0.03, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL), slot);
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, attributes.build());
    }

    @Override
    public <T extends net.minecraft.world.entity.LivingEntity> int damageItem(
            ItemStack stack, int amount, @org.jspecify.annotations.Nullable T entity, Consumer<ItemStack> onBroken) {
        if (stack.getOrDefault(MasterForge.BROKEN.get(), false)) return 0;
        if (entity != null && entity.hasInfiniteMaterials()) return 0;
        var parts = stack.get(MasterForge.COMPOSITION.get());
        if (parts != null) amount = ModularTool.absorbOverslime(stack, amount);
        int remaining = stack.getMaxDamage() - stack.getDamageValue();
        if (parts == null || amount <= 0 || amount < remaining) return amount;
        stack.set(MasterForge.BROKEN.get(), true);
        updateArmorAttributes(stack, parts.binding(), parts.handle());
        return Math.max(0, remaining - 1);
    }

    public static ItemStack applySoulbound(CraftingInput input) {
        var items = input.items().stream().filter(stack -> !stack.isEmpty()).toList();
        if (items.size() != 2) return ItemStack.EMPTY;
        var armor = items.getFirst().getItem() instanceof ModularArmor ? items.getFirst() : items.getLast();
        var catalyst = armor == items.getFirst() ? items.getLast() : items.getFirst();
        var soulbound = ToolModifiers.Upgrade.SOULBOUND;
        var modifiers = ToolModifiers.of(armor);
        if (!(armor.getItem() instanceof ModularArmor) || !armor.has(MasterForge.COMPOSITION.get())
                || !catalyst.is(soulbound.ingredient.get()) || modifiers.points(soulbound) != 0) return ItemStack.EMPTY;
        var progress = new java.util.EnumMap<ToolModifiers.Upgrade, Integer>(ToolModifiers.Upgrade.class);
        progress.putAll(modifiers.progress());
        progress.put(soulbound, 1);
        var result = armor.copyWithCount(1);
        result.set(MasterForge.MODIFIERS.get(), new ToolModifiers(progress));
        return result;
    }

    public static ItemStack applyArmorUpgrade(CraftingInput input) {
        var items = input.items().stream().filter(stack -> !stack.isEmpty()).toList();
        if (items.size() < 2 || items.size() > 3) return ItemStack.EMPTY;
        var stack = items.stream().filter(item -> item.getItem() instanceof ModularArmor).findFirst().orElse(ItemStack.EMPTY);
        if (!(stack.getItem() instanceof ModularArmor armor)
                || stack.getOrDefault(MasterForge.BROKEN.get(), false)) return ItemStack.EMPTY;
        var parts = stack.get(MasterForge.COMPOSITION.get());
        if (parts == null) return ItemStack.EMPTY;
        var ingredients = items.stream().filter(item -> item != stack).toList();
        var upgrade = ingredients.size() == 1 ? armor.upgradeFor(ingredients.getFirst())
            : ingredients.stream().anyMatch(item -> item.is(Items.NETHERITE_INGOT))
                && ingredients.stream().anyMatch(item -> item.is(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE))
                ? ToolModifiers.Upgrade.NETHERITE : null;
        if (upgrade == null) return ItemStack.EMPTY;
        var modifiers = ToolModifiers.of(stack);
        int points = modifiers.points(upgrade);
        if (points >= upgrade.maximum()) return ItemStack.EMPTY;

        var progress = new java.util.EnumMap<ToolModifiers.Upgrade, Integer>(ToolModifiers.Upgrade.class);
        progress.putAll(modifiers.progress());
        progress.put(upgrade, points + 1);
        var result = stack.copyWithCount(1);
        var updated = new ToolModifiers(progress);
        if (!updated.fits(stack, parts)) return ItemStack.EMPTY;
        result.set(MasterForge.MODIFIERS.get(), updated);
        if (upgrade == ToolModifiers.Upgrade.NETHERITE || upgrade == ToolModifiers.Upgrade.DIAMOND
                || upgrade == ToolModifiers.Upgrade.EMERALD) {
            int max = armor.durability(parts, updated);
            result.set(DataComponents.MAX_DAMAGE, max);
            result.set(MasterForge.ARMOR_DURABILITY_UPGRADED.get(), true);
            if (upgrade == ToolModifiers.Upgrade.EMERALD) {
                result.setDamageValue(Math.max(0, stack.getDamageValue() - max / 2));
            }
        }
        updated.applyNetheriteItemResistance(result);
        armor.updateArmorAttributes(result, parts.binding(), parts.handle());
        return result;
    }

    private ToolModifiers.Upgrade upgradeFor(ItemStack reagent) {
        if (reagent.is(Items.DIAMOND)) return ToolModifiers.Upgrade.DIAMOND;
        if (reagent.is(Items.EMERALD)) return ToolModifiers.Upgrade.EMERALD;
        var choices = switch (type) {
            case HELMET -> java.util.List.of(ToolModifiers.Upgrade.NIGHT_VISION, ToolModifiers.Upgrade.RESPIRATION,
                ToolModifiers.Upgrade.AQUA_AFFINITY);
            case CHESTPLATE -> java.util.List.of(ToolModifiers.Upgrade.PROTECTION, ToolModifiers.Upgrade.FIRE_PROTECTION,
                ToolModifiers.Upgrade.BLAST_PROTECTION, ToolModifiers.Upgrade.PROJECTILE_PROTECTION);
            case LEGGINGS -> java.util.List.of(ToolModifiers.Upgrade.SWIFTNESS);
            case BOOTS -> java.util.List.of(ToolModifiers.Upgrade.HIGH_STEP, ToolModifiers.Upgrade.FALL_CUSHION,
                ToolModifiers.Upgrade.DEPTH_STRIDER, ToolModifiers.Upgrade.FROST_WALKER);
            default -> java.util.List.<ToolModifiers.Upgrade>of();
        };
        return choices.stream().filter(upgrade -> reagent.is(upgrade.ingredient.get())).findFirst().orElse(null);
    }

    static float damageProtection(net.minecraft.world.entity.LivingEntity wearer,
                                  net.minecraft.world.damagesource.DamageSource source) {
        var stack = wearer.getItemBySlot(EquipmentSlot.CHEST);
        if (!stack.is(MasterForge.FORGED_CHESTPLATE.get()) || stack.getOrDefault(MasterForge.BROKEN.get(), false)
                || source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)
                || source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_ENCHANTMENTS)) return 0F;
        var modifiers = ToolModifiers.of(stack);
        int general = modifiers.points(ToolModifiers.Upgrade.PROTECTION);
        int specialized = 0;
        if (source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE)) {
            specialized = Math.max(specialized, modifiers.points(ToolModifiers.Upgrade.FIRE_PROTECTION));
        }
        if (source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)) {
            specialized = Math.max(specialized, modifiers.points(ToolModifiers.Upgrade.BLAST_PROTECTION));
        }
        if (source.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE)) {
            specialized = Math.max(specialized, modifiers.points(ToolModifiers.Upgrade.PROJECTILE_PROTECTION));
        }
        return Math.clamp(general * 0.04F + specialized * 0.08F, 0F, 0.24F);
    }

    static void toggleNightVision(net.minecraft.server.level.ServerPlayer player) {
        var helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        if (player.isSpectator() || !hasNightVision(helmet)) return;
        boolean enabled = !helmet.getOrDefault(MasterForge.ARMOR_VISION.get(), false);
        helmet.set(MasterForge.ARMOR_VISION.get(), enabled);
        player.sendOverlayMessage(Component.translatable(enabled
            ? "message.masterforge.vision_enabled" : "message.masterforge.vision_disabled"));
    }

    private static boolean hasNightVision(ItemStack helmet) {
        return helmet.is(MasterForge.FORGED_HELMET.get()) && !helmet.getOrDefault(MasterForge.BROKEN.get(), false)
            && ToolModifiers.of(helmet).points(ToolModifiers.Upgrade.NIGHT_VISION) > 0;
    }

    public static ItemStack repair(CraftingInput input) {
        var items = input.items().stream().filter(stack -> !stack.isEmpty()).toList();
        if (items.size() != 2) return ItemStack.EMPTY;
        var armor = items.getFirst().getItem() instanceof ModularArmor ? items.getFirst() : items.getLast();
        var material = armor == items.getFirst() ? items.getLast() : items.getFirst();
        if (!(armor.getItem() instanceof ModularArmor item)
                || !armor.isDamaged() && !armor.getOrDefault(MasterForge.BROKEN.get(), false)) return ItemStack.EMPTY;
        var parts = armor.get(MasterForge.COMPOSITION.get());
        if (parts == null || !parts.head().acceptsRepairMaterial(material)) return ItemStack.EMPTY;
        var repaired = armor.copyWithCount(1);
        repaired.setDamageValue(Math.max(0, armor.getDamageValue() - Math.max(1, armor.getMaxDamage() / 4)));
        repaired.remove(MasterForge.BROKEN.get());
        item.updateArmorAttributes(repaired, parts.binding(), parts.handle());
        return repaired;
    }

    @Override
    public void inventoryTick(ItemStack stack, net.minecraft.server.level.ServerLevel level,
                              net.minecraft.world.entity.Entity owner, EquipmentSlot slot) {
        if (slot == EquipmentSlot.HEAD && owner instanceof net.minecraft.server.level.ServerPlayer player
                && !player.isSpectator() && player.tickCount % 20 == 0
                && hasNightVision(stack) && stack.getOrDefault(MasterForge.ARMOR_VISION.get(), false)) {
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                net.minecraft.world.effect.MobEffects.NIGHT_VISION, 240, 0, true, false, false));
        }
        updateEquipmentAsset(stack);
        if (stack.has(MasterForge.COMPOSITION.get()) && !stack.has(MasterForge.ARMOR_DURABILITY_UPGRADED.get())) {
            stack.set(DataComponents.MAX_DAMAGE, (int) Math.clamp(5L * stack.getMaxDamage(), 1L, Integer.MAX_VALUE));
            stack.set(MasterForge.ARMOR_DURABILITY_UPGRADED.get(), true);
        }
    }

    @Override
    public Component getName(ItemStack stack) {
        var parts = stack.get(MasterForge.COMPOSITION.get());
        return parts == null ? super.getName(stack)
            : Component.translatable("item.masterforge.material_equipment", parts.binding().displayName(), super.getName(stack));
    }

    public static final class Pattern extends Item {
        private final ArmorType type;

        public Pattern(Properties properties, ArmorType type) {
            super(properties);
            this.type = type;
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> output, TooltipFlag flag) {
        ModularTool.appendOverslimeTooltip(stack, output);
        if (stack.getOrDefault(MasterForge.BROKEN.get(), false)) {
            output.accept(Component.translatable("tooltip.masterforge.armor_broken"));
        }
        var parts = stack.get(MasterForge.COMPOSITION.get());
        if (parts == null) return;
        var modifiers = ToolModifiers.of(stack);
        modifiers.addTooltips(output);
        output.accept(Component.translatable("tooltip.masterforge.durability",
            stack.getMaxDamage() - stack.getDamageValue(), stack.getMaxDamage()));
        if (!ModularTool.showsTooltipDetails(flag)) {
            output.accept(Component.translatable("tooltip.masterforge.shift_details"));
            return;
        }
        output.accept(modifiers.slots(stack, parts));
        output.accept(modifiers.abilitySlots(stack));
        output.accept(Component.translatable("tooltip.masterforge.armor_parts",
            parts.head().displayName(), parts.binding().displayName(), parts.handle().displayName()));
        PackTrait.of(parts).forEach(trait -> output.accept(trait.tooltip()));
    }
}
