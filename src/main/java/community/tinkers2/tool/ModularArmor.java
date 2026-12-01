package community.tinkers2.tool;

import community.tinkers2.Tinkers2;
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
        Identifier.fromNamespaceAndPath(Tinkers2.MOD_ID, "forged_armor"));
    private static final java.util.Set<String> PAINTED_MATERIALS = loadPaintedMaterials();
    private final ArmorType type;

    private static java.util.Set<String> loadPaintedMaterials() {
        try (var stream = ModularArmor.class.getResourceAsStream("/toolforge-armor-materials.txt")) {
            if (stream == null) return java.util.Set.of();
            try (var reader = new java.io.BufferedReader(new java.io.InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8))) {
                return reader.lines().collect(java.util.stream.Collectors.toUnmodifiableSet());
            }
        } catch (java.io.IOException exception) {
            throw new java.io.UncheckedIOException(exception);
        }
    }

    private static ResourceKey<EquipmentAsset> assetFor(ItemStack stack) {
        var parts = stack.get(Tinkers2.COMPOSITION.get());
        if (parts == null || !PAINTED_MATERIALS.contains(parts.binding().id)) return FORGED_ASSET;
        var material = parts.binding();
        var path = material.fromPack() ? material.id.replace(':', '/') : "builtin/" + material.id;
        return ResourceKey.create(EquipmentAssets.ROOT_ID, Identifier.fromNamespaceAndPath(Tinkers2.MOD_ID,
            "forged_materials/" + path));
    }

    private static void updateEquipmentAsset(ItemStack stack) {
        var equip = stack.get(DataComponents.EQUIPPABLE);
        if (equip == null || equip.assetId().isEmpty()) return;
        var previous = equip.assetId().get();
        var id = previous.identifier();
        if (!previous.equals(EquipmentAssets.LEATHER) && !previous.equals(FORGED_ASSET)
                && !(id.getNamespace().equals(Tinkers2.MOD_ID) && id.getPath().startsWith("forged_materials/"))) return;
        var target = assetFor(stack);
        if (previous.equals(target)) return;
        stack.set(DataComponents.EQUIPPABLE, new Equippable(equip.slot(), equip.equipSound(),
            java.util.Optional.of(target), equip.cameraOverlay(), equip.allowedEntities(),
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
        parts.add(Tinkers2.armorPattern(armorIndex));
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
                case HELMET -> Tinkers2.FORGED_HELMET.get();
                case CHESTPLATE -> Tinkers2.FORGED_CHESTPLATE.get();
                case LEGGINGS -> Tinkers2.FORGED_LEGGINGS.get();
                case BOOTS -> Tinkers2.FORGED_BOOTS.get();
                default -> throw new IllegalStateException("Unsupported armor slot");
            };
        } else {
            core = plate;
            if (shell.is(Items.LEATHER_HELMET)) armor = Tinkers2.FORGED_HELMET.get();
            else if (shell.is(Items.LEATHER_CHESTPLATE)) armor = Tinkers2.FORGED_CHESTPLATE.get();
            else if (shell.is(Items.LEATHER_LEGGINGS)) armor = Tinkers2.FORGED_LEGGINGS.get();
            else if (shell.is(Items.LEATHER_BOOTS)) armor = Tinkers2.FORGED_BOOTS.get();
            else return ItemStack.EMPTY;
        }

        var result = armor.getDefaultInstance();
        result.set(Tinkers2.COMPOSITION.get(), new ToolComposition(core, lining, plate, java.util.Optional.empty()));
        result.set(DataComponents.DYED_COLOR, new DyedItemColor(plate.color));
        updateEquipmentAsset(result);
        int durabilityGrade = Math.max(8, Math.round(
            (core.headDurability * .048F + plate.extraDurability * .09F + lining.handleDurability * .12F)
                * lining.handleMultiplier));
        result.set(DataComponents.MAX_DAMAGE, 5 * armor.type.getDurability(durabilityGrade));
        result.set(Tinkers2.ARMOR_DURABILITY_UPGRADED.get(), true);
        result.set(Tinkers2.MODIFIERS.get(), ToolModifiers.of(shell));
        if (shell.getOrDefault(Tinkers2.BROKEN.get(), false)) {
            result.set(Tinkers2.BROKEN.get(), true);
        }
        armor.updateArmorAttributes(result, plate, lining);
        result.set(DataComponents.ENCHANTMENTS, shell.getOrDefault(DataComponents.ENCHANTMENTS,
            net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY));
        var trim = shell.get(DataComponents.TRIM);
        if (trim != null) result.set(DataComponents.TRIM, trim);
        if (reforge) {
            result.setDamageValue(Math.min(result.getMaxDamage() - 1,
                Math.round((float) shell.getDamageValue() / (shell.getMaxDamage() * (shell.has(Tinkers2.ARMOR_DURABILITY_UPGRADED.get()) ? 1 : 5)) * result.getMaxDamage())));
        }
        var name = shell.get(DataComponents.CUSTOM_NAME);
        if (name != null) result.set(DataComponents.CUSTOM_NAME, name);
        return result;
    }

    private void updateArmorAttributes(ItemStack stack, Material plate, Material lining) {
        if (stack.getOrDefault(Tinkers2.BROKEN.get(), false)) {
            stack.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder().build());
            return;
        }
        int defense = switch (type) {
            case HELMET, BOOTS -> 1 + plate.headDurability / 375;
            case CHESTPLATE -> 3 + plate.headDurability / 260;
            case LEGGINGS -> 2 + plate.headDurability / 300;
            default -> throw new IllegalStateException("Unsupported armor slot");
        };
        var slot = EquipmentSlotGroup.bySlot(type.getSlot());
        var id = Identifier.fromNamespaceAndPath(Tinkers2.MOD_ID, "forged_" + type.getName());
        var attributes = ItemAttributeModifiers.builder().add(Attributes.ARMOR,
            new AttributeModifier(id, defense, AttributeModifier.Operation.ADD_VALUE), slot);
        float toughness = plate.headDurability / 400F + lining.extraDurability / 140F;
        attributes.add(Attributes.ARMOR_TOUGHNESS,
            new AttributeModifier(id, toughness, AttributeModifier.Operation.ADD_VALUE), slot);
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, attributes.build());
    }

    @Override
    public <T extends net.minecraft.world.entity.LivingEntity> int damageItem(
            ItemStack stack, int amount, @org.jspecify.annotations.Nullable T entity, Consumer<ItemStack> onBroken) {
        if (stack.getOrDefault(Tinkers2.BROKEN.get(), false)) return 0;
        var parts = stack.get(Tinkers2.COMPOSITION.get());
        int remaining = stack.getMaxDamage() - stack.getDamageValue();
        if (parts == null || amount <= 0 || amount < remaining) return amount;
        stack.set(Tinkers2.BROKEN.get(), true);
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
        if (!(armor.getItem() instanceof ModularArmor) || !armor.has(Tinkers2.COMPOSITION.get())
                || !catalyst.is(soulbound.ingredient.get()) || modifiers.points(soulbound) != 0) return ItemStack.EMPTY;
        var progress = new java.util.EnumMap<ToolModifiers.Upgrade, Integer>(ToolModifiers.Upgrade.class);
        progress.putAll(modifiers.progress());
        progress.put(soulbound, 1);
        var result = armor.copyWithCount(1);
        result.set(Tinkers2.MODIFIERS.get(), new ToolModifiers(progress));
        return result;
    }

    public static ItemStack repair(CraftingInput input) {
        var items = input.items().stream().filter(stack -> !stack.isEmpty()).toList();
        if (items.size() != 2) return ItemStack.EMPTY;
        var armor = items.getFirst().getItem() instanceof ModularArmor ? items.getFirst() : items.getLast();
        var material = armor == items.getFirst() ? items.getLast() : items.getFirst();
        if (!(armor.getItem() instanceof ModularArmor item)
                || !armor.isDamaged() && !armor.getOrDefault(Tinkers2.BROKEN.get(), false)) return ItemStack.EMPTY;
        var parts = armor.get(Tinkers2.COMPOSITION.get());
        if (parts == null || !parts.head().acceptsRepairMaterial(material)) return ItemStack.EMPTY;
        var repaired = armor.copyWithCount(1);
        repaired.setDamageValue(Math.max(0, armor.getDamageValue() - Math.max(1, armor.getMaxDamage() / 4)));
        repaired.remove(Tinkers2.BROKEN.get());
        item.updateArmorAttributes(repaired, parts.binding(), parts.handle());
        return repaired;
    }

    @Override
    public void inventoryTick(ItemStack stack, net.minecraft.server.level.ServerLevel level,
                              net.minecraft.world.entity.Entity owner, EquipmentSlot slot) {
        updateEquipmentAsset(stack);
        if (stack.has(Tinkers2.COMPOSITION.get()) && !stack.has(Tinkers2.ARMOR_DURABILITY_UPGRADED.get())) {
            stack.set(DataComponents.MAX_DAMAGE, 5 * stack.getMaxDamage());
            stack.set(Tinkers2.ARMOR_DURABILITY_UPGRADED.get(), true);
        }
    }

    @Override
    public Component getName(ItemStack stack) {
        var parts = stack.get(Tinkers2.COMPOSITION.get());
        return parts == null ? super.getName(stack)
            : Component.translatable("item.tinkers2.material_equipment", parts.binding().displayName(), super.getName(stack));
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
        var parts = stack.get(Tinkers2.COMPOSITION.get());
        if (parts == null) return;
        output.accept(Component.translatable("tooltip.tinkers2.armor_parts",
            parts.head().displayName(), parts.binding().displayName(), parts.handle().displayName()));
        PackTrait.of(parts).forEach(trait -> output.accept(trait.tooltip()));
    }
}
