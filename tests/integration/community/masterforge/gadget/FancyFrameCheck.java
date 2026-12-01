package community.masterforge.gadget;

import community.masterforge.MasterForge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class FancyFrameCheck {
    private FancyFrameCheck() {}

    public static void run(ServerLevel level, Player player) {
        for(var style : FancyFrame.Style.values()) {
            var id = Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "fancy_frame_" + style.getSerializedName());
            check(level.getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, id)).isPresent(),
                "no frame recipe for " + style);
        }

        var support = new BlockPos(6, 157, 13);
        var anchor = support.north();
        var facing = Direction.NORTH;
        level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
        var item = MasterForge.frameItem(FancyFrame.Style.COBALT);
        var hand = InteractionHand.MAIN_HAND;
        var stack = item.getDefaultInstance().copyWithCount(2);
        player.setItemInHand(hand, stack);
        var hit = new BlockHitResult(Vec3.atCenterOf(support).relative(facing, .5), facing, support, false);
        var use = new UseOnContext(player, hand, hit);
        check(item.useOn(use).consumesAction() && stack.getCount() == 1, "frame was not placed");
        check(!item.useOn(use).consumesAction() && stack.getCount() == 1, "duplicate frame occupied the same wall space");
        var area = new AABB(anchor).inflate(1);
        var frame = level.getEntitiesOfClass(FancyFrame.class, area, entry -> true).getFirst();
        check(frame.style() == FancyFrame.Style.COBALT && frame.getPickResult().is(item), "placed frame lost its style");

        var map = MapItem.create(level, 0, 0, (byte)0, true, false);
        player.setItemInHand(hand, map);
        check(frame.interact(player, hand, frame.position()).consumesAction() && map.isEmpty(), "native frame did not accept a map");
        check(frame.interact(player, hand, frame.position()).consumesAction() && frame.getAnalogOutput() == 2,
            "native rotation did not update comparator value");
        var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        frame.saveWithoutId(saved);
        frame.discard();
        var reloaded = MasterForge.FANCY_FRAME_ENTITY.get().create(level, EntitySpawnReason.LOAD);
        reloaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult()));
        check(level.addFreshEntity(reloaded) && reloaded.style() == FancyFrame.Style.COBALT && reloaded.getRotation() == 1
            && reloaded.getFramedMapId(reloaded.getItem()) != null, "frame style, map identity or rotation was lost on load");
        reloaded.dropItem(level, null);
        long returned = level.getEntitiesOfClass(ItemEntity.class, area, entity -> entity.getItem().is(item)).size();
        check(returned == 1, "frame did not drop its own variant");
        reloaded.discard();
        player.setItemInHand(hand, ItemStack.EMPTY);
        System.out.println("FANCY_FRAME_CHECK_PASSED: six recipes, wall placement, duplicate rejection, map, rotation, save and variant drops");
    }

    private static void check(boolean condition, String reason) {
        if(!condition) throw new AssertionError(reason);
    }
}
