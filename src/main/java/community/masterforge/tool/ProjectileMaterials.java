package community.masterforge.tool;

public final class ProjectileMaterials {
    public record Shaft(float multiplier, int bonusRounds) {}
    public record Limb(float drawSpeed, float range, float damage) {}
    public record Fletching(float accuracy, float multiplier) {}

    private ProjectileMaterials() {}

    static boolean hasShaftTrait(net.minecraft.world.item.ItemStack ammo, ToolComposition parts, Material material) {
        if(parts == null || !(ammo.getItem() instanceof ModularAmmo tool) || tool.type == ToolType.SHURIKEN) return false;
        if(parts.handle() == material) return true;
        var embossment = ammo.get(community.masterforge.MasterForge.EMBOSSMENT.get());
        return embossment != null && (embossment.part() == ToolPartItem.Kind.ARROW_SHAFT && embossment.material() == material
            || embossment.shaft().orElse(null) == material);
    }

    public static Limb limb(Material material) {
        return switch(material.builtin()) {
            case WOOD, FIREWOOD -> new Limb(1F, 1F, 0F);
            case CACTUS -> new Limb(1.05F, .9F, 0F);
            case BONE -> new Limb(.95F, 1.15F, 0F);
            case SLIME -> new Limb(.85F, 1.3F, 0F);
            case BLUESLIME -> new Limb(1.05F, 1F, 0F);
            case MAGMASLIME -> new Limb(1.1F, 1.05F, 1F);
            case PIGIRON -> new Limb(.6F, 1.4F, 7F);
            case KNIGHTSLIME -> new Limb(.4F, 2F, 2F);
            case PAPER -> new Limb(1.5F, .4F, -2F);
            case SPONGE -> new Limb(1.15F, .75F, 0F);
            case IRON -> new Limb(.5F, 1.5F, 7F);
            case COPPER -> new Limb(.6F, 1.45F, 5F);
            case BRONZE -> new Limb(.55F, 1.5F, 6F);
            case COBALT -> new Limb(.75F, 1.3F, 3F);
            case ARDITE -> new Limb(.45F, .8F, 1F);
            case MANYULLYN -> new Limb(.65F, 1.2F, 4F);
            default -> new Limb(.2F, .4F, -1F);
        };
    }

    public static Shaft shaft(Material material) {
        return switch(material.builtin()) {
            case BONE -> new Shaft(.9F, 5);
            case BLAZE -> new Shaft(.8F, 3);
            case REED -> new Shaft(1.5F, 20);
            case ICE -> new Shaft(.95F, 0);
            case END_ROD -> new Shaft(.7F, 1);
            default -> new Shaft(1F, 0);
        };
    }

    public static Fletching fletching(Material material) {
        if(material == Material.LEAF) return new Fletching(.5F, 1.5F);
        return material.isSlimeLeaf() ? new Fletching(.8F, 1.25F) : new Fletching(1F, 1F);
    }

    public static net.minecraft.network.chat.Component stats(ToolPartItem.Kind part, Material material) {
        return switch(part) {
            case BOW_LIMB -> {
                var stats = limb(material);
                yield net.minecraft.network.chat.Component.translatable("tooltip.masterforge.limb_stats",
                    percent(stats.drawSpeed()), percent(stats.range()), String.format(java.util.Locale.ROOT, "%+.1f", stats.damage()));
            }
            case ARROW_SHAFT -> {
                var stats = shaft(material);
                yield net.minecraft.network.chat.Component.translatable("tooltip.masterforge.shaft_stats",
                    percent(stats.multiplier()), stats.bonusRounds());
            }
            case FLETCHING -> {
                var stats = fletching(material);
                yield net.minecraft.network.chat.Component.translatable("tooltip.masterforge.fletching_stats",
                    percent(stats.accuracy()), percent(stats.multiplier()));
            }
            case BOWSTRING -> net.minecraft.network.chat.Component.translatable("tooltip.masterforge.bowstring_stats", "100%");
            default -> net.minecraft.network.chat.Component.empty();
        };
    }

    private static String percent(float multiplier) {
        return Math.round(multiplier * 100) + "%";
    }

    static int durability(ToolComposition composition) {
        var shaft = shaft(composition.handle());
        int head = Math.round(composition.head().headDurability * fletching(composition.binding()).multiplier());
        return Math.round(head * shaft.multiplier()) + shaft.bonusRounds() * ModularAmmo.WEAR_PER_SHOT;
    }
}
