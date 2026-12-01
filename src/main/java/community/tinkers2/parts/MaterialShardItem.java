package community.tinkers2.parts;

import community.tinkers2.tool.Material;
import community.tinkers2.tool.ToolPartItem;

public final class MaterialShardItem extends ToolPartItem {
    public MaterialShardItem(Properties properties, Material material) {
        super(properties, material, Kind.SHARD);
    }
}
