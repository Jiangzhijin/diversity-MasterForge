package community.masterforge.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import community.masterforge.MasterForge;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

public record SlimeTreeFeature(Kind kind) implements Feature {
    public enum Kind implements StringRepresentable {
        BLUE("blue", () -> MasterForge.CONGEALED_BLUE_SLIME_BLOCK.get(), () -> MasterForge.BLUE_SLIME_FOLIAGE.get(),
            () -> MasterForge.BLUE_SLIME_VINE.get()),
        PURPLE("purple", () -> MasterForge.CONGEALED_PURPLE_SLIME_BLOCK.get(), () -> MasterForge.PURPLE_SLIME_FOLIAGE.get(),
            () -> MasterForge.PURPLE_SLIME_VINE.get()),
        MAGMA("magma", () -> MasterForge.CONGEALED_MAGMA_SLIME_BLOCK.get(), () -> MasterForge.ORANGE_SLIME_FOLIAGE.get(), null);

        static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);
        private final String name;
        private final Supplier<? extends Block> trunk, leaves, vine;

        Kind(String name, Supplier<? extends Block> trunk, Supplier<? extends Block> leaves, Supplier<? extends Block> vine) {
            this.name = name;
            this.trunk = trunk;
            this.leaves = leaves;
            this.vine = vine;
        }

        @Override public String getSerializedName() { return name; }
        public String id() { return name + "_slime_tree"; }

        boolean supports(BlockState soil) {
            return this == MAGMA
                ? soil.is(MasterForge.MAGMA_SLIMY_SOIL.get()) || soil.is(MasterForge.MAGMA_SLIMY_DIRT.get())
                : soil.is(MasterForge.SLIMY_SOIL.get()) || soil.is(MasterForge.SLIMY_DIRT.get())
                    || soil.getBlock() instanceof SlimyMudBlock;
        }
    }

    public static final MapCodec<SlimeTreeFeature> CODEC = Kind.CODEC.fieldOf("kind").xmap(SlimeTreeFeature::new, SlimeTreeFeature::kind);

    @Override public MapCodec<? extends Feature> codec() { return CODEC; }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        if(!kind.supports(level.getBlockState(origin.below()))) return false;
        var blocks = new LinkedHashMap<BlockPos, BlockState>();
        plan(blocks, origin, kind, 2);
        return plant(level, blocks);
    }

    static void plan(Map<BlockPos, BlockState> blocks, BlockPos origin, Kind kind, int vineOffset) {
        var trunk = kind.trunk.get().defaultBlockState();
        var leaves = kind.leaves.get().defaultBlockState();
        for(int y = 0; y < 4; y++) blocks.put(origin.above(y), trunk);
        for(int y = 2; y <= 4; y++) {
            int radius = y == 4 ? 1 : 2;
            for(int x = -radius; x <= radius; x++) {
                for(int z = -radius; z <= radius; z++) {
                    int distance = Math.abs(x) + Math.abs(z);
                    if(distance <= radius + 1) blocks.putIfAbsent(origin.offset(x, y, z),
                        leaves.setValue(LeavesBlock.DISTANCE, Math.max(1, distance + Math.max(0, y - 3))));
                }
            }
        }
        if(kind.vine != null) {
            var vine = kind.vine.get().defaultBlockState().setValue(VineBlock.UP, true);
            blocks.putIfAbsent(origin.offset(vineOffset, 1, 0), vine);
        }
    }

    static boolean plant(WorldGenLevel level, Map<BlockPos, BlockState> blocks) {
        for(var pos : blocks.keySet()) {
            if(!level.isInsideBuildHeight(pos) || !level.ensureCanWrite(pos) || !level.getBlockState(pos).isAir()) return false;
        }
        blocks.forEach((pos, state) -> level.setBlock(pos, state, Block.UPDATE_CLIENTS));
        return true;
    }
}
