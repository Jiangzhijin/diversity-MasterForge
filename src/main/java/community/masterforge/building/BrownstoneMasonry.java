package community.masterforge.building;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class BrownstoneMasonry {
    private final List<DeferredItem<BlockItem>> variants = new ArrayList<>();

    public BrownstoneMasonry(DeferredRegister.Blocks blocks, DeferredRegister.Items items, DeferredBlock<Block> dryClay) {
        // TEXTURE_REWORK[masterforge:rough_brownstone], TEXTURE_REWORK[masterforge:rough_brownstone_slab], TEXTURE_REWORK[masterforge:rough_brownstone_stairs]: revise rough stone.
        add(blocks, items, "rough_brownstone");
        // TEXTURE_REWORK[masterforge:brownstone], TEXTURE_REWORK[masterforge:brownstone_slab], TEXTURE_REWORK[masterforge:brownstone_stairs]: revise the smooth surface.
        add(blocks, items, "brownstone");
        // TEXTURE_REWORK[masterforge:brownstone_paver], TEXTURE_REWORK[masterforge:brownstone_paver_slab], TEXTURE_REWORK[masterforge:brownstone_paver_stairs]: refine paver edges.
        add(blocks, items, "brownstone_paver");
        // TEXTURE_REWORK[masterforge:brownstone_bricks], TEXTURE_REWORK[masterforge:brownstone_bricks_slab], TEXTURE_REWORK[masterforge:brownstone_bricks_stairs]: refine brickwork.
        add(blocks, items, "brownstone_bricks");
        // TEXTURE_REWORK[masterforge:cracked_brownstone_bricks], TEXTURE_REWORK[masterforge:cracked_brownstone_bricks_slab], TEXTURE_REWORK[masterforge:cracked_brownstone_bricks_stairs]: refine cracks.
        add(blocks, items, "cracked_brownstone_bricks");
        // TEXTURE_REWORK[masterforge:fancy_brownstone_bricks], TEXTURE_REWORK[masterforge:fancy_brownstone_bricks_slab], TEXTURE_REWORK[masterforge:fancy_brownstone_bricks_stairs]: refine decorative grooves.
        add(blocks, items, "fancy_brownstone_bricks");
        // TEXTURE_REWORK[masterforge:square_brownstone_bricks], TEXTURE_REWORK[masterforge:square_brownstone_bricks_slab], TEXTURE_REWORK[masterforge:square_brownstone_bricks_stairs]: refine square joints.
        add(blocks, items, "square_brownstone_bricks");
        // TEXTURE_REWORK[masterforge:brownstone_road], TEXTURE_REWORK[masterforge:brownstone_road_slab], TEXTURE_REWORK[masterforge:brownstone_road_stairs]: refine the roadway.
        add(blocks, items, "brownstone_road");
        // TEXTURE_REWORK[masterforge:creeper_brownstone_bricks], TEXTURE_REWORK[masterforge:creeper_brownstone_bricks_slab], TEXTURE_REWORK[masterforge:creeper_brownstone_bricks_stairs]: refine the engraved face.
        add(blocks, items, "creeper_brownstone_bricks");
        // TEXTURE_REWORK[masterforge:triangular_brownstone_bricks], TEXTURE_REWORK[masterforge:triangular_brownstone_bricks_slab], TEXTURE_REWORK[masterforge:triangular_brownstone_bricks_stairs]: refine triangular joints.
        add(blocks, items, "triangular_brownstone_bricks");
        // TEXTURE_REWORK[masterforge:small_brownstone_bricks], TEXTURE_REWORK[masterforge:small_brownstone_bricks_slab], TEXTURE_REWORK[masterforge:small_brownstone_bricks_stairs]: refine the fine brickwork.
        add(blocks, items, "small_brownstone_bricks");
        // TEXTURE_REWORK[masterforge:brownstone_tiles], TEXTURE_REWORK[masterforge:brownstone_tiles_slab], TEXTURE_REWORK[masterforge:brownstone_tiles_stairs]: refine the ceramic grid.
        add(blocks, items, "brownstone_tiles");
        // TEXTURE_REWORK[masterforge:dried_clay_slab], TEXTURE_REWORK[masterforge:dried_clay_stairs]: refine the dry clay surfaces.
        variants.addAll(MasonryShapes.register(blocks, items, "dried_clay", dryClay, BrownstoneMasonry::driedClay));
        // TEXTURE_REWORK[masterforge:dried_clay_bricks], TEXTURE_REWORK[masterforge:dried_clay_brick_slab], TEXTURE_REWORK[masterforge:dried_clay_brick_stairs]: refine clay mortar.
        var bricks = blocks.registerSimpleBlock("dried_clay_bricks", BrownstoneMasonry::driedClay);
        variants.add(items.registerSimpleBlockItem("dried_clay_bricks", bricks));
        variants.addAll(MasonryShapes.register(blocks, items, "dried_clay_brick", bricks, BrownstoneMasonry::driedClay));
    }

    private void add(DeferredRegister.Blocks blocks, DeferredRegister.Items items, String name) {
        var block = blocks.registerBlock(name, WalkingBlock::new, BrownstoneMasonry::brownstone);
        variants.add(items.registerSimpleBlockItem(name, block));
        variants.addAll(MasonryShapes.register(blocks, items, name, block, BrownstoneMasonry::brownstone));
    }

    private static BlockBehaviour.Properties brownstone(BlockBehaviour.Properties props) {
        return props.mapColor(MapColor.TERRACOTTA_BROWN).strength(3F, 20F).sound(SoundType.STONE).requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties driedClay(BlockBehaviour.Properties props) {
        return props.mapColor(MapColor.CLAY).strength(.6F).sound(SoundType.STONE);
    }

    public void addCreativeItems(CreativeModeTab.Output output) {
        variants.forEach(item -> output.accept(item.get()));
    }

    private static final class WalkingBlock extends Block {
        WalkingBlock(Properties properties) { super(properties); }

        @Override public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
            double acceleration = entity.isInWater() ? 1.2D : 1.25D;
            entity.setDeltaMovement(entity.getDeltaMovement().multiply(acceleration, 1D, acceleration));
            super.stepOn(level, pos, state, entity);
        }
    }
}
