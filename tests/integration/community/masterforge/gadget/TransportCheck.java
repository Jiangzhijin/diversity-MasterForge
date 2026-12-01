package community.masterforge.gadget;

import community.masterforge.MasterForge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.vehicle.minecart.MinecartHopper;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

public final class TransportCheck {
    private TransportCheck() {}

    public static void run(ServerLevel level) {
        var pos = new BlockPos(12, 156, 10);
        level.setBlockAndUpdate(pos.below(), Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(pos.above(), Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(pos, MasterForge.WOODEN_HOPPER.get().defaultBlockState());
        var source = (Container)level.getBlockEntity(pos.above());
        var receiver = (Container)level.getBlockEntity(pos.below());
        var hopper = (WoodenHopperEntity)level.getBlockEntity(pos);
        source.setItem(0, Items.IRON_INGOT.getDefaultInstance().copyWithCount(3));
        var power = pos.east();
        level.setBlockAndUpdate(power, Blocks.REDSTONE_BLOCK.defaultBlockState());
        check(!level.getBlockState(pos).getValue(HopperBlock.ENABLED), "wooden hopper did not lock under power");
        step(level, pos, hopper, 20);
        check(hopper.isEmpty() && source.getItem(0).getCount() == 3, "locked hopper pulled an item");
        level.removeBlock(power, false);
        step(level, pos, hopper, 1);
        check(hopper.getContainerSize() == 1 && hopper.getItem(0).getCount() == 1 && receiver.isEmpty(), "hopper did not pull into one slot");

        step(level, pos, hopper, 8);
        var saved = hopper.saveWithoutMetadata(level.registryAccess());
        level.removeBlockEntity(pos);
        hopper = new WoodenHopperEntity(pos, level.getBlockState(pos));
        hopper.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
        level.setBlockEntity(hopper);
        step(level, pos, hopper, 7);
        check(receiver.isEmpty() && hopper.getItem(0).getCount() == 1, "wooden hopper reset saved cooldown");
        step(level, pos, hopper, 1);
        check(receiver.getItem(0).getCount() == 1 && hopper.getItem(0).getCount() == 1 && source.getItem(0).getCount() == 1,
            "hopper did not send and refill after 16 ticks");
        for(int slot = 0; slot < receiver.getContainerSize(); slot++) {
            receiver.setItem(slot, Items.STONE.getDefaultInstance().copyWithCount(64));
        }
        step(level, pos, hopper, 16);
        check(hopper.getItem(0).getCount() == 2 && source.isEmpty(), "full destination lost or duplicated hopper contents");

        var chain = pos.east(2);
        level.setBlockAndUpdate(chain.below(2), Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(chain.below(), MasterForge.WOODEN_HOPPER.get().defaultBlockState());
        level.setBlockAndUpdate(chain, MasterForge.WOODEN_HOPPER.get().defaultBlockState());
        var upper = (WoodenHopperEntity)level.getBlockEntity(chain);
        var lower = (WoodenHopperEntity)level.getBlockEntity(chain.below());
        var vault = (Container)level.getBlockEntity(chain.below(2));
        upper.setItem(0, Items.GOLD_INGOT.getDefaultInstance());
        step(level, chain, upper, 16);
        check(upper.isEmpty() && lower.getItem(0).is(Items.GOLD_INGOT), "first hopper did not feed the second");
        step(level, chain.below(), lower, 15);
        check(vault.isEmpty(), "chain bypassed the recipient hopper cooldown");
        step(level, chain.below(), lower, 1);
        check(vault.getItem(0).is(Items.GOLD_INGOT) && lower.isEmpty(), "chain did not deliver after its cooldown");

        var rail = pos.offset(-5, 0, 0);
        var unloading = MasterForge.WOOD_RAIL_TRAPDOOR.get().defaultBlockState();
        level.setBlockAndUpdate(rail.below(), Blocks.BARREL.defaultBlockState());
        check(unloading.canSurvive(level, rail), "unloading rail cannot sit on a barrel");
        for(int offset = -2; offset <= 2; offset++) {
            var segment = rail.offset(0, 0, offset);
            if(offset != 0) level.setBlockAndUpdate(segment.below(), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(segment, offset == 0 ? unloading : MasterForge.WOOD_RAIL.get().defaultBlockState());
        }
        var crate = (Container)level.getBlockEntity(rail.below());
        for(int slot = 0; slot < crate.getContainerSize(); slot++) crate.setItem(slot, Items.STONE.getDefaultInstance().copyWithCount(64));
        MinecartHopper cart = EntityTypes.HOPPER_MINECART.create(level, EntitySpawnReason.COMMAND);
        cart.setPos(Vec3.atBottomCenterOf(rail).add(0, .07, 0));
        cart.setItem(0, Items.GOLD_INGOT.getDefaultInstance().copyWithCount(3));
        level.addFreshEntity(cart);
        level.tickNonPassenger(cart);
        check(cart.isOnRails() && cart.getItem(0).getCount() == 3, "full rail receiver lost cart contents");
        crate.clearContent();
        level.tickNonPassenger(cart);
        check(cart.getItem(0).getCount() == 2 && crate.getItem(0).is(Items.GOLD_INGOT), "hopper cart did not unload one item through the rail");
        cart.setPos(Vec3.atBottomCenterOf(rail.north()).add(0, .07, 0));
        level.tickNonPassenger(cart);
        check(cart.getItem(0).getCount() == 2 && crate.getItem(0).getCount() == 1, "ordinary wooden rail unloaded a cart");
        crate.clearContent();
        cart.setPos(Vec3.atBottomCenterOf(rail.north(2)).add(0, .07, 0));
        cart.setDeltaMovement(0, 0, .37);
        for(int ticks = 0; ticks < 18 && cart.getZ() < rail.getZ() + 1; ticks++) level.tickNonPassenger(cart);
        check(cart.getZ() >= rail.getZ() + 1 && !crate.isEmpty()
            && cart.getItem(0).getCount() + crate.getItem(0).getCount() == 2,
            "a moving hopper cart did not conserve inventory while passing the unloading rail");
        cart.discard();
        var curve = rail.offset(-4, 0, 5);
        for(var segment : java.util.List.of(curve, curve.north(), curve.east())) {
            level.setBlockAndUpdate(segment.below(), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(segment, segment.equals(curve) ? unloading : MasterForge.WOOD_RAIL.get().defaultBlockState());
        }
        check(level.getBlockState(curve).getValue(RailBlock.SHAPE) == RailShape.NORTH_EAST, "wooden rails did not connect around a corner");
        System.out.println("WOOD_TRANSPORT_CHECK_PASSED: one slot, redstone lock, saved 16-tick delay, cart rail traversal and blocked receiver rollback");
    }

    private static void step(ServerLevel level, BlockPos pos, WoodenHopperEntity hopper, int ticks) {
        for(int i = 0; i < ticks; i++) WoodenHopperEntity.tick(level, pos, level.getBlockState(pos), hopper);
    }

    private static void check(boolean condition, String reason) {
        if(!condition) throw new AssertionError(reason);
    }
}
