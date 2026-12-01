package community.masterforge.world;

import community.masterforge.MasterForge;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class SlimyTurfBlock extends Block implements BonemealableBlock {
    private final boolean magma;

    public SlimyTurfBlock(Properties properties, boolean magma) {
        super(properties);
        this.magma = magma;
    }

    @Override public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, BonemealSource source) {
        return level.isEmptyBlock(pos.above());
    }

    @Override public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        return true;
    }

    @Override public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        if(!level.isAreaLoaded(pos, 2)) return;
        plant(level, random, pos.above());
        for(int i = 0; i < 20; i++) {
            BlockPos target = pos.offset(random.nextInt(5) - 2, random.nextInt(3), random.nextInt(5) - 2);
            if(level.getBlockState(target.below()).is(this)) plant(level, random, target);
        }
    }

    private void plant(ServerLevel level, RandomSource random, BlockPos target) {
        if(!level.isEmptyBlock(target)) return;
        boolean fern = random.nextInt(8) == 0;
        Block plant;
        if(magma) plant = fern ? MasterForge.ORANGE_SLIME_FERN.get() : MasterForge.ORANGE_SLIME_GRASS.get();
        else if(random.nextBoolean()) plant = fern ? MasterForge.BLUE_SLIME_FERN.get() : MasterForge.BLUE_SLIME_GRASS.get();
        else plant = fern ? MasterForge.PURPLE_SLIME_FERN.get() : MasterForge.PURPLE_SLIME_GRASS.get();
        var next = plant.defaultBlockState();
        if(next.canSurvive(level, target)) level.setBlockAndUpdate(target, next);
    }

    @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if(!level.isAreaLoaded(pos, 2) || level.getMaxLocalRawBrightness(pos.above()) < 9) return;
        Block dirt = magma ? MasterForge.MAGMA_SLIMY_DIRT.get() : MasterForge.SLIMY_DIRT.get();
        for(int i = 0; i < 4; i++) {
            BlockPos target = pos.offset(random.nextInt(3) - 1, random.nextInt(5) - 3, random.nextInt(3) - 1);
            if(level.getBlockState(target).is(dirt) && level.getBlockState(target.above()).isAir()
                && level.getMaxLocalRawBrightness(target.above()) >= 4) level.setBlockAndUpdate(target, defaultBlockState());
        }
    }
}
