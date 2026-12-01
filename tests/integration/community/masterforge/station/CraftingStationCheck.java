package community.masterforge.station;

import com.mojang.authlib.GameProfile;
import community.masterforge.MasterForge;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

public final class CraftingStationCheck {
    public static void run(ServerLevel level) {
        var pos = new BlockPos(6, 171, 6);
        var alice = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes("TestCrafter".getBytes(StandardCharsets.UTF_8)), "TestCrafter"));
        var bob = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes("TestViewer".getBytes(StandardCharsets.UTF_8)), "TestViewer"));
        alice.setPos(6.5, 171, 4.5);
        bob.setPos(6.5, 171, 5.5);
        level.setBlockAndUpdate(pos, MasterForge.CRAFTING_STATION.get().defaultBlockState());
        level.setBlockAndUpdate(pos.east(), Blocks.CHEST.defaultBlockState());
        level.setBlockAndUpdate(pos.west(), MasterForge.TOOL_STATION.get().defaultBlockState());
        var entity = (CraftingStationEntity)level.getBlockEntity(pos);
        var chest = (ChestBlockEntity)level.getBlockEntity(pos.east());
        chest.setItem(0, Items.DIAMOND.getDefaultInstance());
        var access = ContainerLevelAccess.create(level, pos);
        var neighbor = CraftingStationBlock.findChest(level, pos, alice);
        var a = new CraftingStationMenu(23, alice.getInventory(), entity, neighbor, access);
        var b = new CraftingStationMenu(24, bob.getInventory(), entity, neighbor, access);
        check(a.chestSlots() == 27 && a.getSlot(46).getItem().is(Items.DIAMOND), "chest did not join station");
        check((a.stationTabs() & (1 << StationTabs.TOOL_STATION)) != 0, "tool station tab did not link");
        a.setCarried(Items.OAK_LOG.getDefaultInstance().copyWithCount(2));
        a.clicked(1, 0, ContainerInput.PICKUP, alice);
        b.broadcastChanges();
        check(b.getSlot(0).getItem().is(Items.OAK_PLANKS) && b.getSlot(0).getItem().getCount() == 4, "other viewer missed result");
        a.clicked(0, 0, ContainerInput.PICKUP, alice);
        check(a.getCarried().is(Items.OAK_PLANKS) && entity.grid.getItem(0).getCount() == 1, "native crafting did not consume one log");
        b.clicked(0, 0, ContainerInput.PICKUP, bob);
        check(b.getCarried().isEmpty() && entity.grid.getItem(0).getCount() == 1, "stale viewer crafted without a refreshed grid");
        a.removed(alice);
        check(entity.grid.getItem(0).is(Items.OAK_LOG), "closing a menu dropped the crafting grid");
        var copy = (CraftingStationEntity)BlockEntity.loadStatic(pos, entity.getBlockState(),
            entity.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
        check(copy.grid.getItem(0).is(Items.OAK_LOG) && copy.grid.getItem(0).getCount() == 1, "grid did not survive save");
        level.setBlockAndUpdate(pos.east().above(), Blocks.STONE.defaultBlockState());
        check(CraftingStationBlock.findChest(level, pos, alice) == null, "blocked chest was exposed by station");
        System.out.println("CRAFTING_STATION_CHECK_PASSED: neighbor chest, station tabs, two viewers, recipes and persistent grid");
    }

    private static void check(boolean condition, String failure) {
        if(!condition) throw new AssertionError(failure);
    }
}
