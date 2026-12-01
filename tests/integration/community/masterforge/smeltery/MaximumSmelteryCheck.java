package community.masterforge.smeltery;

import community.masterforge.MasterForge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class MaximumSmelteryCheck {
    private MaximumSmelteryCheck() {}

    public static void run(ServerLevel level, Player viewer) {
        var origin = new BlockPos(83, -35, 41);
        var controller = origin.west();
        var tankPos = controller.south();
        var brick = MasterForge.SEARED_BRICKS.get().defaultBlockState();
        for(int x = 0; x < 7; x++) {
            for(int z = 0; z < 7; z++) level.setBlock(origin.offset(x, -1, z), brick, Block.UPDATE_CLIENTS);
        }
        for(int y = 0; y < FurnaceStructure.MAX_HEIGHT; y++) {
            for(int offset = 0; offset < 7; offset++) {
                level.setBlock(origin.offset(-1, y, offset), brick, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(7, y, offset), brick, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(offset, y, -1), brick, Block.UPDATE_CLIENTS);
                level.setBlock(origin.offset(offset, y, 7), brick, Block.UPDATE_CLIENTS);
            }
        }
        level.setBlockAndUpdate(controller, MasterForge.SMELTERY_CONTROLLER.get().defaultBlockState()
            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        level.setBlockAndUpdate(tankPos, MasterForge.SEARED_TANK.get().defaultBlockState());
        var device = (SmelteryEntity)level.getBlockEntity(controller);
        device.refreshStructure(level, controller);
        check(device.center() != null && device.width() == 7 && device.depth() == 7
            && device.height() == 256 && device.inputCount() == SmelteryMenu.MAX_INPUT, "maximum chamber did not form");
        var tank = (SearedTankEntity)level.getBlockEntity(tankPos);
        var rawGold = ItemResource.of(Items.RAW_GOLD);
        int last = SmelteryMenu.MAX_INPUT - 1;
        try(var tx = Transaction.openRoot()) {
            check(device.items().insert(last, rawGold, 2, tx) == 2, "would not simulate insertion into final slot");
        }
        check(device.occupiedInputExtent() == 0, "aborted insertion left the final slot occupied");
        try(var tx = Transaction.openRoot()) {
            check(device.items().insert(last, rawGold, 2, tx) == 2, "would not insert into final slot");
            check(tank.fluids().insert(0, FluidResource.of(Fluids.LAVA), 50, tx) == 50, "fuel setup failed");
            tx.commit();
        }
        viewer.setPos(controller.getX() - .5, controller.getY(), controller.getZ() + .5);
        var menu = new SmelteryMenu(99, viewer.getInventory(), ContainerLevelAccess.create(level, controller), device);
        int finalPage = menu.maxPage();
        check(menu.clickMenuButton(viewer, SmelteryMenu.PAGE_BUTTON_START + finalPage)
            && menu.getSlot(31).getItem().is(Items.RAW_GOLD), "last page did not display the final slot");
        device.tickStructure(level, controller);
        device.tick();
        var restored = (SmelteryEntity)BlockEntity.loadStatic(controller, device.getBlockState(),
            device.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
        restored.setLevel(level);
        for(int i = 0; i < 371; i++) restored.tick();
        check(restored.amount(Metal.GOLD) == 1 && restored.input().getItem(last).getCount() == 1
            && restored.occupiedInputExtent() == SmelteryMenu.MAX_INPUT, "last slot progress or material lost on reload");
        System.out.println("MAXIMUM_SMELTERY_CHECK_PASSED: 7x7x256, item rollback, last page and saved heating");
    }

    private static void check(boolean expected, String failure) {
        if(!expected) throw new AssertionError(failure);
    }
}
