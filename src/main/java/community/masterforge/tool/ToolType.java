package community.masterforge.tool;

import java.util.List;
import java.util.Optional;
import java.util.function.ToDoubleFunction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

import static community.masterforge.tool.ToolPartItem.Kind.*;

public enum ToolType {
    PICKAXE("pickaxe", HEAD, BINDING, BlockTags.MINEABLE_WITH_PICKAXE, 1F, 0F, 1.2F),
    AXE("axe", AXE_HEAD, BINDING, BlockTags.MINEABLE_WITH_AXE, 1.1F, 0.5F, 1.1F),
    SHOVEL("shovel", SHOVEL_HEAD, BINDING, BlockTags.MINEABLE_WITH_SHOVEL, 0.9F, 0F, 1F),
    BROADSWORD("broadsword", SWORD_BLADE, WIDE_GUARD, null, 1F, 1F, 1.6F),
    HAMMER("hammer", BlockTags.MINEABLE_WITH_PICKAXE, 1.2F, 0.8F, 2.5F, 0.4F, 1, true,
        TOUGH_TOOL_ROD, HAMMER_HEAD, LARGE_PLATE, LARGE_PLATE),
    EXCAVATOR("excavator", BlockTags.MINEABLE_WITH_SHOVEL, 1.25F, 0.7F, 1.75F, 0.28F, 1, false,
        TOUGH_TOOL_ROD, EXCAVATOR_HEAD, LARGE_PLATE, TOUGH_BINDING),
    LUMBERAXE("lumberaxe", BlockTags.MINEABLE_WITH_AXE, 1.2F, 2F, 0.8F, 2F, 0.35F, 3, false,
        List.of(TOUGH_TOOL_ROD, BROAD_AXE_HEAD, LARGE_PLATE, TOUGH_BINDING)),
    CLEAVER("cleaver", null, 1.56F, 3F / 1.3F, 0.7F, 2F, 1F, 0, false,
        List.of(TOUGH_TOOL_ROD, LARGE_SWORD_BLADE, LARGE_PLATE, TOUGH_TOOL_ROD)),
    KAMA("kama", KAMA_HEAD, BINDING, PlantTag.MINEABLE, 1F, 0F, 1.3F),
    SCYTHE("scythe", PlantTag.MINEABLE, 0.75F, 0.9F, 2.2F, 1F, 3, false,
        TOUGH_TOOL_ROD, SCYTHE_HEAD, TOUGH_BINDING, TOUGH_TOOL_ROD),
    MATTOCK("mattock", BlockTags.MINEABLE_WITH_AXE, 0.9F, 3F, 0.9F, 1F, 0.95F, 0, false,
        List.of(HANDLE, AXE_HEAD, SHOVEL_HEAD)),
    KATANA("katana", null, 1F, 1F, 1.8F, 1F, 1F, 0, false,
        List.of(HANDLE, SWORD_BLADE, CROSS_GUARD, TOUGH_BINDING)),
    LONGSWORD("longsword", null, 1.1F, 0.5F, 1.4F, 1.05F, 1F, 0, false,
        List.of(HANDLE, SWORD_BLADE, HAND_GUARD)),
    RAPIER("rapier", null, 0.55F, 0F, 3F, 0.8F, 1F, 0, false,
        List.of(HANDLE, SWORD_BLADE, CROSS_GUARD)),
    BATTLE_SIGN("battle_sign", null, 0.86F, 0F, 1.2F, 1F, 1F, 0, false,
        List.of(HANDLE, SIGN_HEAD)),
    FRY_PAN("fry_pan", null, 1F, 0F, 1.4F, 1F, 1F, 0, false,
        List.of(HANDLE, PAN_HEAD)),
    SHORTBOW("shortbow", null, 0.7F, 1.5F, 1F, 1F, 0, false, BOW_LIMB, BOW_LIMB, BOWSTRING),
    LONGBOW("longbow", null, 0.8F, 1.3F, 1.4F, 1F, 0, false, BOW_LIMB, BOW_LIMB, LARGE_PLATE, BOWSTRING),
    CROSSBOW("crossbow", null, 0.8F, 2F, 1F, 1F, 0, false, TOUGH_TOOL_ROD, BOW_LIMB, TOUGH_BINDING, BOWSTRING),
    ARROW("arrow", null, 1F, 2F, 1F, 1F, 1F, 0, false, List.of(ARROW_SHAFT, ARROW_HEAD, FLETCHING)),
    SHURIKEN("shuriken", null, 1F, 1F, 1F, 1F, 1F, 0, true,
        List.of(KNIFE_BLADE, KNIFE_BLADE, KNIFE_BLADE, KNIFE_BLADE)),
    BOLT("bolt", null, 1F, 0F, 1F, .8F, 1F, 0, false, List.of(FLETCHING, BOLT_CORE));

    public boolean isHeadPart(ToolPartItem.Kind kind) {
        return kind == head || this == MATTOCK && kind == SHOVEL_HEAD
            || kind == LARGE_PLATE && (this == HAMMER || this == EXCAVATOR || this == LUMBERAXE || this == CLEAVER);
    }

    private static final class PlantTag {
        static final TagKey<Block> MINEABLE = TagKey.create(net.minecraft.core.registries.Registries.BLOCK,
            net.minecraft.resources.Identifier.fromNamespaceAndPath("masterforge", "mineable/crop_tool"));
    }

    public final String id;
    public final ToolPartItem.Kind head;
    public final ToolPartItem.Kind extra;
    public final ToolPartItem.Kind handle;
    public final List<ToolPartItem.Kind> parts;
    public final TagKey<Block> mineable;
    public final float damageMultiplier;
    public final float attackBonus;
    public final float attackSpeed;
    public final int miningDepth;
    private final boolean fourthIsHead;
    private final float durabilityMultiplier;
    private final float miningMultiplier;

    ToolType(String id, ToolPartItem.Kind head, ToolPartItem.Kind extra, TagKey<Block> mineable,
             float damageMultiplier, float attackBonus, float attackSpeed) {
        this(id, mineable, damageMultiplier, attackBonus, attackSpeed, 1F, 1F, 0, false, List.of(HANDLE, head, extra));
    }

    ToolType(String id, TagKey<Block> mineable, float damageMultiplier, float attackSpeed,
             float durabilityMultiplier, float miningMultiplier, int miningDepth, boolean fourthIsHead,
             ToolPartItem.Kind... parts) {
        this(id, mineable, damageMultiplier, 0F, attackSpeed, durabilityMultiplier, miningMultiplier,
            miningDepth, fourthIsHead, List.of(parts));
    }

    ToolType(String id, TagKey<Block> mineable, float damageMultiplier, float attackBonus, float attackSpeed,
             float durabilityMultiplier, float miningMultiplier, int miningDepth, boolean fourthIsHead,
             List<ToolPartItem.Kind> parts) {
        this.id = id;
        this.parts = parts;
        this.handle = parts.get(0);
        this.head = parts.get(1);
        this.extra = parts.size() > 2 ? parts.get(2) : null;
        this.mineable = mineable;
        this.damageMultiplier = damageMultiplier;
        this.attackBonus = attackBonus;
        this.attackSpeed = attackSpeed;
        this.durabilityMultiplier = durabilityMultiplier;
        this.miningMultiplier = miningMultiplier;
        this.miningDepth = miningDepth;
        this.fourthIsHead = fourthIsHead;
    }

    public int durability(ToolComposition composition) {
        if(this == ARROW || this == BOLT) {
            return Math.max(10, Math.round(ProjectileMaterials.durability(composition) * durabilityMultiplier));
        }
        if(this == SHURIKEN) {
            var materials = List.of(composition.handle(), composition.head(), composition.binding(), composition.fourthOrBinding());
            return Math.max(10, Math.round((float)materials.stream()
                .mapToInt(material -> material.headDurability + material.extraDurability).average().orElseThrow()));
        }
        if(this == SHORTBOW || this == LONGBOW) {
            float limbs = (composition.handle().headDurability + composition.head().headDurability) / 2F;
            return Math.max(1, Math.round((limbs + (this == LONGBOW ? composition.binding().extraDurability : 0)) * durabilityMultiplier));
        }
        if(this == CROSSBOW) {
            return Math.max(1, Math.round((composition.head().headDurability + composition.binding().extraDurability
                + composition.handle().extraDurability) * composition.handle().handleMultiplier) + composition.handle().handleDurability);
        }
        if(this == SCYTHE) {
            var handle2 = composition.fourthOrBinding();
            float multiplier = (composition.handle().handleMultiplier + handle2.handleMultiplier) / 2;
            float handleBonus = (composition.handle().handleDurability + handle2.handleDurability) / 2F;
            float base = composition.head().headDurability + composition.binding().extraDurability;
            return Math.max(1, Math.round((base * multiplier + handleBonus) * durabilityMultiplier));
        }
        if(requiresForge()) {
            float heads = headStat(composition, material -> material.headDurability);
            if(!fourthIsHead) heads += composition.fourthOrBinding().extraDurability;
            return Math.max(1, Math.round((heads * composition.handle().handleMultiplier
                + composition.handle().handleDurability) * durabilityMultiplier));
        }
        if(this == MATTOCK || parts.size() == 2) {
            return Math.max(1, Math.round(headStat(composition, material -> material.headDurability)
                * composition.handle().handleMultiplier) + composition.handle().handleDurability);
        }
        int base = Math.round(composition.durability() * durabilityMultiplier);
        if(this == BROADSWORD) base = Math.round(base * 1.1F);
        return composition.head() == Material.STONE ? (int) Math.max(1L, base * 80L / 100) : base;
    }

    public boolean requiresForge() { return parts.size() > 3 || this == BOLT; }

    public ToolComposition composition(Material head, Material handle, Material extra) {
        if(this == BOLT) return new ToolComposition(head, ARROW_SHAFT.defaultMaterial(handle), FLETCHING.defaultMaterial(extra));
        return new ToolComposition(head, this.handle.defaultMaterial(handle),
            parts.size() > 2 ? this.extra.defaultMaterial(extra) : handle,
            parts.size() > 3 ? Optional.of(parts.get(3).defaultMaterial(extra)) : Optional.empty());
    }

    public boolean isAmmo() { return this == ARROW || this == BOLT || this == SHURIKEN; }

    boolean isMeleeWeapon() {
        return switch(this) {
            case AXE, BROADSWORD, HAMMER, CLEAVER, KAMA, SCYTHE, LONGSWORD, RAPIER, KATANA, BATTLE_SIGN, FRY_PAN -> true;
            default -> false;
        };
    }

    public boolean isBow() { return this == SHORTBOW || this == LONGBOW || this == CROSSBOW; }

    public List<Material> repairMaterials(ToolComposition composition) {
        if(this == SHORTBOW || this == LONGBOW) return List.of(composition.head(), composition.handle());
        if(this == CROSSBOW || this == BOLT) return List.of(composition.head());
        if(this == SHURIKEN) return List.of(composition.handle(), composition.head(), composition.binding(), composition.fourthOrBinding());
        if(fourthIsHead) return List.of(composition.head(), composition.binding(), composition.fourthOrBinding());
        return requiresForge() || this == MATTOCK ? List.of(composition.head(), composition.binding()) : List.of(composition.head());
    }

    public float miningSpeed(ToolComposition composition) {
        return headStat(composition, material -> material.speed) * miningMultiplier;
    }

    public float attack(ToolComposition composition) {
        return headStat(composition, material -> material.attack);
    }

    private float headStat(ToolComposition composition, ToDoubleFunction<Material> stat) {
        double head = stat.applyAsDouble(composition.head());
        if(this == SHURIKEN) {
            return (float)((head + stat.applyAsDouble(composition.handle()) + stat.applyAsDouble(composition.binding())
                + stat.applyAsDouble(composition.fourthOrBinding())) / 4);
        }
        if(!requiresForge() && this != MATTOCK || this == SCYTHE || this == BOLT) return (float)head;
        double plate = stat.applyAsDouble(composition.binding());
        return (float)(fourthIsHead
            ? (2 * head + plate + stat.applyAsDouble(composition.fourthOrBinding())) / 4
            : (head + plate) / 2);
    }

    public boolean accepts(ToolPartItem.Kind kind) { return parts.contains(kind); }
}
