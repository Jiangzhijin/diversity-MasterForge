package community.masterforge.smeltery;

import community.masterforge.MasterForge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class NonmetalCastingCheck {
    public static void run(ServerLevel level) {
        var center = new BlockPos(8, 168, 8);
        var controller = center.north(2);
        var tankPos = center.west(2);
        var bricks = MasterForge.SEARED_BRICKS.get().defaultBlockState();
        for(int x = -2; x <= 2; x++) {
            for(int z = -2; z <= 2; z++) {
                boolean wall = Math.abs(x) == 2 || Math.abs(z) == 2;
                if(Math.abs(x) == 2 && Math.abs(z) == 2) continue;
                level.setBlockAndUpdate(center.offset(x, wall ? 0 : -1, z), bricks);
            }
        }
        level.setBlockAndUpdate(controller, MasterForge.SMELTERY_CONTROLLER.get().defaultBlockState());
        level.setBlockAndUpdate(tankPos, MasterForge.SEARED_TANK.get().defaultBlockState()
            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        var furnace = (SmelteryEntity)level.getBlockEntity(controller);
        furnace.refreshStructure(level, controller);
        check(furnace.center() != null, "small smeltery fixture did not form");
        int accepted;
        try(var tx = Transaction.openRoot()) {
            accepted = furnace.liquids().insert(Metal.WATER.ordinal(), FluidResource.of(Fluids.WATER), 1000, tx);
            accepted += furnace.liquids().insert(Metal.LAVA.ordinal(), FluidResource.of(Fluids.LAVA), 1000, tx);
            tx.commit();
        }
        check(accepted == 2000, "smeltery rejected canonical vanilla water or lava");
        for(int i = 0; i < 8; i++) check(furnace.alloy(), "missing fractional obsidian alloy");
        check(furnace.amountMb(Metal.OBSIDIAN) == 288 && furnace.totalMb() == 288, "obsidian ratio or capacity is wrong");

        var pig = EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND);
        pig.setPos(center.getX() + .5, center.getY() + .02, center.getZ() + .5);
        level.addFreshEntity(pig);
        var charge = new ItemEntity(level, center.getX() + .5, center.getY() + .02, center.getZ() + .5, Items.SAND.getDefaultInstance());
        level.addFreshEntity(charge);
        furnace.tickStructure(level, controller);
        check(pig.getHealth() < pig.getMaxHealth() && furnace.amountMb(Metal.BLOOD) == 20, "hot furnace did not melt a living entity: health=" + pig.getHealth() + ", blood=" + furnace.amountMb(Metal.BLOOD));
        check(!charge.isAlive() && furnace.input().getItem(0).is(Items.SAND), "meltable item dropped into the furnace was not collected");
        pig.discard();

        var basinPos = tankPos.west().below();
        level.setBlockAndUpdate(basinPos, MasterForge.CASTING_BASIN.get().defaultBlockState());
        var basin = (CastingEntity)level.getBlockEntity(basinPos);
        furnace.select(Metal.OBSIDIAN);
        check(basin.pour(furnace) && furnace.amountMb(Metal.OBSIDIAN) == 0, "obsidian did not enter the empty basin");
        finish(basin, 150);
        check(basin.take().is(Items.OBSIDIAN), "empty basin did not yield obsidian");

        var tank = (SearedTankEntity)level.getBlockEntity(tankPos);
        try(var tx = Transaction.openRoot()) {
            check(tank.fluids().insert(0, FluidResource.of(Fluids.LAVA), 1000, tx) == 1000, "lava fuel could not be stored");
            tx.commit();
        }
        var faucetState = MasterForge.FAUCET.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST);
        level.setBlock(basinPos.above(), faucetState, Block.UPDATE_ALL);
        check(basin.place(Items.OAK_PLANKS.getDefaultInstance()), "plank was rejected from the basin");
        var faucet = (FaucetEntity)level.getBlockEntity(basinPos.above());
        int step = FaucetEntity.FLOW_PER_TICK;
        int partial = 11 * step;
        check(faucet.toggle(level) && tank.amount() == 1000 - step, "faucet did not start with exactly one flow step");
        for(int tick = 0; tick < 10; tick++) faucet.tick(level);
        check(basin.visibleRecipeFluid().getAmount() == partial && Math.abs(basin.fill(0) - partial / 250F) < .01F,
            "partial fill or visible height was incorrect");
        var oldBasin = basin.saveWithoutMetadata(level.registryAccess());
        oldBasin.remove("target_volume");
        basin.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(
            net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), oldBasin));
        basin.tick();
        check(Math.abs(basin.fill(0) - partial / 250F) < .01F, "surviving old partial cast did not restore its fluid height");
        var flowing = (FaucetEntity)net.minecraft.world.level.block.entity.BlockEntity.loadStatic(basinPos.above(), faucetState,
            faucet.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
        flowing.setLevel(level);
        check(faucet.toggle(level), "faucet could not stop");
        faucet.tick(level);
        check(tank.amount() == 1000 - partial && !flowing.visibleFluid().isEmpty(), "paused faucet lost remaining liquid or failed to save flow");
        while(!flowing.visibleFluid().isEmpty()) flowing.tick(level);
        check(tank.amount() == 750 && basin.visibleRecipeFluid().getAmount() == 250, "resumed faucet did not stop at exactly 250 mB");
        basin.tick();
        finish(basin, 100);
        check(basin.take().is(MasterForge.LAVAWOOD_ITEM.get()) && basin.take().isEmpty(), "lavawood did not consume the plank");

        check(basin.place(Items.DYED_TERRACOTTA.blue().getDefaultInstance()), "dyed terracotta was rejected from the basin");
        var fluid = basin.fluids(Direction.UP);
        try(var tx = Transaction.openRoot()) {
            check(fluid.insert(0, FluidResource.of(Fluids.WATER), 1000, tx) == 250, "washing overfilled the basin");
            tx.commit();
        }
        basin.tick();
        finish(basin, 150);
        check(basin.take().is(Items.TERRACOTTA), "washing did not remove dye");
        checkBucketMold(level, basinPos.west());
        checkClayCast(level, basinPos.west(2));
        checkMoltenBuckets(level, basinPos.west(3));
        checkLayers(level, furnace, controller);
        furnace.input().setItem(1, Items.SNOWBALL.getDefaultInstance());
        furnace.tickStructure(level, controller);
        check(furnace.progress(0) == 960 && furnace.progress(1) == 16, "different charges started with the same duration");
        for(int i = 0; i < 16; i++) furnace.tick();
        check(furnace.amountMb(Metal.WATER) == 125 && furnace.progress(0) == 944
            && furnace.remainingPercent(0) == 99, "short charge could not finish before a slower one");
        check(tank.amount() == 700 && furnace.burnTicks() == SmelteryEntity.TICKS_PER_BURN - 16,
            "sixteen simultaneous heating ticks did not use one shared fuel charge");
        var tag = furnace.saveWithFullMetadata(level.registryAccess());
        tag.putInt("burn_ticks", 1);
        var paused = (SmelteryEntity)net.minecraft.world.level.block.entity.BlockEntity.loadStatic(
            controller, furnace.getBlockState(), tag, level.registryAccess());
        paused.setLevel(level);
        paused.tick();
        paused.tick();
        check(paused.progress(0) == 943 && paused.burnTicks() == 0, "unfueled progress should stop after the last shared tick");
        paused.refreshStructure(level, controller);
        paused.tick();
        check(paused.progress(0) == 942 && tank.amount() == 650,
            "refueling after loading did not resume from the exact paused progress");
        System.out.println("NONMETAL_CASTING_CHECK_PASSED: obsidian from native fluids, item collection, melting damage and 250 mB basin recipes");
    }

    private static void checkClayCast(ServerLevel level, BlockPos pos) {
        var state = MasterForge.CASTING_TABLE.get().defaultBlockState();
        level.setBlockAndUpdate(pos, state);
        var table = (CastingEntity)level.getBlockEntity(pos);
        var kind = community.masterforge.tool.ToolPartItem.Kind.HEAD;
        var sample = MasterForge.part(community.masterforge.tool.Material.STONE, kind);
        check(table.place(sample), "clay cast master could not be placed");
        try(var tx = Transaction.openRoot()) {
            int added = table.fluids(Direction.UP).insert(0, MoltenFluids.resource(Metal.CLAY), 320, tx);
            check(added == 288, "cast creation used the wrong amount of clay");
            tx.commit();
        }
        table.tick();
        finish(table, table.cooling());
        var cast = table.take();
        check(cast.is(MasterForge.clayCast(kind).getItem()) && table.take().isEmpty(), "clay casting retained the master");
        check(table.place(cast), "clay cast could not be placed");
        try(var tx = Transaction.openRoot()) {
            int added = table.fluids(Direction.UP).insert(0, MoltenFluids.resource(Metal.IRON), 700, tx);
            check(added == 288, "clay cast used the wrong amount of iron");
            tx.commit();
        }
        table.tick();
        finish(table, table.cooling());
        check(table.take().is(MasterForge.part(community.masterforge.tool.Material.IRON, kind).getItem())
            && table.take().isEmpty(), "single-use cast did not disappear");
        var shard = community.masterforge.tool.ToolPartItem.Kind.SHARD;
        check(table.place(MasterForge.cast(shard)), "shard cast could not be placed");
        try(var tx = Transaction.openRoot()) {
            int accepted = table.fluids(Direction.UP).insert(0, MoltenFluids.resource(Metal.COBALT), 144, tx);
            check(accepted == 72, "shard cast did not accept exactly half an ingot");
            tx.commit();
        }
        table.tick();
        finish(table, table.cooling());
        check(table.take().is(MasterForge.part(community.masterforge.tool.Material.COBALT, shard).getItem())
            && table.take().is(MasterForge.cast(shard).getItem()), "cobalt shard or reusable cast lost");

    }

    private static void checkMoltenBuckets(ServerLevel level, BlockPos pos) {
        var state = MasterForge.CASTING_TABLE.get().defaultBlockState();
        level.setBlockAndUpdate(pos, state);
        var table = (CastingEntity)level.getBlockEntity(pos);
        check(table.place(MasterForge.INGOT_CAST.get().getDefaultInstance())
            && table.canInteractWithFluidContainer(), "reusable ingot cast rejected a handheld fluid container");
        check(table.take().is(MasterForge.INGOT_CAST.get()), "reusable cast could not be removed");
        var fluid = MoltenFluids.source(Metal.IRON);
        check(table.place(Items.BUCKET.getDefaultInstance()), "empty bucket rejected from metal casting");
        try(var tx = Transaction.openRoot()) {
            check(table.fluids(Direction.UP).insert(0, FluidResource.of(fluid), 1600, tx) == 1000,
                "molten iron bucket did not reserve exactly 1000 mB");
            tx.commit();
        }
        table.tick();
        finish(table, 20);
        var packed = table.take();
        check(packed.is(fluid.getBucket()) && table.take().isEmpty(), "iron bucket recipe lost or duplicated the bucket");
        var placement = pos.west(2);
        check(((net.minecraft.world.item.BucketItem)packed.getItem()).emptyContents(null, level, placement, null, packed)
            && level.getFluidState(placement).getType() == fluid, "molten iron bucket did not place a source");
        var source = (net.minecraft.world.level.block.LiquidBlock)level.getBlockState(placement).getBlock();
        check(source.pickupBlock(null, level, placement, level.getBlockState(placement)).is(packed.getItem())
            && level.getFluidState(placement).isEmpty(), "picking up molten iron did not conserve the source");
        check(table.place(Items.BUCKET.getDefaultInstance()), "empty bucket rejected from milk casting");
        try(var tx = Transaction.openRoot()) {
            check(table.fluids(Direction.UP).insert(0, MoltenFluids.resource(Metal.MILK), 1000, tx) == 1000,
                "native milk could not be transferred");
            tx.commit();
        }
        table.tick();
        finish(table, 20);
        check(table.take().is(Items.MILK_BUCKET), "native milk casting lost its fluid identity");
        System.out.println("MOLTEN_BUCKETS_CHECK_PASSED: casting, source placement, pickup and NeoForge milk");
    }

    private static void checkBucketMold(ServerLevel level, BlockPos pos) {
        var block = MasterForge.CASTING_TABLE.get();
        var state = block.defaultBlockState();
        level.setBlockAndUpdate(pos, state);
        var table = (CastingEntity)level.getBlockEntity(pos);
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        var bucket = Items.BUCKET.getDefaultInstance();
        player.setItemInHand(hand, bucket);
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), Direction.UP, pos, false);
        check(block.useItemOn(bucket, state, level, pos, player, hand, hit).consumesAction()
            && table.displayedItem().is(Items.BUCKET), "empty bucket could not be placed as a casting mold");
        try(var tx = Transaction.openRoot()) {
            check(table.fluids(Direction.UP).insert(0, FluidResource.of(Fluids.WATER), 1200, tx) == 1000, "bucket recipe failed to cap its fluid");
            tx.commit();
        }
        table.tick();
        finish(table, 20);
        check(table.take().is(Items.WATER_BUCKET), "bucket mold did not yield a filled bucket");
        player.setItemInHand(hand, net.minecraft.world.item.ItemStack.EMPTY);
    }

    private static void checkLayers(ServerLevel level, SmelteryEntity furnace, BlockPos pos) {
        check(furnace.drainVolume(Metal.BLOOD, 20), "could not reset the furnace for sorting");
        try(var tx = Transaction.openRoot()) {
            for(var metal : java.util.List.of(Metal.GLASS, Metal.GOLD, Metal.MUD)) {
                check(furnace.liquids().insert(metal.ordinal(), MoltenFluids.resource(metal), 137, tx) == 137,
                    "could not insert liquid layer " + metal);
            }
            tx.commit();
        }
        check(furnace.layer(0) == Metal.GLASS && furnace.layer(1) == Metal.GOLD && furnace.layer(2) == Metal.MUD,
            "layers were sorted by registry order instead of arrival");
        furnace.select(Metal.MUD);
        var saved = furnace.saveWithFullMetadata(level.registryAccess());
        var resumed = (SmelteryEntity)net.minecraft.world.level.block.entity.BlockEntity.loadStatic(
            pos, furnace.getBlockState(), saved, level.registryAccess());
        resumed.setLevel(level);
        check(resumed.layer(0) == Metal.MUD && resumed.layer(1) == Metal.GLASS && resumed.layer(2) == Metal.GOLD,
            "click or reload changed the relative order of the other layers");
        check(resumed.drainVolume(Metal.MUD, 137) && resumed.selected() == Metal.GLASS,
            "furnace did not switch to the next bottom layer");
    }

    private static void finish(CastingEntity casting, int ticks) {
        for(int i = 0; i < ticks; i++) casting.tick();
    }

    private static void check(boolean expected, String error) {
        if(!expected) throw new AssertionError(error);
    }
}
