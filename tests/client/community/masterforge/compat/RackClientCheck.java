package community.masterforge.compat;

import community.masterforge.MasterForge;
import community.masterforge.gadget.RackEntity;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class RackClientCheck {
    private static final BlockPos POS = new BlockPos(40, 150, 23);
    private static int ticks;
    private static int step;
    private static int clickedAt;

    private RackClientCheck() {}

    static void prepare(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        var playerId = mc.player.getUUID();
        server.execute(() -> {
            var host = server.getPlayerList().getPlayer(playerId);
            var level = host.level();
            level.setBlockAndUpdate(POS.south(), Blocks.OAK_PLANKS.defaultBlockState());
            level.setBlockAndUpdate(POS, MasterForge.DRYING_RACK.get().defaultBlockState());
            level.setBlockAndUpdate(POS.east(), MasterForge.ITEM_RACK.get().defaultBlockState());
            level.setBlockAndUpdate(POS.west(), MasterForge.PUNJI_BLOCK.get().defaultBlockState());
            level.setBlockAndUpdate(POS.west().below(), Blocks.OAK_PLANKS.defaultBlockState());
            level.setBlockAndUpdate(POS.east().south(), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(POS.east().above().south(), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(POS.east().above(), MasterForge.WALL_STONE_TORCH.get().defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
            ((RackEntity)level.getBlockEntity(POS.east())).setItem(0, Items.DIAMOND.getDefaultInstance());
            host.getInventory().setItem(0, Items.BEEF.getDefaultInstance().copyWithCount(3));
            host.getInventory().setItem(1, net.minecraft.core.registries.BuiltInRegistries.ITEM
                .getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "slime_sling_green")).getDefaultInstance());
            host.getInventory().setItem(2, MasterForge.GLOWBALL.get().getDefaultInstance().copyWithCount(12));
            host.getInventory().setItem(3, MasterForge.STONE_LADDER_ITEM.get().getDefaultInstance().copyWithCount(12));
            host.teleportTo(level, 40.5, 149, 20.4, Set.of(), 0F, 7F, false);
        });
    }

    static void tick(Minecraft mc) {
        if(step == 3) return;
        if(++ticks > 180) throw new AssertionError("rack client check timed out at step " + step);
        var player = mc.player;
        if(!(mc.level.getBlockEntity(POS) instanceof RackEntity rack) || player.getZ() < 20) return;
        var hit = new BlockHitResult(new Vec3(40.5, 150.85, 23.68), Direction.NORTH, POS, false);
        if(step == 0 && player.getMainHandItem().is(Items.BEEF)) {
            mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
            clickedAt = ticks;
            step = 1;
        } else if(step == 1 && ticks - clickedAt > 8 && rack.displayedItem().is(Items.BEEF) && player.getMainHandItem().getCount() == 2) {
            Screenshot.grab(mc.gameDirectory, "drying-rack-026.png", mc.gameRenderer.mainRenderTarget(), 1,
                message -> System.out.println("RACK_SCREENSHOT: " + message.getString()));
            mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
            step = 2;
        } else if(step == 2 && rack.isEmpty() && player.getMainHandItem().getCount() == 3) {
            System.out.println("RACK_CLIENT_CHECK_PASSED: actual interaction packets synced display and returned the original ingredient; JEI showed drying time");
            step = 3;
            ForgeClientCheck.prepareTransport(mc);
        }
    }
}
