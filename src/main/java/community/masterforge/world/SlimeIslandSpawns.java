package community.masterforge.world;

import community.masterforge.MasterForge;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;

@EventBusSubscriber(modid = MasterForge.MOD_ID)
public final class SlimeIslandSpawns {
    private SlimeIslandSpawns() {}

    @SubscribeEvent
    public static void chooseIslandSlime(LevelEvent.PotentialSpawns event) {
        if(event.getMobCategory() != MobCategory.MONSTER) return;
        var ground = event.getLevel().getBlockState(event.getPos().below());
        if(ground.is(MasterForge.SLIMY_SOIL.get())) {
            add(event, MasterForge.BLUE_SLIME.get(), 15, 2, 4);
        } else if(ground.is(MasterForge.MAGMA_SLIMY_SOIL.get())) {
            add(event, EntityTypes.MAGMA_CUBE, 150, 4, 6);
        }
    }

    private static void add(LevelEvent.PotentialSpawns event, EntityType<?> type, int weight, int min, int max) {
        if(event.getSpawnerDataList().stream().anyMatch(entry -> entry.value().type() == type)) return;
        event.addSpawnerData(new Weighted<>(new MobSpawnSettings.SpawnerData(type, UniformInt.of(min, max)), weight));
    }

    public static boolean canSpawnBlue(EntityType<Slime> type, LevelAccessor level, EntitySpawnReason reason,
                                       BlockPos pos, RandomSource random) {
        if(level.getBlockState(pos.below()).is(MasterForge.SLIMY_SOIL.get())) {
            return level.getDifficulty() != Difficulty.PEACEFUL && Slime.checkMobSpawnRules(type, level, reason, pos, random);
        }
        return Slime.checkSlimeSpawnRules(type, level, reason, pos, random);
    }
}
