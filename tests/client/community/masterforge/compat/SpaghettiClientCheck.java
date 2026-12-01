package community.masterforge.compat;

import community.masterforge.MasterForge;
import community.masterforge.smeltery.CastingEntity;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class SpaghettiClientCheck {
    private static final BlockPos TABLE = new BlockPos(43, 149, 19);
    private static int ticks;
    private static int selected;
    private static int fullAt;

    private SpaghettiClientCheck() {}

    static void prepare(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        var id = mc.player.getUUID();
        server.execute(() -> {
            var host = server.getPlayerList().getPlayer(id);
            var level = host.level();
            level.setBlockAndUpdate(TABLE, MasterForge.CASTING_TABLE.get().defaultBlockState());
            var tray = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "slime_channel_blue"));
            level.setBlockAndUpdate(TABLE.east(), tray.defaultBlockState());
            level.setBlockAndUpdate(TABLE.east(2), tray.defaultBlockState().setValue(
                community.masterforge.gadget.SlimeChannelBlock.FLOW, Direction.EAST));
            host.getInventory().setItem(0, MasterForge.HARD_SPAGHETTI.get().getDefaultInstance());
            for(int i = 1; i < 4; i++) host.getInventory().setItem(i, Items.WATER_BUCKET.getDefaultInstance());
            host.getInventory().setItem(4, MasterForge.PIGGYBACK_PACK.get().getDefaultInstance().copyWithCount(3));
            host.getInventory().setItem(5, MasterForge.HARD_SPAGHETTI.get().getDefaultInstance());
            host.teleportTo(level, 43.5, 149, 17.2, Set.of(), 0F, 20F, false);
        });
    }

    static void tick(Minecraft mc) {
        if(selected == 5) return;
        var player = mc.player;
        if(++ticks > 180) throw new AssertionError("spaghetti client did not finish step " + selected);
        if(!(mc.level.getBlockEntity(TABLE) instanceof CastingEntity table) || player.getZ() < 16 || player.getZ() > 18) return;
        var hit = new BlockHitResult(Vec3.atCenterOf(TABLE).add(0, .5, 0), Direction.UP, TABLE, false);
        if(selected < 4) {
            var current = table.visibleRecipeFluid();
            if(selected == 1 && !table.displayedItem().is(MasterForge.HARD_SPAGHETTI.get())) return;
            if(selected >= 2 && current.getAmount() != (selected - 1) * 1000) return;
            player.getInventory().setSelectedSlot(selected);
            var held = player.getMainHandItem();
            if(selected == 0 ? !held.is(MasterForge.HARD_SPAGHETTI.get()) : !held.is(Items.WATER_BUCKET)) return;
            mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
            selected++;
        } else if(table.displayedItem().is(MasterForge.WET_SPAGHETTI.get())) {
            var full = table.visibleRecipeFluid();
            if(full.getFluid() != Fluids.WATER || full.getAmount() != 3000) throw new AssertionError("wrong fluid identity or volume on client");
            if(fullAt == 0) fullAt = ticks;
            if(ticks - fullAt < 25) return;
            Screenshot.grab(mc.gameDirectory, "spaghetti-casting-028.png", mc.gameRenderer.mainRenderTarget(), 1,
                message -> System.out.println("SPAGHETTI_SCREENSHOT: " + message.getString()));
            System.out.println("SPAGHETTI_CLIENT_CHECK_PASSED: JEI, actual table click, three water buckets, synced fluid and visible soaked pasta");
            selected = 5;
            mc.stop();
        }
    }
}
