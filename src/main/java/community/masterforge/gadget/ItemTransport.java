package community.masterforge.gadget;

import community.masterforge.MasterForge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.vehicle.minecart.MinecartHopper;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.Transaction;

@EventBusSubscriber(modid = MasterForge.MOD_ID)
public final class ItemTransport {
    private ItemTransport() {}

    static boolean moveOne(ResourceHandler<ItemResource> source, ResourceHandler<ItemResource> destination) {
        if(source == destination || destination == null) return false;
        for(int slot = 0; slot < source.size(); slot++) {
            var resource = source.getResource(slot);
            if(resource.isEmpty()) continue;
            try(var transfer = Transaction.openRoot()) {
                if(source.extract(slot, resource, 1, transfer) != 1 || destination.insert(resource, 1, transfer) != 1) continue;
                transfer.commit();
                return true;
            }
        }
        return false;
    }

    static ResourceHandler<ItemResource> inventoryAt(ServerLevel level, BlockPos pos, Direction face) {
        if(!level.hasChunkAt(pos)) return null;
        var target = HopperBlockEntity.getContainerOrHandlerAt(level, pos, face);
        if(target.container() instanceof WorldlyContainer sided) return new WorldlyContainerWrapper(sided, face);
        if(target.container() != null) return VanillaContainerWrapper.of(target.container());
        return target.itemHandler();
    }

    @SubscribeEvent
    public static void unloadCart(EntityTickEvent.Post event) {
        if(!(event.getEntity() instanceof MinecartHopper cart) || !(cart.level() instanceof ServerLevel level)
            || !cart.isOnRails() || cart.isEmpty()) return;
        var pos = cart.getCurrentBlockPosOrRailBelow();
        if(level.getBlockState(pos).is(MasterForge.WOOD_RAIL_TRAPDOOR.get())) {
            var destination = level.getCapability(Capabilities.Item.BLOCK, pos.below(), Direction.UP);
            moveOne(VanillaContainerWrapper.of(cart), destination);
        }
    }
}
