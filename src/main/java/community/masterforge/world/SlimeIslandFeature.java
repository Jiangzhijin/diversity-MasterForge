package community.masterforge.world;

import com.mojang.serialization.MapCodec;
import community.masterforge.CommunityConfig;
import community.masterforge.MasterForge;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;

public record SlimeIslandFeature(boolean magma) implements Feature {
    public static final MapCodec<SlimeIslandFeature> CODEC = com.mojang.serialization.Codec.BOOL
        .optionalFieldOf("magma", false).xmap(SlimeIslandFeature::new, SlimeIslandFeature::magma);

    @Override public MapCodec<? extends Feature> codec() { return CODEC; }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        BlockPos center = origin.offset(8, 0, 8);
        boolean natural = level instanceof WorldGenRegion;
        if(natural) {
            if(!CommunityConfig.SLIME_ISLANDS.get()
                    || generator instanceof FlatLevelSource && !CommunityConfig.SLIME_ISLANDS_IN_FLAT_WORLDS.get()) return false;
            if(magma) {
                center = center.atY(generator.getSeaLevel());
                if(!surroundedByLava(level, center.below())) return false;
            } else {
                int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, center.getX(), center.getZ());
                center = center.atY(surface + 61 + random.nextInt(50));
                if(!level.isInsideBuildHeight(center.above(6))) return false;
            }
        }
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        int variation = random.nextInt(10);
        var gel = magma ? MasterForge.CONGEALED_MAGMA_SLIME_BLOCK.get().defaultBlockState()
            : (variation < 2 ? MasterForge.CONGEALED_PURPLE_SLIME_BLOCK.get()
                : variation < 6 ? MasterForge.CONGEALED_GREEN_SLIME_BLOCK.get()
                : MasterForge.CONGEALED_BLUE_SLIME_BLOCK.get()).defaultBlockState();
        var crust = magma ? MasterForge.MAGMA_SLIMY_SOIL.get().defaultBlockState()
            : MasterForge.SLIMY_SOIL.get().defaultBlockState();
        var dirt = (magma ? MasterForge.MAGMA_SLIMY_DIRT.get() : MasterForge.SLIMY_DIRT.get()).defaultBlockState();
        int radiusX = 10 + random.nextInt(6);
        int radiusZ = 10 + random.nextInt(6);
        int depth = 8 + random.nextInt(4);
        for(int x = -radiusX; x <= radiusX; x++) {
            for(int z = -radiusZ; z <= radiusZ; z++) {
                double edge = (double)(x * x) / (radiusX * radiusX) + (double)(z * z) / (radiusZ * radiusZ);
                if(edge > 1.0) continue;
                int height = Math.max(1, (int)Math.round((1.0 - edge) * depth));
                for(int y = -height; y < 0; y++) blocks.put(center.offset(x, y, z), y == -1 ? gel : dirt);
                blocks.put(center.offset(x, 0, z), crust);
            }
        }
        var pool = (magma ? net.minecraft.world.level.block.Blocks.LAVA
            : variation < 2 ? MasterForge.PURPLE_SLIME_LIQUID.get() : MasterForge.BLUE_SLIME_LIQUID.get()).defaultBlockState();
        for(int x = -3; x <= 2; x++) {
            for(int z = -5; z <= -1; z++) {
                if(Math.abs(x) + Math.abs(z + 3) > 4) continue;
                blocks.put(center.offset(x, 0, z), pool);
                var rim = magma && random.nextInt(7) == 0 ? MasterForge.CONGEALED_BLOOD_SLIME_BLOCK.get().defaultBlockState() : gel;
                blocks.put(center.offset(x, -1, z), rim);
            }
        }
        SlimeTreeFeature.plan(blocks, center.offset(-2, 1, 0), magma ? SlimeTreeFeature.Kind.MAGMA : SlimeTreeFeature.Kind.PURPLE, -2);
        SlimeTreeFeature.plan(blocks, center.offset(3, 1, 2), magma ? SlimeTreeFeature.Kind.MAGMA : SlimeTreeFeature.Kind.BLUE, 2);
        if(!placeBlocks(level, blocks, natural && magma ? center.getY() : Integer.MIN_VALUE)) return false;
        Block grass = magma ? MasterForge.ORANGE_SLIME_GRASS.get() : MasterForge.BLUE_SLIME_GRASS.get();
        Block fern = magma ? MasterForge.ORANGE_SLIME_FERN.get() : MasterForge.PURPLE_SLIME_FERN.get();
        for(var entry : blocks.entrySet()) {
            if(entry.getValue() != crust || random.nextInt(4) != 0) continue;
            BlockPos above = entry.getKey().above();
            if(!level.isInsideBuildHeight(above) || !level.ensureCanWrite(above) || !level.getBlockState(above).isAir()) continue;
            Block plant = random.nextInt(4) == 0 ? fern : grass;
            if(!magma && random.nextBoolean()) {
                plant = plant == fern ? MasterForge.BLUE_SLIME_FERN.get() : MasterForge.PURPLE_SLIME_GRASS.get();
            }
            level.setBlock(above, plant.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        return true;
    }
    private static boolean surroundedByLava(WorldGenLevel level, BlockPos center) {
        if(!level.getFluidState(center).is(FluidTags.LAVA)) return false;
        for(var direction : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            if(!level.getFluidState(center.relative(direction)).is(FluidTags.LAVA)) return false;
        }
        return true;
    }

    private static boolean placeBlocks(WorldGenLevel level, Map<BlockPos, BlockState> blocks, int lavaSurface) {
        for(var pos : blocks.keySet()) {
            if(!level.isInsideBuildHeight(pos) || !level.ensureCanWrite(pos)) return false;
            var existing = level.getBlockState(pos);
            if(!existing.isAir() && !(pos.getY() < lavaSurface && existing.getFluidState().is(FluidTags.LAVA))) return false;
        }
        blocks.forEach((pos, state) -> level.setBlock(pos, state, Block.UPDATE_CLIENTS));
        return true;
    }
}
