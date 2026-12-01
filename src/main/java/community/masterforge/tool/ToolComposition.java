package community.masterforge.tool;

import com.mojang.serialization.Codec;
import java.util.Optional;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** The original component keys stay stable; the fourth part is optional on existing tools. */
public record ToolComposition(Material head, Material handle, Material binding, Optional<Material> fourth) {
    public static final Codec<ToolComposition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Material.CODEC.fieldOf("head").forGetter(ToolComposition::head),
        Material.CODEC.fieldOf("handle").forGetter(ToolComposition::handle),
        Material.CODEC.fieldOf("binding").forGetter(ToolComposition::binding),
        Material.CODEC.optionalFieldOf("fourth_part").forGetter(ToolComposition::fourth)
    ).apply(instance, ToolComposition::new));

    public ToolComposition(Material head, Material handle, Material binding) {
        this(head, handle, binding, Optional.empty());
    }

    public ToolComposition replace(int slot, Material material) {
        return switch(slot) {
            case 0 -> new ToolComposition(head, material, binding, fourth);
            case 1 -> new ToolComposition(material, handle, binding, fourth);
            case 2 -> new ToolComposition(head, handle, material, fourth);
            case 3 -> withFourth(material);
            default -> throw new IllegalArgumentException("Invalid tool part slot: " + slot);
        };
    }

    public Material fourthOrBinding() { return fourth.orElse(binding); }

    public ToolComposition withFourth(Material material) {
        return new ToolComposition(head, handle, binding, Optional.of(material));
    }

    public boolean contains(Material material) {
        return head.base() == material || handle.base() == material || binding.base() == material || fourth.map(Material::base).orElse(null) == material;
    }

    public static final int MAX_OVERSLIME = 150;
    private static final int BASE_OVERSLIME = 50;

    public int overslimeCapacity() { return BASE_OVERSLIME + startingOverslime(); }

    public int startingOverslime() {
        return 25 * (slimePart(head) + slimePart(handle) + slimePart(binding) + fourth.map(ToolComposition::slimePart).orElse(0));
    }

    private static int slimePart(Material material) {
        return switch (material.builtin()) {
            case SLIME, BLUESLIME, MAGMASLIME, KNIGHTSLIME, SLIMEVINE_BLUE, SLIMEVINE_PURPLE,
                 SLIMELEAF_BLUE, SLIMELEAF_ORANGE, SLIMELEAF_PURPLE -> 1;
            default -> 0;
        };
    }

    public int durability() {
        return Math.max(1, Math.round((head.headDurability + binding.extraDurability) * handle.handleMultiplier)
            + handle.handleDurability);
    }
}
