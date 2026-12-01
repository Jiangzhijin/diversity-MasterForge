import community.masterforge.tool.Material;
import community.masterforge.tool.ToolPartItem.Kind;
import community.masterforge.tool.ToolType;
import community.masterforge.tool.ToolComposition;
import community.masterforge.tool.ToolModifiers;
import community.masterforge.tool.ToolModifiers.Upgrade;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;

public class MaterialCheck {
    public static void main(String[] args) {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        if(ToolType.BROADSWORD.accepts(Kind.BINDING) || ToolType.AXE.accepts(Kind.HEAD)
            || ToolType.SHOVEL.accepts(Kind.AXE_HEAD) || !ToolType.BROADSWORD.accepts(Kind.WIDE_GUARD)) {
            throw new AssertionError("wrong tool part compatibility");
        }
        int combinations = 0;
        for(Material head : Material.values()) {
            for(Material handle : Material.values()) {
                for(Material binding : Material.values()) {
                    ToolComposition original = new ToolComposition(head, handle, binding);
                    var encoded = ToolComposition.CODEC.encodeStart(JsonOps.INSTANCE, original).getOrThrow();
                    var decoded = ToolComposition.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();
                    if(!original.equals(decoded) || decoded.durability() < 1) throw new AssertionError("composition round trip");
                    for(int slot = 0; slot < 3; slot++) {
                        for(Material replacement : Material.values()) {
                            var changed = original.replace(slot, replacement);
                            if(changed.head() != (slot == 1 ? replacement : head)
                                || changed.handle() != (slot == 0 ? replacement : handle)
                                || changed.binding() != (slot == 2 ? replacement : binding))
                                throw new AssertionError("replacement changed unrelated parts");
                        }
                    }
                    combinations++;
                }
            }
        }
        if(new ToolComposition(Material.WOOD, Material.WOOD, Material.WOOD).durability() != 75) throw new AssertionError("wood durability");
        if(new ToolComposition(Material.STONE, Material.STONE, Material.STONE).durability() != 20) throw new AssertionError("stone durability");
        if(new ToolComposition(Material.IRON, Material.IRON, Material.IRON).durability() != 276) throw new AssertionError("iron durability");
        if(new ToolComposition(Material.WOOD, Material.STONE, Material.WOOD).durability() != 1) throw new AssertionError("durability minimum");
        if(new ToolComposition(Material.FLINT, Material.FLINT, Material.FLINT).durability() != 54) throw new AssertionError("flint durability");
        if(new ToolComposition(Material.BONE, Material.BONE, Material.BONE).durability() != 342) throw new AssertionError("bone durability");
        var invalid = JsonParser.parseString("{\"head\":\"unknown\",\"handle\":\"wood\",\"binding\":\"wood\"}");
        if(ToolComposition.CODEC.parse(JsonOps.INSTANCE, invalid).error().isEmpty()) throw new AssertionError("unknown material accepted");
        var oldModifiers = JsonParser.parseString("{\"diamond\":1,\"haste\":49,\"emerald\":0}");
        var upgrades = ToolModifiers.CODEC.parse(JsonOps.INSTANCE, oldModifiers).getOrThrow();
        if(upgrades.used() != 2 || upgrades.points(Upgrade.HASTE) != 49 || upgrades.progress().containsKey(Upgrade.EMERALD))
            throw new AssertionError("legacy modifier data changed");
        var invalidModifiers = JsonParser.parseString("{\"haste\":251}");
        if(ToolModifiers.CODEC.parse(JsonOps.INSTANCE, invalidModifiers).error().isEmpty())
            throw new AssertionError("out-of-range modifier progress accepted");
        if(new ToolModifiers(java.util.Map.of(Upgrade.LUCK, 360, Upgrade.SOULBOUND, 1)).used() != 1)
            throw new AssertionError("slot-free and single-slot upgrades charged incorrectly");
        System.out.println(combinations + " material combinations and codec checks passed");
    }
}
