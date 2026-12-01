package community.masterforge.smeltery;

import community.masterforge.tool.ToolPartItem.Kind;
import net.minecraft.world.item.Item;

public final class CastItem extends Item {
    public static final int CLAY_VOLUME = 2 * MoltenFluids.INGOT;
    public final Kind kind;
    public final boolean disposable;
    public CastItem(Properties properties, Kind kind, boolean disposable) {
        super(properties.stacksTo(1));
        this.kind = kind;
        this.disposable = disposable;
    }
}
