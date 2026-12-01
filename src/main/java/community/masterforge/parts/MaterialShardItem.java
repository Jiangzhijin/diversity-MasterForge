package community.masterforge.parts;

import community.masterforge.tool.Material;
import community.masterforge.tool.ToolPartItem;

public final class MaterialShardItem extends ToolPartItem {
    public MaterialShardItem(Properties properties, Material material) {
        super(properties, material, Kind.SHARD);
    }
}
