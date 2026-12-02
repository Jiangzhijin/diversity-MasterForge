package community.masterforge.tool;

import java.util.function.Consumer;
import community.masterforge.MasterForge;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

public class ToolPartItem extends Item {
    public enum Kind implements net.minecraft.util.StringRepresentable { HEAD, HANDLE, BINDING, AXE_HEAD, SHOVEL_HEAD, SWORD_BLADE, WIDE_GUARD, SHARPENING_KIT, HAMMER_HEAD, TOUGH_TOOL_ROD, LARGE_PLATE, EXCAVATOR_HEAD, TOUGH_BINDING, BROAD_AXE_HEAD, LARGE_SWORD_BLADE, KAMA_HEAD, SCYTHE_HEAD, HAND_GUARD, CROSS_GUARD, SIGN_HEAD, PAN_HEAD, BOW_LIMB, BOWSTRING, ARROW_SHAFT, ARROW_HEAD, FLETCHING, KNIFE_BLADE, BOLT_CORE, SHARD, ARMOR_CORE, ARMOR_PLATE, ARMOR_LINING;

        public boolean supports(Material material) { return switch(this) {
                case BOWSTRING -> material == Material.STRING || material == Material.VINE
                    || material == Material.SLIMEVINE_BLUE || material == Material.SLIMEVINE_PURPLE;
                case FLETCHING -> material == Material.FEATHER || material == Material.LEAF || material.isSlimeLeaf();
                case BOLT_CORE -> material.castOnly;
                case ARROW_SHAFT -> switch(material.builtin()) {
                    case WOOD, BONE, BLAZE, REED, ICE, END_ROD -> true;
                    default -> false;
                };
                default -> material.structural();
            }; }

        public java.util.List<Material> materials() {
            return java.util.Arrays.stream(Material.values()).filter(this::supports).toList();
        }

        public Material defaultMaterial(Material preferred) {
            if(supports(preferred)) return preferred;
            return switch(this) {
                case BOWSTRING -> Material.STRING;
                case FLETCHING -> Material.FEATHER;
                case BOLT_CORE -> Material.IRON;
                default -> Material.WOOD;
            };
        }

        public boolean patternable() { return this != BOLT_CORE; }

        public boolean castable() { return this != BOWSTRING && this != FLETCHING && this != ARROW_SHAFT && this != BOLT_CORE; }

        public String id() { return name().toLowerCase(java.util.Locale.ROOT); }
        @Override public String getSerializedName() { return id(); }
        public static final com.mojang.serialization.Codec<Kind> CODEC = net.minecraft.util.StringRepresentable.fromEnum(Kind::values);
    }
    public static Material materialOf(ItemStack stack, Material fallback) {
        return stack.getOrDefault(MasterForge.PACK_PART_MATERIAL.get(), fallback);
    }

    public final Material material;
    public final Kind kind;

    public ToolPartItem(Properties properties, Material material, Kind kind) {
        super(properties);
        this.material = material;
        this.kind = kind;
    }

    public static Component packName(Material material, Kind kind) {
        return Component.translatable("item.masterforge.material_equipment", material.displayName(),
            Component.translatable("part.masterforge." + kind.id()));
    }

    @Override
    public void inventoryTick(ItemStack stack, net.minecraft.server.level.ServerLevel level,
                              net.minecraft.world.entity.Entity owner, net.minecraft.world.entity.EquipmentSlot slot) {
        var model = stack.get(net.minecraft.core.component.DataComponents.ITEM_MODEL);
        if (model != null && model.getNamespace().equals(MasterForge.LEGACY_MOD_ID)) {
            stack.set(net.minecraft.core.component.DataComponents.ITEM_MODEL,
                net.minecraft.resources.Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, model.getPath()));
        }
    }

    @Override
    public Component getName(ItemStack stack) {
        var actualMaterial = materialOf(stack, material);
        return actualMaterial.fromPack() ? packName(actualMaterial, kind) : super.getName(stack);
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
            Consumer<Component> output, TooltipFlag flag) {
        Material actual = materialOf(stack, material);
        if (kind == Kind.BOW_LIMB || kind == Kind.BOWSTRING || kind == Kind.FLETCHING || kind == Kind.ARROW_SHAFT) {
            output.accept(ProjectileMaterials.stats(kind, actual));
        }
        if (ModularTool.showsTooltipDetails(flag) && kind.patternable()) {
            output.accept(Component.translatable("tooltip.masterforge.part_material", actual.displayName()));
            if (kind.supports(actual) && kind.castable()) {
                output.accept(Component.translatable("tooltip.masterforge.part_volume", community.masterforge.parts.PartProduction.castingVolume(kind)));
            }
            actual.packTraits().forEach(trait -> output.accept(trait.tooltip()));
        }
        if(kind == Kind.BOLT_CORE) {
            var shaft = stack.getOrDefault(community.masterforge.MasterForge.BOLT_SHAFT.get(), Material.WOOD);
            output.accept(Component.translatable("tooltip.masterforge.bolt_shaft",
                Component.translatable("item.masterforge." + shaft.id + "_arrow_shaft")));
        }
        if(kind == Kind.SHARPENING_KIT) output.accept(Component.translatable("tooltip.masterforge.sharpening_kit"));
    }
}
