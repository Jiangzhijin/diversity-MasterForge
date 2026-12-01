package community.masterforge.building;

import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class MasonryShapes {
    private MasonryShapes() {}

    public static List<DeferredItem<BlockItem>> register(DeferredRegister.Blocks blocks, DeferredRegister.Items items,
            String name, DeferredBlock<? extends Block> parent, UnaryOperator<BlockBehaviour.Properties> properties) {
        String slabId = name + "_slab";
        String stairsId = name + "_stairs";
        var slab = blocks.registerBlock(slabId, SlabBlock::new, properties);
        var stairs = blocks.registerBlock(stairsId, props -> new StairBlock(parent.get().defaultBlockState(), props), properties);
        return List.of(items.registerSimpleBlockItem(slabId, slab), items.registerSimpleBlockItem(stairsId, stairs));
    }
}
