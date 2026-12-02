package community.masterforge.smeltery;

import community.masterforge.MasterForge;
import community.masterforge.parts.PartProduction;
import community.masterforge.tool.Material;
import community.masterforge.tool.ToolPartItem.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.transfer.fluid.FluidResource;

public final class CastingCheck {
    public static void run(ServerLevel level) {
        BlockPos center = new BlockPos(0, 102, 0);
        BlockPos controller = center.north(2);
        BlockPos tank = center.north(2).west();
        BlockPos drain = center.north(2).east();
        BlockPos outlet = drain.north();
        BlockPos vessel = outlet.below();
        level.setBlockAndUpdate(controller, facing(MasterForge.SMELTERY_CONTROLLER.get(), Direction.NORTH));
        check(FurnaceStructure.find(level, controller) == null, "bare controller formed");
        for(int x = -2; x <= 2; x++) {
            for(int z = -2; z <= 2; z++) {
                if(Math.abs(x) == 2 && Math.abs(z) == 2) continue;
                boolean wall = Math.abs(x) == 2 || Math.abs(z) == 2;
                BlockPos pos = center.offset(x, wall ? 0 : -1, z);
                level.setBlockAndUpdate(pos, MasterForge.SEARED_BRICKS.get().defaultBlockState());
            }
        }
        level.setBlockAndUpdate(controller, facing(MasterForge.SMELTERY_CONTROLLER.get(), Direction.NORTH));
        level.setBlockAndUpdate(tank, facing(MasterForge.SEARED_TANK.get(), Direction.NORTH));
        level.setBlockAndUpdate(drain, facing(MasterForge.SMELTERY_DRAIN.get(), Direction.NORTH));
        var floor = center.below();
        level.setBlockAndUpdate(floor, Blocks.AIR.defaultBlockState());
        var check = FurnaceStructure.inspect(level, controller);
        check(check.problem() == FurnaceStructure.Problem.FLOOR && check.position().equals(floor), "wrong floor diagnostic");
        level.setBlockAndUpdate(floor, MasterForge.SEARED_BRICKS.get().defaultBlockState());
        level.setBlockAndUpdate(tank, MasterForge.SEARED_BRICKS.get().defaultBlockState());
        check(FurnaceStructure.inspect(level, controller).problem() == FurnaceStructure.Problem.TANK, "missing tank diagnosis");
        level.setBlockAndUpdate(tank, facing(MasterForge.SEARED_TANK.get(), Direction.NORTH));
        level.setBlockAndUpdate(controller, facing(MasterForge.SMELTERY_CONTROLLER.get(), Direction.SOUTH));
        check(FurnaceStructure.inspect(level, controller).problem() == FurnaceStructure.Problem.FACING, "reversed panel diagnosis");
        level.setBlockAndUpdate(controller, facing(MasterForge.SMELTERY_CONTROLLER.get(), Direction.NORTH));
        level.setBlockAndUpdate(tank, facing(MasterForge.SEARED_TANK.get(), Direction.EAST));
        level.setBlockAndUpdate(drain, facing(MasterForge.SMELTERY_DRAIN.get(), Direction.SOUTH));
        check(FurnaceStructure.find(level, controller) != null, "decorative port rotation blocked formation");
        check(FurnaceStructure.find(level, tank) != null && FurnaceStructure.find(level, drain) != null,
            "rotated tank or drain failed to find controller");
        check(FurnaceStructure.find(level, controller).center().equals(center.north().west()), "controller did not find interior");
        check(FurnaceStructure.find(level, drain).controller().equals(controller), "drain did not link");
        ((SmelteryEntity)level.getBlockEntity(controller)).refreshStructure(level, controller);
        var liquid = level.getCapability(Capabilities.Fluid.BLOCK, drain, Direction.NORTH);
        var moltenGold = MoltenFluids.resource(Metal.GOLD);
        check(liquid != null, "smeltery drain did not expose molten metal");
        try(var tx = Transaction.openRoot()) {
            check(liquid.insert(Metal.GOLD.ordinal(), moltenGold, 37, tx) == 37, "fractional pipe insertion failed");
            check(liquid.getAmountAsInt(Metal.GOLD.ordinal()) == 37, "tentative fractional volume");
        }
        check(liquid.getAmountAsInt(Metal.GOLD.ordinal()) == 0, "fractional transaction did not roll back");
        try(var tx = Transaction.openRoot()) {
            check(liquid.insert(Metal.GOLD.ordinal(), moltenGold, 37, tx) == 37, "fractional pipe commit failed");
            tx.commit();
        }
        var fluidFurnace = (SmelteryEntity)level.getBlockEntity(controller);
        var reloaded = (SmelteryEntity)BlockEntity.loadStatic(controller, fluidFurnace.getBlockState(),
            fluidFurnace.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
        check(reloaded.amountMb(Metal.GOLD) == 37 && reloaded.amount(Metal.GOLD) == 0, "fractional volume lost on reload");
        try(var tx = Transaction.openRoot()) {
            check(liquid.extract(Metal.GOLD.ordinal(), moltenGold, 37, tx) == 37, "fractional extraction failed");
            tx.commit();
        }
        System.out.println("MOLTEN_TRANSFER_CHECK_PASSED: drain capability, fractional volume, rollback and save");

        checkMasonry(level, center, controller);
        check(FurnaceStructure.find(level, tank).tank().equals(tank), "tank did not link");
        level.setBlockAndUpdate(outlet, facing(MasterForge.FAUCET.get(), Direction.NORTH));
        level.setBlockAndUpdate(vessel, MasterForge.CASTING_TABLE.get().defaultBlockState());
        var furnace = (SmelteryEntity) level.getBlockEntity(controller);
        var table = (CastingEntity) level.getBlockEntity(vessel);
        check(!furnace.start(Metal.GOLD), "dry furnace heated metal");
        furnace.tickStructure(level, controller);
        var storage = (SearedTankEntity) level.getBlockEntity(tank);
        tankStorage(level, storage, tank);
        fillTank(storage, FluidType.BUCKET_VOLUME);
        check(table.place(MasterForge.part(Material.WOOD, Kind.HEAD)), "sample insertion");
        check(!pour(level, outlet), "poured without metal");
        melt(furnace, Metal.GOLD, 1);
        check(storage.amount() == FluidType.BUCKET_VOLUME - SmelteryEntity.LAVA_PER_BURN, "melting did not draw tank lava");
        level.setBlockAndUpdate(center.south(2), Blocks.AIR.defaultBlockState());
        check(!pour(level, outlet), "damaged structure poured");
        level.setBlockAndUpdate(center.south(2), MasterForge.SEARED_BRICKS.get().defaultBlockState());
        level.setBlockAndUpdate(outlet, facing(MasterForge.FAUCET.get(), Direction.EAST));
        check(!pour(level, outlet), "misoriented faucet poured");
        level.setBlockAndUpdate(outlet, facing(MasterForge.FAUCET.get(), Direction.NORTH));
        check(pour(level, outlet) && table.streaming() && table.liquid() == Metal.GOLD, "gold stream");
        check(!pour(level, outlet) && table.take().isEmpty(), "cooling did not lock");
        var restored = (CastingEntity) BlockEntity.loadStatic(vessel, table.getBlockState(),
            table.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
        check(restored != null && restored.cooling() == 44 && restored.streaming(), "stream was not persisted");
        for(int i = 0; i < 20; i++) table.tick();
        check(!table.streaming() && table.liquid() == Metal.GOLD, "stream did not end before cooling");
        finish(table);
        var cast = table.take();
        check(cast.is(MasterForge.cast(Kind.HEAD).getItem()) && table.take().isEmpty(), "mold or sample result");
        check(table.place(cast), "mold placement");
        melt(furnace, Metal.IRON, 2);
        check(pour(level, outlet), "iron casting failed");
        finish(table);
        check(table.take().is(MasterForge.part(Material.IRON, Kind.HEAD).getItem()), "wrong iron part");
        check(table.take().is(cast.getItem()), "cast was consumed");
        level.setBlockAndUpdate(vessel, MasterForge.CASTING_BASIN.get().defaultBlockState());
        var basin = (CastingEntity) level.getBlockEntity(vessel);
        check(!basin.place(cast), "basin accepted cast");
        melt(furnace, Metal.GOLD, 9);
        check(furnace.selected() == Metal.GOLD, "only remaining metal was not selected");
        check(pour(level, outlet) && furnace.amount(Metal.GOLD) == 0 && basin.cooling() == 211, "basin cost or cooling");
        finish(basin);
        check(basin.take().is(Items.GOLD_BLOCK), "basin output");
        for(Direction edge : Direction.Plane.HORIZONTAL) {
            for(int offset = -1; offset <= 1; offset++) {
                var wall = center.above().relative(edge, 2).relative(edge.getClockWise(), offset);
                level.setBlockAndUpdate(wall, MasterForge.SEARED_BRICKS.get().defaultBlockState());
            }
        }
        check(FurnaceStructure.find(level, controller).height() == 2, "upper ring was not recognized");
        furnace.refreshStructure(level, controller);
        check(furnace.capacity() == 32, "upper ring did not expand capacity");
        var restoredFurnace = (SmelteryEntity) BlockEntity.loadStatic(controller, furnace.getBlockState(),
            furnace.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
        check(restoredFurnace != null && restoredFurnace.capacity() == 32, "expanded capacity was not persisted");
        check(!furnace.drain(Metal.IRON, 0), "invalid amount drained");
        melt(furnace, Metal.COPPER, 3);
        check(!furnace.alloy() && furnace.amount(Metal.COPPER) == 3, "partial alloy consumed input");
        check(furnace.canMelt(new ItemStack(MasterForge.RAW_TIN.get())), "raw tin not accepted");
        fillTank(storage, FluidType.BUCKET_VOLUME);
        melt(furnace, Metal.TIN, 1);
        check(furnace.alloy() && furnace.amountMb(Metal.BRONZE) == 8 && furnace.amountMb(Metal.TIN) == 142,
            "bronze alloy pulse did not process two exact batches within the 10 mB budget");
        completeAlloy(furnace, Metal.BRONZE, 576);
        check(furnace.amountMb(Metal.COPPER) == 0 && furnace.amountMb(Metal.TIN) == 0, "alloy ratio");
        check(!furnace.alloy(), "alloy repeated without input");
        melt(furnace, Metal.COPPER, 6);
        melt(furnace, Metal.TIN, 2);
        completeAlloy(furnace, Metal.BRONZE, 1728);
        furnace.select(Metal.BRONZE);
        var savedAlloy = (SmelteryEntity) BlockEntity.loadStatic(controller, furnace.getBlockState(),
            furnace.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
        check(savedAlloy != null && savedAlloy.selected() == Metal.BRONZE
            && savedAlloy.amount(Metal.BRONZE) == 12, "alloy did not persist");
        check(pour(level, outlet) && basin.liquid() == Metal.BRONZE
            && furnace.amount(Metal.BRONZE) == 3, "bronze basin deduction");
        finish(basin);
        check(basin.take().is(MasterForge.BRONZE_BLOCK_ITEM.get()), "bronze basin output");
        level.setBlockAndUpdate(vessel, MasterForge.CASTING_TABLE.get().defaultBlockState());
        table = (CastingEntity) level.getBlockEntity(vessel);
        check(table.place(cast) && pour(level, outlet), "bronze part casting failed");
        finish(table);
        var bronzeHead = table.take();
        check(bronzeHead.is(MasterForge.part(Material.BRONZE, Kind.HEAD).getItem())
            && furnace.amount(Metal.BRONZE) == 1, "wrong bronze part or cost");
        check(table.take().is(cast.getItem()), "bronze casting consumed reusable cast");
        fillTank(storage, FluidType.BUCKET_VOLUME);
        check(table.place(MasterForge.part(Material.STONE, Kind.LARGE_PLATE)), "large plate sample placement");
        melt(furnace, Metal.GOLD, 1);
        furnace.select(Metal.GOLD);
        check(pour(level, outlet), "could not make large plate mold");
        finish(table);
        var plateCast = table.take();
        check(plateCast.is(MasterForge.cast(Kind.LARGE_PLATE).getItem()) && table.place(plateCast), "large plate cast did not form");
        melt(furnace, Metal.IRON, 7);
        furnace.select(Metal.IRON);
        check(!pour(level, outlet) && furnace.amount(Metal.IRON) == 7, "underfilled plate consumed liquid");
        melt(furnace, Metal.IRON, 1);
        check(pour(level, outlet) && furnace.amount(Metal.IRON) == 0, "plate did not drain eight ingots");
        finish(table);
        check(table.take().is(MasterForge.part(Material.IRON, Kind.LARGE_PLATE).getItem())
            && table.take().is(plateCast.getItem()), "large plate or cast was lost");
        fillTank(storage, FluidType.BUCKET_VOLUME);
        melt(furnace, Metal.GOLD, 1);
        check(table.place(new net.minecraft.world.item.ItemStack(Items.COPPER_INGOT)), "ingot sample placement");
        furnace.select(Metal.BRONZE);
        check(!pour(level, outlet), "non-gold liquid made ingot cast");
        furnace.select(Metal.GOLD);
        check(pour(level, outlet), "gold ingot cast failed");
        finish(table);
        var ingotCast = table.take();
        check(ingotCast.is(MasterForge.INGOT_CAST.get()) && table.take().isEmpty(), "ingot cast or sample consumption");
        check(table.place(ingotCast) && pour(level, outlet), "bronze ingot casting failed");
        finish(table);
        check(table.take().is(MasterForge.BRONZE_INGOT.get()) && table.take().is(MasterForge.INGOT_CAST.get())
            && furnace.amount(Metal.BRONZE) == 0, "bronze ingot output, cost or cast reuse");
        melt(furnace, Metal.COPPER, 2);
        check(table.place(cast) && pour(level, outlet), "copper part casting failed");
        finish(table);
        var copperHead = table.take();
        check(copperHead.is(MasterForge.part(Material.COPPER, Kind.HEAD).getItem()), "wrong copper part");
        var mixedTool = new community.masterforge.tool.AssemblyRecipe().assemble(
            net.minecraft.world.item.crafting.CraftingInput.of(3, 1, java.util.List.of(
                bronzeHead, MasterForge.part(Material.WOOD, Kind.HANDLE), MasterForge.part(Material.STONE, Kind.BINDING))));
        check(!mixedTool.isEmpty() && mixedTool.get(MasterForge.COMPOSITION.get()).head() == Material.BRONZE, "bronze tool assembly");
        mixedTool.setDamageValue(50);
        var repaired = new community.masterforge.tool.RepairRecipe().assemble(
            net.minecraft.world.item.crafting.CraftingInput.of(2, 1, java.util.List.of(
                mixedTool, new net.minecraft.world.item.ItemStack(MasterForge.BRONZE_INGOT.get()))));
        check(!repaired.isEmpty() && repaired.getDamageValue() < 50, "bronze tool repair");
        automation(level, furnace, controller, table, vessel, outlet, cast, storage);
        multipleTanks(level, furnace, controller, center, storage);
        legacyFuel(level, controller, furnace);
        BlockPos big = center.offset(24, 6, 0);
        for(int x = -1; x <= 7; x++) {
            for(int z = -1; z <= 7; z++) {
                boolean edgeX = x == -1 || x == 7, edgeZ = z == -1 || z == 7;
                if(edgeX && edgeZ) continue;
                if(edgeX || edgeZ) {
                    for(int y = 0; y < 3; y++) level.setBlockAndUpdate(big.offset(x, y, z), MasterForge.SEARED_BRICKS.get().defaultBlockState());
                } else level.setBlockAndUpdate(big.offset(x, -1, z), MasterForge.SEARED_BRICKS.get().defaultBlockState());
            }
        }
        var highController = big.offset(3, 2, -1);
        var highTank = big.offset(4, 1, -1);
        level.setBlockAndUpdate(highController, facing(MasterForge.SMELTERY_CONTROLLER.get(), Direction.NORTH));
        level.setBlockAndUpdate(highTank, facing(MasterForge.SEARED_TANK.get(), Direction.NORTH));
        var bigFurnace = (SmelteryEntity) level.getBlockEntity(highController);
        bigFurnace.tickStructure(level, highController);
        check(bigFurnace.inputCount() == 147 && bigFurnace.center().equals(big), "high controller did not find 7x7 floor");
        var missingWall = big.offset(3, 0, 7);
        level.setBlockAndUpdate(missingWall, Blocks.AIR.defaultBlockState());
        var wallCheck = FurnaceStructure.inspect(level, highController);
        check(wallCheck.problem() == FurnaceStructure.Problem.WALL && wallCheck.position().equals(missingWall), "missing wall misdiagnosed as floor");
        BlockPos tall = new BlockPos(44, -32, 0);
        level.setBlockAndUpdate(tall.below(), MasterForge.SEARED_BRICKS.get().defaultBlockState());
        for(int y = 0; y < 256; y++) {
            level.setBlockAndUpdate(tall.above(y), Blocks.AIR.defaultBlockState());
            for(Direction direction : Direction.Plane.HORIZONTAL) {
                level.setBlockAndUpdate(tall.above(y).relative(direction), MasterForge.SEARED_BRICKS.get().defaultBlockState());
            }
        }
        var tallController = tall.north();
        level.setBlockAndUpdate(tallController, facing(MasterForge.SMELTERY_CONTROLLER.get(), Direction.NORTH));
        level.setBlockAndUpdate(tall.west(), facing(MasterForge.SEARED_TANK.get(), Direction.WEST));
        var tallFurnace = (SmelteryEntity) level.getBlockEntity(tallController);
        tallFurnace.tickStructure(level, tallController);
        check(tallFurnace.height() == 256 && tallFurnace.inputCount() == 256, "256-layer furnace not recognized");
        var viewer = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
        viewer.setPos(tallController.getX() + 0.5, tallController.getY(), tallController.getZ() - 0.5);
        tallFurnace.input().setItem(255, new net.minecraft.world.item.ItemStack(Items.RAW_GOLD, 3));
        var menu = new SmelteryMenu(5, viewer.getInventory(),
            net.minecraft.world.inventory.ContainerLevelAccess.create(level, tallController), tallFurnace);
        check(menu.maxPage() == 56 && menu.getSlot(31).getItem().isEmpty(), "wrong first page");
        check(menu.clickMenuButton(viewer, SmelteryMenu.PAGE_BUTTON_START + 56) && menu.getSlot(31).getItem().is(Items.RAW_GOLD), "wrong last page");
        menu.getSlot(31).remove(1);
        check(tallFurnace.input().getItem(255).getCount() == 2 && tallFurnace.input().getItem(31).isEmpty(), "page removal affected wrong slot");
        tallFurnace.input().removeItemNoUpdate(255);
        checkFuelTemperature(level, tallFurnace, tallController, (SearedTankEntity) level.getBlockEntity(tall.west()));

        fillTank((SearedTankEntity) level.getBlockEntity(tall.west()), 1000);

        MetalFormCheck.checkRoseGold(level, tallFurnace);
        checkNetherMetals(level, furnace, controller, table);
        checkFractionalAlloys(level, furnace, controller);
        System.out.println("CASTING_CHECK_PASSED: casting and alloys, 256-layer furnace, hopper and redstone automation, multi-tank fuel and legacy reserve");
    }

    private static void legacyFuel(ServerLevel level, BlockPos controller, SmelteryEntity furnace) {
        var oldTag = furnace.saveWithFullMetadata(level.registryAccess());
        oldTag.remove("legacy_lava");
        oldTag.remove("burn_ticks");
        oldTag.putInt("fuel", 5);
        var legacy = (SmelteryEntity) BlockEntity.loadStatic(controller, furnace.getBlockState(), oldTag, level.registryAccess());
        check(legacy != null && legacy.legacyLava() == 5 * SmelteryEntity.LEGACY_MELT_COST, "legacy furnace fuel load");
        legacy.setLevel(level);
        legacy.refreshStructure(level, controller);
        int lava = legacy.lavaAmount();
        check(legacy.start(Metal.GOLD), "legacy reserve would not start heating");
        legacy.tick();
        check(legacy.legacyLava() == 5 * SmelteryEntity.LEGACY_MELT_COST - SmelteryEntity.LAVA_PER_BURN
            && legacy.lavaAmount() == lava - SmelteryEntity.LAVA_PER_BURN, "legacy reserve was not used before storage");
    }

    private static void checkMasonry(ServerLevel level, BlockPos center, BlockPos controller) {
        var tiles = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("masterforge", "seared_tiles"));
        var slab = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("masterforge", "seared_tile_slab"));
        var stairs = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("masterforge", "seared_tile_stairs"));
        var floor = center.below();
        var wall = center.south(2);
        level.setBlockAndUpdate(floor, tiles.defaultBlockState());
        level.setBlockAndUpdate(wall, tiles.defaultBlockState());
        check(FurnaceStructure.find(level, controller) != null, "masonry did not form floor and wall");
        level.setBlockAndUpdate(wall, slab.defaultBlockState());
        check(FurnaceStructure.inspect(level, controller).problem() == FurnaceStructure.Problem.WALL,
            "half slab incorrectly sealed the furnace");
        level.setBlockAndUpdate(wall, stairs.defaultBlockState());
        check(FurnaceStructure.inspect(level, controller).problem() == FurnaceStructure.Problem.WALL,
            "stairs incorrectly sealed the furnace");
        level.setBlockAndUpdate(wall, MasterForge.SEARED_GLASS.get().defaultBlockState());
        check(FurnaceStructure.find(level, controller) != null, "seared glass is not a valid furnace wall");
        level.setBlockAndUpdate(floor, MasterForge.SEARED_GLASS.get().defaultBlockState());
        check(FurnaceStructure.inspect(level, controller).problem() == FurnaceStructure.Problem.FLOOR,
            "seared glass incorrectly accepted as furnace floor");
        level.setBlockAndUpdate(floor, tiles.defaultBlockState());

        var glassRecipeKey = ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath("masterforge", "seared_glass"));
        var glassRecipe = (net.minecraft.world.item.crafting.CraftingRecipe)
            level.getServer().getRecipeManager().byKey(glassRecipeKey).orElseThrow().value();
        var brick = MasterForge.SEARED_BRICK.get().getDefaultInstance();
        var empty = ItemStack.EMPTY;
        var glassInput = net.minecraft.world.item.crafting.CraftingInput.of(3, 3, java.util.List.of(
            empty, brick, empty, brick, Items.GLASS.getDefaultInstance(), brick, empty, brick, empty));
        check(glassRecipe.matches(glassInput, level) && glassRecipe.assemble(glassInput).is(MasterForge.SEARED_GLASS_ITEM.get()),
            "seared glass cross recipe");
        var glass = MasterForge.SEARED_GLASS.get();
        var separate = wall.south(4);
        level.setBlockAndUpdate(separate, glass.defaultBlockState());
        level.setBlockAndUpdate(separate.east(), glass.defaultBlockState());
        glass.randomTick(level.getBlockState(separate.east()), level, separate.east(), level.getRandom());
        check(level.getBlockState(separate).getValue(BlockStateProperties.EAST)
            && level.getBlockState(separate.east()).getValue(BlockStateProperties.WEST), "glass did not connect in both directions");
        level.setBlockAndUpdate(separate.east(), Blocks.AIR.defaultBlockState());
        check(!level.getBlockState(separate).getValue(BlockStateProperties.EAST), "glass did not restore edge on removal");
        System.out.println("SEARED_GLASS_CHECK_PASSED: recipe, wall and floor rules, glass placement and neighbor removal");

        var slabRecipeKey = ResourceKey.create(Registries.RECIPE,
            Identifier.fromNamespaceAndPath("masterforge", "seared_tile_slab"));
        var slabRecipe = (net.minecraft.world.item.crafting.CraftingRecipe)
            level.getServer().getRecipeManager().byKey(slabRecipeKey).orElseThrow().value();
        var tile = tiles.asItem().getDefaultInstance();
        var input = net.minecraft.world.item.crafting.CraftingInput.of(3, 1, java.util.List.of(tile, tile, tile));
        var result = slabRecipe.assemble(input);
        check(slabRecipe.matches(input, level) && result.is(slab.asItem()) && result.getCount() == 6, "tile slab recipe");
        var slabState = slab.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE,
            net.minecraft.world.level.block.state.properties.SlabType.DOUBLE);
        var drops = Block.getDrops(slabState, level, wall, null, null, new ItemStack(Items.IRON_PICKAXE));
        check(drops.size() == 1 && drops.getFirst().is(slab.asItem()) && drops.getFirst().getCount() == 2,
            "double slab did not drop both halves");
        System.out.println("SEARED_MASONRY_CHECK_PASSED: mixed floor and walls, partial blocks rejected, native crafting and double slab drops");
    }

    private static void checkFractionalAlloys(ServerLevel level, SmelteryEntity furnace, BlockPos controller) {
        for(var material : Metal.values()) {
            int stored = furnace.amountMb(material);
            if(stored > 0) check(furnace.drainVolume(material, stored), "could not clear alloy input " + material);
        }
        var fuel = (SearedTankEntity)level.getBlockEntity(furnace.tank());
        fillTank(fuel, FluidType.BUCKET_VOLUME);
        furnace.input().setItem(0, new ItemStack(Items.ROTTEN_FLESH));
        furnace.tickStructure(level, controller);
        check(furnace.input().getItem(0).isEmpty(), "flesh did not start melting");
        var restored = (SmelteryEntity)BlockEntity.loadStatic(controller, furnace.getBlockState(),
            furnace.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
        for(int tick = 0; tick < SmelteryEntity.TICKS_PER_INGOT; tick++) {
            restored.tick();
            furnace.tick();
        }
        check(furnace.amountMb(Metal.BLOOD) == 40 && restored.amountMb(Metal.BLOOD) == 40,
            "fractional melting did not survive save and reload");
        var roundTrip = (SmelteryEntity)BlockEntity.loadStatic(controller, furnace.getBlockState(),
            furnace.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
        check(roundTrip.amountMb(Metal.BLOOD) == 40, "native fluid stack did not round-trip");

        insertLiquid(furnace, Metal.IRON, 144);
        insertLiquid(furnace, Metal.CLAY, 71);
        check(!furnace.alloy() && furnace.amountMb(Metal.CLAY) == 71 && furnace.amountMb(Metal.BLOOD) == 40,
            "incomplete three-fluid recipe consumed input");
        insertLiquid(furnace, Metal.CLAY, 1);
        check(furnace.alloy() && furnace.amountMb(Metal.PIGIRON) == 144 && furnace.totalMb() == 144,
            "pig iron did not consume exact fractional inputs");
        var table = new CastingEntity(controller.above(), MasterForge.CASTING_TABLE.get().defaultBlockState());
        furnace.select(Metal.PIGIRON);
        check(table.place(MasterForge.cast(Kind.BINDING)) && table.pour(furnace), "pig iron binding did not cast");
        finish(table);
        check(table.take().is(MasterForge.part(Material.PIGIRON, Kind.BINDING).getItem()), "wrong pig iron casting output");

        insertLiquid(furnace, Metal.IRON, 144);
        insertLiquid(furnace, Metal.PURPLE_SLIME, 250);
        insertLiquid(furnace, Metal.SEARED_STONE, 288);
        check(furnace.alloy() && furnace.amountMb(Metal.KNIGHTSLIME) == 72, "first knightslime batch lost half an ingot");
        check(furnace.alloy() && furnace.totalMb() == 144, "two knightslime batches produced the wrong volume");
        furnace.select(Metal.KNIGHTSLIME);
        check(table.pour(furnace), "knightslime binding did not cast");
        finish(table);
        check(table.take().is(MasterForge.part(Material.KNIGHTSLIME, Kind.BINDING).getItem()), "wrong knightslime casting output");
        insertLiquid(furnace, Metal.ALUMINUM, 432);
        insertLiquid(furnace, Metal.COPPER, 144);
        completeAlloy(furnace, Metal.ALUBRASS, 576);
        furnace.select(Metal.ALUBRASS);
        check(table.take().is(MasterForge.cast(Kind.BINDING).getItem())
            && table.place(Items.IRON_INGOT.getDefaultInstance()) && table.pour(furnace)
            && furnace.amountMb(Metal.ALUBRASS) == 432, "aluminum brass did not form a cast at 144 mB");
        check(furnace.drainVolume(Metal.ALUBRASS, 432), "could not clear aluminum brass fixture");
        System.out.println("FRACTIONAL_ALLOYS_CHECK_PASSED: item melting, native fluid save, exact three-input recipes and casting");
        var custom = ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath("validation", "melt_leather"));
        if(level.getServer().getRecipeManager().byKey(custom).isPresent()) {
            var input = new ItemStack(Items.LEATHER);
            check(furnace.canMelt(input), "datapack-tag item failed the normal intake path");
            furnace.input().setItem(0, input);
            furnace.tickStructure(level, controller);
            for(int tick = 0; tick < SmelteryEntity.TICKS_PER_INGOT; tick++) furnace.tick();
            check(furnace.amountMb(Metal.BLOOD) == 73, "data-only melting recipe did not produce 73 mB");
            insertLiquid(furnace, Metal.PURPLE_SLIME, 73);
            insertLiquid(furnace, Metal.CLAY, 1);
            check(furnace.alloy() && furnace.amountMb(Metal.PIGIRON) == 3 && furnace.totalMb() == 3,
                "data-only tag alloy did not consume exact mB");
            check(furnace.drainVolume(Metal.PIGIRON, 3), "could not clear addon alloy fixture");
            System.out.println("FOUNDRY_DATAPACK_CHECK_PASSED: item and fluid tags work without a code change for the new recipes");
        }
    }

    private static void insertLiquid(SmelteryEntity furnace, Metal metal, int volume) {
        try(var transaction = Transaction.openRoot()) {
            check(furnace.liquids().insert(metal.ordinal(), MoltenFluids.resource(metal), volume, transaction) == volume,
                "failed to fill " + metal);
            transaction.commit();
        }
    }

    private static void checkNetherMetals(ServerLevel level, SmelteryEntity furnace, BlockPos controller,
                                         CastingEntity table) {
        var nether = level.getServer().getLevel(net.minecraft.world.level.Level.NETHER);
        check(nether != null, "Nether did not load");
        boolean cobalt = false;
        boolean ardite = false;
        for(int cx = 2; cx < 5 && !(cobalt && ardite); cx++) {
            for(int cz = 2; cz < 5 && !(cobalt && ardite); cz++) {
                var chunk = nether.getChunk(cx, cz);
                var pos = new BlockPos.MutableBlockPos();
                for(int y = 0; y < 128 && !(cobalt && ardite); y++) {
                    for(int x = 0; x < 16; x++) for(int z = 0; z < 16; z++) {
                        var state = chunk.getBlockState(pos.set((cx << 4) + x, y, (cz << 4) + z));
                        cobalt |= state.is(MasterForge.COBALT_ORE.get());
                        ardite |= state.is(MasterForge.ARDITE_ORE.get());
                    }
                }
            }
        }
        check(cobalt && ardite, "Nether ore generation did not produce both ores");
        var cobaltState = MasterForge.COBALT_ORE.get().defaultBlockState();
        check(!new ItemStack(Items.DIAMOND_PICKAXE).isCorrectToolForDrops(cobaltState)
            && new ItemStack(Items.NETHERITE_PICKAXE).isCorrectToolForDrops(cobaltState), "Nether ore harvest tier");
        var netherTool = MasterForge.createTool(new community.masterforge.tool.ToolComposition(Material.COBALT, Material.ARDITE, Material.MANYULLYN),
            community.masterforge.tool.ToolType.PICKAXE);
        check(netherTool.getDestroySpeed(Blocks.STONE.defaultBlockState()) >= 12F
            && netherTool.isCorrectToolForDrops(cobaltState), "Nether alloy stats");
        for(var metal : Metal.values()) {
            int count = furnace.amount(metal);
            if(count > 0) furnace.drain(metal, count);
        }
        var tankPos = controller.west();
        level.setBlockAndUpdate(tankPos, facing(MasterForge.SEARED_TANK.get(), Direction.NORTH));
        var activeTank = (SearedTankEntity)level.getBlockEntity(tankPos);
        fillTank(activeTank, FluidType.BUCKET_VOLUME);
        furnace.refreshStructure(level, controller);
        var cobaltOre = new ItemStack(MasterForge.COBALT_ORE_ITEM.get());
        var melting = level.getServer().getRecipeManager().recipeMap().byType(MasterForge.MELTING_TYPE.get());
        check(melting.stream().anyMatch(recipe -> recipe.value().accepts(cobaltOre)
            && recipe.value().result().amount() == 288), "cobalt charge value");
        var toolPart = MasterForge.part(Material.COBALT, Kind.HAMMER_HEAD);
        check(melting.stream().anyMatch(recipe -> recipe.value().accepts(toolPart)
            && recipe.value().result().amount() == PartProduction.castingVolume(Kind.HAMMER_HEAD)),
            "recycling a cobalt part did not preserve its casting volume");
        var cobaltBlock = MasterForge.COBALT_BLOCK_ITEM.get().getDefaultInstance();
        check(melting.stream().anyMatch(recipe -> recipe.value().accepts(cobaltBlock)
            && recipe.value().result().amount() == 1296), "storage block melt value");
        furnace.input().setItem(0, cobaltOre);
        furnace.tickStructure(level, controller);
        check(furnace.input().getItem(0).is(MasterForge.COBALT_ORE_ITEM.get())
            && activeTank.amount() == FluidType.BUCKET_VOLUME, "cobalt ore accepted insufficient lava heat");
        try (var tx = Transaction.openRoot()) {
            check(activeTank.fluids().extract(0, FluidResource.of(Fluids.LAVA), 1000, tx) == 1000, "could not remove lava");
            check(activeTank.fluids().insert(0, MoltenFluids.resource(Metal.BLAZING_BLOOD), 4000, tx) == 4000,
                "could not supply blazing blood");
            tx.commit();
        }
        furnace.input().setItem(1, Items.GOLD_INGOT.getDefaultInstance());
        furnace.tickStructure(level, controller);
        check(furnace.input().getItem(0).isEmpty() && furnace.progress(0) > 0,
            "ore did not enter the active melting slot");
        furnace.input().setItem(0, Items.IRON_INGOT.getDefaultInstance());
        check(furnace.displayedInput(0).is(MasterForge.COBALT_ORE_ITEM.get()),
            "a different queued item replaced the active melting preview");
        furnace.input().removeItemNoUpdate(0);
        check(furnace.progress(0) == 3840 && furnace.progress(1) == 372
            && furnace.displayedInput(1).is(Items.GOLD_INGOT), "original heating times for parallel cobalt and gold");
        furnace.tick();
        check(activeTank.amount() == 4000 - SmelteryEntity.LAVA_PER_BURN,
            "parallel charges did not share the available compatible fuel");
        var savedOre = furnace.saveWithFullMetadata(level.registryAccess());
        var resumedOre = (SmelteryEntity)BlockEntity.loadStatic(controller, furnace.getBlockState(),
            savedOre, level.registryAccess());
        resumedOre.setLevel(level);
        resumedOre.refreshStructure(level, controller);
        var inlet = resumedOre.liquids();
        check(resumedOre.progress(0) == 3839
            && resumedOre.progress(1) == 371, "parallel progress lost on reload");
        int available = resumedOre.capacityMb() - 3 * MoltenFluids.INGOT;
        try(var tx = Transaction.openRoot()) {
            int accepted = inlet.insert(Metal.GOLD.ordinal(), MoltenFluids.resource(Metal.GOLD), resumedOre.capacityMb(), tx);
            check(accepted == available, "pipe insertion must reserve room for already heating ore");
        }
        check(resumedOre.totalMb() == 0, "aborted pipe insertion left a partial volume");
        for(int tick = 0; tick < 3839; tick++) {
            furnace.tick();
            resumedOre.tick();
        }
        check(furnace.amount(Metal.COBALT) == 2 && resumedOre.amount(Metal.COBALT) == 2
            && resumedOre.input().getItem(0).isEmpty() && furnace.amount(Metal.GOLD) == 1
            && resumedOre.amount(Metal.GOLD) == 1, "parallel charges changed after controller reload");

        var tightCapacity = savedOre.copy();
        tightCapacity.remove("liquids");
        tightCapacity.remove("heating");
        tightCapacity.putString("pending", Metal.COBALT.name());
        tightCapacity.putInt("heating_slot", 0);
        tightCapacity.putInt("progress", SmelteryEntity.TICKS_PER_INGOT);
        tightCapacity.putInt("pending_volume", 2 * MoltenFluids.INGOT);
        tightCapacity.putInt(Metal.GOLD.id(), furnace.capacityMb() / MoltenFluids.INGOT - 1);
        var constrained = (SmelteryEntity)BlockEntity.loadStatic(controller, furnace.getBlockState(),
            tightCapacity, level.registryAccess());
        constrained.setLevel(level);
        for(int tick = 0; tick < SmelteryEntity.TICKS_PER_INGOT; tick++) constrained.tick();
        check(constrained.amount(Metal.COBALT) == 0, "pending ore exceeded the shared capacity");
        check(constrained.drain(Metal.GOLD, 1), "could not drain space for pending ore");
        for(int tick = 0; tick < SmelteryEntity.TICKS_PER_INGOT; tick++) constrained.tick();
        check(constrained.amount(Metal.COBALT) == 2
            && constrained.totalMb() == constrained.capacityMb(), "pending ore did not resume when space became available");

        check(furnace.drain(Metal.GOLD, 1), "could not drain the second parallel product");
        check(furnace.drain(Metal.COBALT, 1) && !furnace.alloy(), "alloy formed without ardite");
        melt(furnace, Metal.ARDITE, 1);
        check(furnace.alloy() && furnace.amountMb(Metal.MANYULLYN) == 10, "Manyullyn first pulse must produce 10 mB");
        completeAlloy(furnace, Metal.MANYULLYN, 144);
        check(furnace.amountMb(Metal.COBALT) == 0 && furnace.amountMb(Metal.ARDITE) == 0,
            "Manyullyn must consume one of each input");
        var actualTable = new CastingEntity(table.getBlockPos(), MasterForge.CASTING_TABLE.get().defaultBlockState());
        check(actualTable.place(MasterForge.cast(Kind.ARROW_HEAD)) && !actualTable.pour(furnace),
            "not enough Manyullyn for arrowhead");
        melt(furnace, Metal.COBALT, 1);
        melt(furnace, Metal.ARDITE, 1);
        completeAlloy(furnace, Metal.MANYULLYN, 288);
        check(actualTable.pour(furnace), "Manyullyn arrowhead casting");
        finish(actualTable);
        check(actualTable.take().is(MasterForge.part(Material.MANYULLYN, Kind.ARROW_HEAD).getItem()), "wrong Manyullyn part");
        melt(furnace, Metal.COBALT, 2);
        check(actualTable.take().is(MasterForge.cast(Kind.ARROW_HEAD).getItem()), "cast not reusable");
        check(actualTable.place(MasterForge.part(Material.END_ROD, Kind.ARROW_SHAFT)) && actualTable.pour(furnace), "bolt core casting");
        finish(actualTable);
        var core = actualTable.take();
        check(core.is(MasterForge.part(Material.COBALT, Kind.BOLT_CORE).getItem())
            && core.get(MasterForge.BOLT_SHAFT.get()) == Material.END_ROD && actualTable.take().isEmpty(),
            "bolt core lost cast or shaft material");
        System.out.println("NETHER_METALS_CHECK_PASSED: generated ores, harvest level, charge persistence, common capacity, alloy ratio and casting");
    }

    private static void multipleTanks(ServerLevel level, SmelteryEntity furnace, BlockPos controller, BlockPos center,
                                      SearedTankEntity storage) {
        var gaugePos = center.south(2);
        var windowPos = center.east(2);
        level.setBlockAndUpdate(gaugePos, MasterForge.SEARED_GAUGE.get().defaultBlockState());
        level.setBlockAndUpdate(windowPos, MasterForge.SEARED_WINDOW.get().defaultBlockState());
        var gauge = (SearedTankEntity) level.getBlockEntity(gaugePos);
        var window = (SearedTankEntity) level.getBlockEntity(windowPos);
        var lava = FluidResource.of(Fluids.LAVA);
        try(var tx = Transaction.openRoot()) {
            int remaining = storage.amount();
            check(storage.fluids().extract(0, lava, remaining, tx) == remaining, "could not empty first fuel tank");
            tx.commit();
        }
        fillTank(window, SmelteryEntity.LAVA_PER_BURN - 1);
        fillTank(gauge, FluidType.BUCKET_VOLUME);
        furnace.refreshStructure(level, controller);
        check(FurnaceStructure.find(level, gaugePos).controller().equals(controller)
            && FurnaceStructure.find(level, windowPos).controller().equals(controller), "tank variant did not link");
        check(furnace.lavaCapacity() == 3 * SearedTankEntity.CAPACITY
            && furnace.lavaAmount() == FluidType.BUCKET_VOLUME + SmelteryEntity.LAVA_PER_BURN - 1,
            "furnace did not aggregate tank availability");
        var probe = withoutBurn(level, furnace, controller);
        melt(probe, Metal.GOLD, 1);
        check(storage.amount() == 0 && window.amount() == SmelteryEntity.LAVA_PER_BURN - 1
            && gauge.amount() == FluidType.BUCKET_VOLUME - SmelteryEntity.LAVA_PER_BURN,
            "furnace did not skip empty or insufficient tanks");
        level.setBlockAndUpdate(gaugePos, MasterForge.SEARED_BRICKS.get().defaultBlockState());
        furnace.refreshStructure(level, controller);
        check(furnace.lavaCapacity() == 2 * SearedTankEntity.CAPACITY
            && !withoutBurn(level, furnace, controller).start(Metal.GOLD), "removed fuel tank could still fuel the furnace");
    }

    private static SmelteryEntity withoutBurn(ServerLevel level, SmelteryEntity furnace, BlockPos pos) {
        var tag = furnace.saveWithFullMetadata(level.registryAccess());
        tag.putInt("burn_ticks", 0);
        var probe = (SmelteryEntity)BlockEntity.loadStatic(pos, furnace.getBlockState(), tag, level.registryAccess());
        probe.setLevel(level);
        probe.refreshStructure(level, pos);
        return probe;
    }

    private static void tankStorage(ServerLevel level, SearedTankEntity tank, BlockPos pos) {
        var fluids = level.getCapability(Capabilities.Fluid.BLOCK, pos, Direction.UP);
        var lava = FluidResource.of(Fluids.LAVA);
        try(var tx = Transaction.openRoot()) {
            check(fluids.insert(0, FluidResource.of(Fluids.WATER), 1000, tx) == 0, "fuel tank accepted water");
            check(fluids.insert(0, lava, 1000, tx) == 1000, "fuel tank rejected lava");
        }
        check(tank.amount() == 0, "aborted lava transfer persisted");
        fillTank(tank, SearedTankEntity.CAPACITY);
        try(var tx = Transaction.openRoot()) {
            check(fluids.insert(0, lava, 1, tx) == 0, "fuel tank capacity exceeded");
            check(fluids.extract(0, lava, 1000, tx) == 1000, "fuel tank lava could not be extracted");
        }
        check(tank.amount() == SearedTankEntity.CAPACITY && comparator(level, pos) == 15, "full tank comparator or rollback");
        var restored = (SearedTankEntity) BlockEntity.loadStatic(pos, tank.getBlockState(),
            tank.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
        check(restored != null && restored.amount() == tank.amount(), "fuel tank save/load");
        var drop = Block.getDrops(tank.getBlockState(), level, pos, tank).getFirst();
        check(drop.getOrDefault(MasterForge.STORED_LAVA.get(), 0) == tank.amount(), "tank drop lost its lava");
        var placed = new SearedTankEntity(pos, tank.getBlockState());
        placed.applyComponentsFromItemStack(drop);
        check(placed.amount() == tank.amount(), "tank item did not restore lava on placement");
        try(var tx = Transaction.openRoot()) {
            check(fluids.extract(0, lava, SearedTankEntity.CAPACITY, tx) == SearedTankEntity.CAPACITY, "fuel tank drain");
            tx.commit();
        }
        check(tank.amount() == 0 && comparator(level, pos) == 0, "drained tank comparator");
    }

    private static void fillTank(SearedTankEntity tank, int target) {
        int amount = target - tank.amount();
        if(amount <= 0) return;
        try(var tx = Transaction.openRoot()) {
            check(tank.fluids().insert(0, FluidResource.of(Fluids.LAVA), amount, tx) == amount, "could not fill fuel tank");
            tx.commit();
        }
    }

    private static void automation(ServerLevel level, SmelteryEntity furnace, BlockPos controller,
                                   CastingEntity table, BlockPos vessel, BlockPos outlet, ItemStack cast, SearedTankEntity storage) {
        check(table.take().is(cast.getItem()), "automation fixture had no cast to recover");
        var intake = level.getCapability(Capabilities.Item.BLOCK, controller, Direction.UP);
        var iron = ItemResource.of(Items.RAW_IRON);
        try(var tx = Transaction.openRoot()) {
            check(intake.insert(0, iron, 1, tx) == 1, "controller capability rejected metal");
        }
        check(furnace.input().getItem(0).isEmpty(), "aborted controller transfer retained item");
        var feeder = hopper(level, controller.above(), Direction.DOWN);
        feeder.setItem(0, new ItemStack(Items.STICK));
        feeder.setItem(1, new ItemStack(Items.RAW_IRON, 2));
        tickHopper(level, feeder);
        check(feeder.getItem(0).is(Items.STICK) && feeder.getItem(1).getCount() == 1
            && furnace.input().getItem(0).is(Items.RAW_IRON), "hopper intake filter or transfer");
        try(var tx = Transaction.openRoot()) {
            check(intake.extract(0, iron, 1, tx) == 0, "hopper extracted smelting input");
        }
        furnace.input().removeItemNoUpdate(0);

        var moldFeeder = hopper(level, vessel.west(), Direction.EAST);
        moldFeeder.setItem(0, cast.copy());
        tickHopper(level, moldFeeder);
        check(moldFeeder.isEmpty() && table.displayedItem().is(cast.getItem()), "hopper did not insert mold");
        var funnel = hopper(level, vessel.below(), Direction.DOWN);
        tickHopper(level, funnel);
        check(funnel.isEmpty(), "hopper extracted reusable mold");
        melt(furnace, Metal.IRON, 3);
        fillTank(storage, FluidType.BUCKET_VOLUME);
        melt(furnace, Metal.IRON, 1);
        furnace.select(Metal.IRON);
        var power = outlet.east();
        level.setBlockAndUpdate(power, Blocks.REDSTONE_BLOCK.defaultBlockState());
        check(level.getBlockState(outlet).getValue(BlockStateProperties.POWERED), "faucet did not detect redstone power");
        runFaucetTicks(level, outlet);
        check(table.cooling() == 108 && furnace.amount(Metal.IRON) == 2, "redstone did not start exactly one pour");
        tickHopper(level, funnel);
        check(funnel.isEmpty() && comparator(level, vessel) == 0, "hot result was exposed");
        finish(table);
        check(comparator(level, vessel) == 15, "comparator did not detect cooled result");
        try(var tx = Transaction.openRoot()) {
            var output = level.getCapability(Capabilities.Item.BLOCK, vessel, Direction.DOWN);
            check(output.extract(0, output.getResource(0), 1, tx) == 1, "output transfer could not be simulated");
        }
        check(comparator(level, vessel) == 15, "aborted extraction lost casting");
        tickHopper(level, funnel);
        check(funnel.getItem(0).is(MasterForge.part(Material.IRON, Kind.HEAD).getItem())
            && table.displayedItem().is(cast.getItem()) && comparator(level, vessel) == 0, "hopper took wrong result");
        level.neighborChanged(outlet, Blocks.REDSTONE_BLOCK, null);
        check(!level.getBlockTicks().hasScheduledTick(outlet, MasterForge.FAUCET.get()), "held signal retriggered");
        level.setBlockAndUpdate(power, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(power, Blocks.REDSTONE_BLOCK.defaultBlockState());
        runFaucetTicks(level, outlet);
        check(table.cooling() == 108 && furnace.amount(Metal.IRON) == 0, "second rising edge did not rearm");
        finish(table);
        tickHopper(level, funnel);
        check(funnel.getItem(0).getCount() == 2, "second cooled product was not collected");
        level.setBlockAndUpdate(vessel, MasterForge.CASTING_BASIN.get().defaultBlockState());
        var basin = (CastingEntity) level.getBlockEntity(vessel);
        melt(furnace, Metal.GOLD, 9);
        furnace.select(Metal.GOLD);
        level.setBlockAndUpdate(power, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(power, Blocks.REDSTONE_BLOCK.defaultBlockState());
        runFaucetTicks(level, outlet);
        check(basin.cooling() == 211 && comparator(level, vessel) == 0, "basin edge or hot comparator");
        finish(basin);
        tickHopper(level, funnel);
        check(funnel.getItem(1).is(Items.GOLD_BLOCK) && comparator(level, vessel) == 0, "cooled basin block was not collected");

    }

    private static void checkFuelTemperature(ServerLevel level, SmelteryEntity furnace, BlockPos controller,
                                             SearedTankEntity storage) {
        var lava = FluidResource.of(Fluids.LAVA);
        var hot = MoltenFluids.resource(Metal.BLAZING_BLOOD);
        fillTank(storage, 1000);
        furnace.input().setItem(0, new ItemStack(Items.AMETHYST_SHARD));
        furnace.tickStructure(level, controller);
        check(storage.amount() == 1000 && furnace.input().getItem(0).is(Items.AMETHYST_SHARD),
            "insufficient heat consumed fuel or removed the input");
        furnace.input().setItem(1, new ItemStack(Items.BLAZE_ROD));
        for (int tick = 0; tick < 3000 && furnace.amountMb(Metal.BLAZING_BLOOD) == 0; tick++) {
            furnace.tickStructure(level, controller);
        }
        check(furnace.amountMb(Metal.BLAZING_BLOOD) == 250, "lava did not melt a blaze rod into blazing blood");
        try (var tx = Transaction.openRoot()) {
            int coldFuel = storage.amount();
            check(storage.fluids().extract(0, lava, coldFuel, tx) == coldFuel, "could not remove cold fuel");
            check(storage.fluids().insert(0, hot, 1000, tx) == 1000, "tagged hot fuel was rejected");
            tx.commit();
        }
        furnace.tickStructure(level, controller);
        furnace.tickStructure(level, controller);
        check(furnace.input().getItem(0).isEmpty() && storage.amount() < 1000,
            "compatible fuel did not start the hot charge");
        for (int tick = 0; tick < 6000 && furnace.amountMb(Metal.IRON) == 0; tick++) {
            furnace.tickStructure(level, controller);
        }
        check(furnace.drain(Metal.IRON, 1), "hot fuel did not finish the charge");
        try (var tx = Transaction.openRoot()) {
            if (storage.amount() > 0) storage.fluids().extract(0, hot, storage.amount(), tx);
            tx.commit();
        }
    }

    private static void runFaucetTicks(ServerLevel level, BlockPos outlet) {
        var faucet = (FaucetEntity) level.getBlockEntity(outlet);
        check(faucet != null, "missing faucet entity");
        faucet.tick(level);
        var casting = (CastingEntity)level.getBlockEntity(outlet.below());
        check(faucet != null && !faucet.visibleFluid().isEmpty() && casting.hasPendingFluid()
            && casting.visibleRecipeFluid().getAmount() == FaucetEntity.FLOW_PER_TICK, "redstone did not initiate a single flow step");
        for(int tick = 0; tick < 300 && !faucet.visibleFluid().isEmpty(); tick++) {
            if(casting.cooling() == 0) casting.tick();
            faucet.tick(level);
        }
        check(faucet.visibleFluid().isEmpty() && casting.cooling() > 0,
            "casting did not stop its faucet when full");
    }

    private static int comparator(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getAnalogOutputSignal(level, pos, Direction.NORTH);
    }

    private static HopperBlockEntity hopper(ServerLevel level, BlockPos pos, Direction facing) {
        level.setBlockAndUpdate(pos, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, facing));
        return (HopperBlockEntity) level.getBlockEntity(pos);
    }

    private static void tickHopper(ServerLevel level, HopperBlockEntity hopper) {
        hopper.setCooldown(0);
        HopperBlockEntity.pushItemsTick(level, hopper.getBlockPos(), hopper.getBlockState(), hopper);
    }

    private static boolean pour(ServerLevel level, BlockPos outlet) {
        return FoundryPortBlock.pour(level, outlet, level.getBlockState(outlet));
    }

    private static net.minecraft.world.level.block.state.BlockState facing(Block block, Direction facing) {
        return block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
    }

    private static void finish(CastingEntity casting) {
        int remaining = casting.cooling();
        for(int tick = 0; tick < remaining; tick++) casting.tick();
    }

    private static void completeAlloy(SmelteryEntity furnace, Metal metal, int expected) {
        int pulses = 0;
        while(furnace.amountMb(metal) < expected && pulses++ < 250 && furnace.alloy()) {}
        check(furnace.amountMb(metal) == expected, "wrong alloy amount for " + metal + ": " + furnace.amountMb(metal));
    }

    private static void melt(SmelteryEntity furnace, Metal metal, int count) {
        for(int i = 0; i < count; i++) {
            check(furnace.start(metal), "could not start melting");
            for(int tick = 0; tick < SmelteryEntity.TICKS_PER_INGOT; tick++) furnace.tick();
        }
    }

    private static void check(boolean valid, String message) {
        if(!valid) throw new AssertionError(message);
    }
}
