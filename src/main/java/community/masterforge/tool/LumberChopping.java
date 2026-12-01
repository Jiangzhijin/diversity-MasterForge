package community.masterforge.tool;

import community.masterforge.MasterForge;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = MasterForge.MOD_ID)
final class LumberChopping {
    private static final int MAX_LOGS = 128;
    private static final int MAX_BRANCH_DISTANCE = 8;
    private record Job(ServerLevel level, BlockPos origin, ItemStack tool, net.minecraft.world.level.block.Block log, ArrayDeque<BlockPos> logs) {}
    private static final Map<ServerPlayer, Job> JOBS = new WeakHashMap<>();

    private LumberChopping() {}

    static boolean start(ServerPlayer player, ItemStack tool, BlockPos origin, BlockState broken) {
        if(!broken.is(BlockTags.LOGS)) return false;
        ServerLevel level = player.level();
        var pending = new ArrayDeque<BlockPos>();
        var logs = new ArrayDeque<BlockPos>();
        var seen = new HashSet<BlockPos>();
        pending.add(origin);
        seen.add(origin);
        while(!pending.isEmpty()) {
            BlockPos pos = pending.removeFirst();
            if(!pos.equals(origin)) {
                if(!level.hasChunkAt(pos) || !level.mayInteract(player, pos)
                    || !level.getBlockState(pos).is(broken.getBlock())) continue;
                logs.add(pos);
                if(logs.size() >= MAX_LOGS) return false;
            }
            for(Direction side : Direction.Plane.HORIZONTAL) offer(pending, seen, origin, pos.relative(side));
            for(int x = -1; x <= 1; x++) {
                for(int z = -1; z <= 1; z++) offer(pending, seen, origin, pos.offset(x, 1, z));
            }
        }
        if(logs.isEmpty()) return false;
        for(BlockPos pos : logs) {
            if(hasCanopy(level, pos)) {
                JOBS.put(player, new Job(level, origin, tool, broken.getBlock(), logs));
                return true;
            }
        }
        return false;
    }

    private static void offer(ArrayDeque<BlockPos> pending, HashSet<BlockPos> seen, BlockPos origin, BlockPos candidate) {
        if(Math.abs(candidate.getX() - origin.getX()) <= MAX_BRANCH_DISTANCE
            && Math.abs(candidate.getZ() - origin.getZ()) <= MAX_BRANCH_DISTANCE
            && candidate.getY() - origin.getY() <= MAX_LOGS && seen.add(candidate)) pending.add(candidate);
    }

    private static boolean hasCanopy(ServerLevel level, BlockPos log) {
        int leaves = 0;
        for(BlockPos pos : BlockPos.betweenClosed(log.offset(-1, 0, -1), log.offset(1, 2, 1))) {
            if(!level.hasChunkAt(pos)) continue;
            var state = level.getBlockState(pos);
            if(state.is(BlockTags.LEAVES) && !state.getOptionalValue(BlockStateProperties.PERSISTENT).orElse(false)
                && ++leaves >= 5) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if(!(event.getEntity() instanceof ServerPlayer player)) return;
        Job job = JOBS.get(player);
        if(job == null) return;
        if(player.level() != job.level() || !PlaneMining.canContinue(player, job.tool())
            || !player.isWithinBlockInteractionRange(job.origin(), 3) || job.logs().isEmpty()) {
            JOBS.remove(player);
            return;
        }
        BlockPos pos = job.logs().removeFirst();
        if(job.level().hasChunkAt(pos) && job.level().mayInteract(player, pos)) {
            var state = job.level().getBlockState(pos);
            if(state.is(job.log()) && state.canHarvestBlock(job.level(), pos, player)) {
                if(!player.gameMode.destroyBlock(pos) || job.level().getBlockState(pos).is(job.log())) JOBS.remove(player);
            }
        }
    }
}
