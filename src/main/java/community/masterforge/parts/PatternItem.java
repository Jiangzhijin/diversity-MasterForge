package community.masterforge.parts;

import community.masterforge.tool.ToolPartItem.Kind;
import net.minecraft.world.item.Item;

public final class PatternItem extends Item {
    public final Kind kind;

    public PatternItem(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
    }
}
