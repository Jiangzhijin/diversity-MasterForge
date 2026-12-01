package community.masterforge.smeltery;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Links are rebuilt from verified structures and never keep chunks loaded. */
final class FoundryDrainLinks {
    private static final Map<ServerLevel, Map<BlockPos, BlockPos>> OWNERS = new WeakHashMap<>();
    private final Set<BlockPos> linked = new HashSet<>();

    static BlockEntity controllerAt(Level level, BlockPos drain) {
        if(!(level instanceof ServerLevel world)) return null;
        var links = OWNERS.get(world);
        var controller = links == null ? null : links.get(drain);
        if(controller == null || !world.hasChunkAt(controller)) return null;
        var entity = world.getBlockEntity(controller);
        return entity == null || entity.isRemoved() ? null : entity;
    }

    void update(ServerLevel world, BlockPos controller, List<BlockPos> drains) {
        if(linked.size() == drains.size() && linked.containsAll(drains)) return;
        var links = OWNERS.computeIfAbsent(world, unused -> new HashMap<>());
        var next = Set.copyOf(drains);
        linked.removeIf(drain -> {
            if(next.contains(drain)) return false;
            if(links.remove(drain, controller)) world.invalidateCapabilities(drain);
            return true;
        });
        for(var drain : drains) {
            if(linked.contains(drain)) continue;
            if(links.putIfAbsent(drain, controller) == null) {
                linked.add(drain);
                world.invalidateCapabilities(drain);
            }
        }
        if(links.isEmpty()) OWNERS.remove(world);
    }

    void clear(Level level, BlockPos controller) {
        if(level instanceof ServerLevel world) update(world, controller, List.of());
    }
}
