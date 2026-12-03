package community.masterforge.gadget;

import community.masterforge.MasterForge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

public final class SlimeChannelCheck {
    private SlimeChannelCheck() {}

    public static void run(ServerLevel level) {
        var pos = new BlockPos(6, 162, 7);
        var block = (SlimeChannelBlock)BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "slime_channel_green"));
        var floor = block.defaultBlockState().setValue(SlimeChannelBlock.FLOW, Direction.EAST);
        level.setBlockAndUpdate(pos, floor);
        Vec3 center = Vec3.atBottomCenterOf(pos).add(0, .1, 0);
        var item = new ItemEntity(level, center.x, center.y, center.z, Items.GOLD_INGOT.getDefaultInstance());
        item.setDeltaMovement(0D, -.1D, 0D);
        item.applyEffectsFromBlocks(center, center);
        check(item.getDeltaMovement().distanceTo(new Vec3(.015D, -.05D, 0D)) < 1E-6, "horizontal channel did not boost dropped item");
        var zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
        zombie.setPos(center);
        zombie.setDeltaMovement(Vec3.ZERO);
        zombie.applyEffectsFromBlocks(center, center);
        check(zombie.getDeltaMovement().distanceTo(new Vec3(.01D, 0D, 0D)) < 1E-6, "horizontal channel did not boost mob");
        level.setBlockAndUpdate(pos.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        item.setDeltaMovement(Vec3.ZERO);
        item.applyEffectsFromBlocks(center, center);
        check(item.getDeltaMovement().equals(Vec3.ZERO), "powered channel did not stop movement");
        level.removeBlock(pos.above(), false);
        var wall = floor.setValue(BlockStateProperties.FACING, Direction.WEST).setValue(SlimeChannelBlock.FLOW, Direction.UP);
        level.setBlockAndUpdate(pos, wall);
        Vec3 edge = center.add(-.25D, 0, 0);
        item.setPos(edge);
        item.setDeltaMovement(Vec3.ZERO);
        item.applyEffectsFromBlocks(edge, edge);
        check(item.getDeltaMovement().distanceTo(new Vec3(0D, .045D, 0D)) < 1E-6, "wall channel did not lift item");
        for (var liquid : java.util.List.of(MasterForge.BLUE_SLIME_LIQUID, MasterForge.PURPLE_SLIME_LIQUID)) {
            level.setBlockAndUpdate(pos, liquid.get().defaultBlockState());
            zombie.setPos(center);
            zombie.setDeltaMovement(Vec3.ZERO);
            zombie.baseTick();
            zombie.travel(new Vec3(1, 0, 0));
            check(zombie.getX() > center.x, "living entity cannot move through " + liquid.getId());
        }
        level.removeBlock(pos, false);
        item.discard();
        zombie.discard();
        System.out.println("SLIME_CHANNEL_CHECK_PASSED: actual collision scan, floor items and mobs, wall lift, live redstone pause and island slime swimming");
    }

    private static void check(boolean valid, String reason) {
        if(!valid) throw new AssertionError(reason);
    }
}
