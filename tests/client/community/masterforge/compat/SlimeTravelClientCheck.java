package community.masterforge.compat;

import community.masterforge.MasterForge;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

final class SlimeTravelClientCheck {
    private static final BlockPos PAD = new BlockPos(40, 148, 18);
    private static int ticks;
    private static int stage;
    private static int drawStart;
    private static boolean fell;

    private SlimeTravelClientCheck() {}

    static void prepare(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        var playerId = mc.player.getUUID();
        server.execute(() -> {
            var host = server.getPlayerList().getPlayer(playerId);
            var level = host.level();
            for(var pos : BlockPos.betweenClosed(PAD.offset(-8, 0, -8), PAD.offset(8, 0, 8))) {
                level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
            }
            host.setGameMode(GameType.SURVIVAL);
            host.setHealth(host.getMaxHealth());
            host.getInventory().setSelectedSlot(0);
            host.getInventory().setItem(0, gadget("slime_sling_green").getDefaultInstance());
            host.setItemSlot(EquipmentSlot.FEET, gadget("slime_boots_blue").getDefaultInstance());
            host.teleportTo(level, 40.5, 158, 18.5, Set.of(), 0F, 55F, false);
        });
    }

    static void tick(Minecraft mc) {
        if(stage == 4) return;
        var player = mc.player;
        if(++ticks > 220) throw new AssertionError("slime travel check timed out at stage " + stage
            + " pos=" + player.position() + " speed=" + player.getDeltaMovement() + " fell=" + fell);
        if(stage == 0) {
            if(!player.getItemBySlot(EquipmentSlot.FEET).is(gadget("slime_boots_blue"))
                || player.getZ() < 17 || player.getY() < 148) return;
            if(player.getDeltaMovement().y < -.5) fell = true;
            if(!fell || player.getDeltaMovement().y < .35 || player.getY() > 151) return;
            if(player.getHealth() != player.getMaxHealth()) throw new AssertionError("boots took damage on landing");
            System.out.println("SLIME_BOOTS_CLIENT_CHECK_PASSED: actual fall reversed vertical movement without injury");
            stage = 1;
            mc.options.keyShift.setDown(true);
        } else if(stage == 1) {
            if(!player.onGround()) return;
            mc.options.keyShift.setDown(false);
            player.getInventory().setSelectedSlot(0);
            if(!player.getMainHandItem().is(gadget("slime_sling_green"))) throw new AssertionError("sling did not sync");
            mc.options.keyUse.setDown(true);
            mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
            drawStart = ticks;
            stage = 2;
        } else if(stage == 2 && ticks - drawStart > 16) {
            if(!player.isUsingItem()) throw new AssertionError("sling did not draw on right click");
            mc.options.keyUse.setDown(false);
            mc.gameMode.releaseUsingItem(player);
            stage = 3;
        } else if(stage == 3 && player.getZ() < 17) {
            if(player.getY() <= 149) throw new AssertionError("sling did not launch upwards");
            Screenshot.grab(mc.gameDirectory, "slime-travel-026.png", mc.gameRenderer.mainRenderTarget(), 1,
                message -> System.out.println("SLIME_TRAVEL_SCREENSHOT: " + message.getString()));
            System.out.println("SLIME_SLING_CLIENT_CHECK_PASSED: charged right click launched away from the targeted floor");
            stage = 4;
            ForgeClientCheck.prepareRack(mc);
        }
    }

    private static Item gadget(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, id));
    }
}
