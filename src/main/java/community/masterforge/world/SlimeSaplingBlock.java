package community.masterforge.world;

import community.masterforge.MasterForge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;

public final class SlimeSaplingBlock extends SaplingBlock {
    private final SlimeTreeFeature.Kind kind;

    public SlimeSaplingBlock(Properties properties, SlimeTreeFeature.Kind kind) {
        super(grower(kind), properties);
        this.kind = kind;
    }

    private static TreeGrower grower(SlimeTreeFeature.Kind kind) {
        var feature = ResourceKey.create(Registries.FEATURE, Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, kind.id()));
        return new TreeGrower(MasterForge.MOD_ID + ":" + kind.id(), WeightedList.of(feature), WeightedList.of(), WeightedList.of(), feature);
    }

    @Override protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return kind.supports(state);
    }
}
