package community.masterforge.compat;

import community.masterforge.MasterForge;
import community.masterforge.gadget.PiggybackCarrier;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;

final class PiggybackClientCheck {
    private static final BlockPos PAD = new BlockPos(42, 148, 16);
    private static int stage;
    private static int ticks;
    private static int retryAt;

    private PiggybackClientCheck() {}

    static void prepare(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        var id = mc.player.getUUID();
        server.execute(() -> {
            var host = server.getPlayerList().getPlayer(id);
            var level = host.level();
            for(var pos : BlockPos.betweenClosed(PAD.offset(-4, 0, -4), PAD.offset(4, 0, 4))) {
                level.setBlockAndUpdate(pos, Blocks.GRASS_BLOCK.defaultBlockState());
            }
            for(int n = 0; n < 4; n++) {
                var sheep = EntityTypes.SHEEP.create(level, EntitySpawnReason.COMMAND);
                sheep.setNoAi(true);
                sheep.setPos(40.5 + n, 149, 15.5);
                level.addFreshEntity(sheep);
            }
            host.getInventory().setItem(0, MasterForge.PIGGYBACK_PACK.get().getDefaultInstance().copyWithCount(4));
            host.setItemSlot(EquipmentSlot.CHEST, Items.LEATHER_CHESTPLATE.getDefaultInstance());
            host.teleportTo(level, 42.5, 149, 13.5, Set.of(), 0F, 0F, false);
        });
    }

    static void tick(Minecraft mc) {
        if(stage == 4) return;
        var player = mc.player;
        var sheep = mc.level.getEntitiesOfClass(Sheep.class, new AABB(PAD).inflate(6), entity -> true);
        var count = sheep.stream().filter(entity -> entity.getVehicle() instanceof PiggybackCarrier).count();
        if(++ticks > 260) throw new AssertionError("piggyback timed out at stage " + stage
            + " player=" + player.position() + " sheep=" + sheep.size() + " riders=" + count + " held=" + player.getMainHandItem());
        if(stage == 0 && player.getZ() < 17 && sheep.size() >= 4) {
            player.getInventory().setSelectedSlot(0);
            if(!player.getMainHandItem().is(MasterForge.PIGGYBACK_PACK.get()) || ticks < retryAt) return;
            if(count < 3) {
                var target = sheep.stream().filter(entity -> !entity.isPassenger()).findFirst().orElseThrow();
                mc.gameMode.interact(player, target, new EntityHitResult(target), InteractionHand.MAIN_HAND);
                retryAt = ticks + 6;
            } else {
                var extra = sheep.stream().filter(entity -> !entity.isPassenger()).findFirst().orElseThrow();
                mc.gameMode.interact(player, extra, new EntityHitResult(extra), InteractionHand.MAIN_HAND);
                retryAt = ticks + 10;
                stage = 1;
            }
        } else if(stage == 1 && ticks >= retryAt) {
            if(count != 3 || player.getItemBySlot(EquipmentSlot.CHEST).getCount() != 3 || player.getMainHandItem().getCount() != 1) {
                throw new AssertionError("client did not resolve three riders and the pack limit");
            }
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
            Screenshot.grab(mc.gameDirectory, "piggyback-028.png", mc.gameRenderer.mainRenderTarget(), 1,
                message -> System.out.println("PIGGYBACK_SCREENSHOT: " + message.getString()));
            var server = mc.getSingleplayerServer();
            var id = player.getUUID();
            server.execute(() -> {
                var host = server.getPlayerList().getPlayer(id);
                if(host.getInventory().getNonEquipmentItems().stream().noneMatch(item -> item.is(Items.LEATHER_CHESTPLATE))) {
                    throw new AssertionError("old chest armor was lost");
                }
                host.teleportTo(host.level(), 44.5, 149, 18.5, Set.of(), 0F, 0F, false);
            });
            stage = 2;
        } else if(stage == 2 && player.getZ() > 18) {
            var riders = sheep.stream().filter(entity -> entity.getVehicle() instanceof PiggybackCarrier).toList();
            if(riders.size() != 3 || riders.stream().anyMatch(entity -> entity.distanceTo(player) > 5)) return;
            var server = mc.getSingleplayerServer();
            var id = player.getUUID();
            server.execute(() -> server.getPlayerList().getPlayer(id).setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY));
            stage = 3;
        } else if(stage == 3 && count == 0 && sheep.size() >= 4 && player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) {
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            System.out.println("PIGGYBACK_CLIENT_CHECK_PASSED: three real pickups, fourth rejected, previous armor retained, movement and unequip unload");
            stage = 4;
            ForgeClientCheck.prepareSpaghetti(mc);
        }
    }
}
