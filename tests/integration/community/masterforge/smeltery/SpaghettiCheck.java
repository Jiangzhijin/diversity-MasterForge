package community.masterforge.smeltery;

import community.masterforge.MasterForge;
import community.masterforge.gadget.MomsSpaghetti;
import community.masterforge.station.ToolStationMenu;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class SpaghettiCheck {
    private SpaghettiCheck() {}

    public static void run(ServerLevel level, Player player) {
        var pos = new BlockPos(9, 160, 9);
        var block = MasterForge.CASTING_TABLE.get();
        var state = block.defaultBlockState();
        level.setBlockAndUpdate(pos, state);
        var table = (CastingEntity)level.getBlockEntity(pos);
        var wheat = Items.WHEAT.getDefaultInstance();
        var crafting = CraftingInput.of(3, 2, List.of(ItemStack.EMPTY, wheat, ItemStack.EMPTY, wheat, Items.EGG.getDefaultInstance(), wheat));
        var recipes = level.getServer().getRecipeManager();
        var raw = recipes.getRecipeFor(RecipeType.CRAFTING, crafting, level).orElseThrow().value().assemble(crafting);
        check(raw.is(MasterForge.HARD_SPAGHETTI.get()), "uncooked pasta missing from the crafting path");
        var hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, .5, 0), Direction.UP, pos, false);
        var hand = InteractionHand.MAIN_HAND;
        player.setItemInHand(hand, raw);
        check(block.useItemOn(raw, state, level, pos, player, hand, hit).consumesAction()
            && table.displayedItem().is(MasterForge.HARD_SPAGHETTI.get()), "actual casting block input rejected uncooked pasta");
        var inlet = level.getCapability(Capabilities.Fluid.BLOCK, pos, Direction.UP);
        var water = FluidResource.of(Fluids.WATER);
        var lava = FluidResource.of(Fluids.LAVA);
        try(var tx = Transaction.openRoot()) {
            check(inlet.insert(0, water, 137, tx) == 137 && inlet.insert(0, lava, 1000, tx) == 0, "fluid filter failed");
        }
        check(!table.hasPendingFluid(), "rollback left fluid in casting table");
        for(int bucket = 0; bucket < 2; bucket++) {
            var filled = Items.WATER_BUCKET.getDefaultInstance();
            player.setItemInHand(hand, filled);
            check(block.useItemOn(filled, state, level, pos, player, hand, hit).consumesAction()
                && player.getMainHandItem().is(Items.BUCKET), "native bucket was not emptied into casting table");
        }
        check(inlet.getAmountAsInt(0) == 2000 && table.take().isEmpty(), "partial progress was lost or leaked ingredient");
        table = reload(level, pos, state, table);
        inlet = level.getCapability(Capabilities.Fluid.BLOCK, pos, Direction.UP);
        check(inlet.getAmountAsInt(0) == 2000, "partial water did not survive save");
        try(var tx = Transaction.openRoot()) {
            check(inlet.insert(0, water, 2000, tx) == 1000, "recipe did not cap water at 3000 mB");
            tx.commit();
        }
        table.tick();
        check(!table.hasPendingFluid() && table.cooling() == 18000 && !table.hasCooledResult()
            && table.visibleRecipeFluid().getAmount() == 3000, "full cast did not start exactly-once timed processing");
        for(int step = 0; step < 100; step++) table.tick();
        table = reload(level, pos, state, table);
        check(table.cooling() == 17900 && table.take().isEmpty(), "long casting timer was truncated on reload");
        for(int step = 0; step < 17900; step++) table.tick();
        var wet = table.take();
        check(wet.is(MasterForge.WET_SPAGHETTI.get()) && table.take().isEmpty(), "completed cast was unavailable or was duplicated");
        var dryingInput = new SingleRecipeInput(wet);
        var drying = recipes.getRecipeFor(MasterForge.DRYING_TYPE.get(), dryingInput, level).orElseThrow().value();
        check(drying.ticks() == 18000, "wet pasta drying duration changed");
        var cold = drying.assemble(dryingInput);
        var heating = new SingleRecipeInput(cold);
        var meal = recipes.getRecipeFor(RecipeType.SMELTING, heating, level).orElseThrow().value().assemble(heating);
        check(meal.is(MasterForge.MOMS_SPAGHETTI.get()), "cold pasta could not be cooked");

        meal.setDamageValue(10);
        var station = new ToolStationMenu(88, player.getInventory(), ContainerLevelAccess.NULL, false);
        station.getSlot(0).set(meal);
        station.getSlot(1).set(wheat.copyWithCount(2));
        station.getSlot(2).set(Items.BEETROOT_SOUP.getDefaultInstance());
        station.getSlot(3).set(Items.COOKED_BEEF.getDefaultInstance());
        station.clicked(station.inputCount(), 0, ContainerInput.PICKUP, player);
        var served = station.getCarried();
        check(served.is(MasterForge.MOMS_SPAGHETTI.get()) && served.getDamageValue() == 9
            && served.get(MasterForge.SPAGHETTI_TOPPINGS.get()) == 3 && station.getSlot(1).getItem().getCount() == 1,
            "tool station did not consume one wheat and apply both toppings");
        int previousFood = player.getFoodData().getFoodLevel();
        player.getFoodData().setFoodLevel(9);
        ((MomsSpaghetti)served.getItem()).finishUsingItem(served, level, player);
        check(player.getFoodData().getFoodLevel() == 12 && served.getDamageValue() == 10, "seasoned meal did not restore food and consume a portion");
        player.getFoodData().setFoodLevel(previousFood);
        player.setItemInHand(hand, ItemStack.EMPTY);
        System.out.println("SPAGHETTI_CHECK_PASSED: real bucket clicks, 137 mB rollback, exact 3000 mB, active save, food chain and tool station toppings");
    }

    private static CastingEntity reload(ServerLevel level, BlockPos pos, net.minecraft.world.level.block.state.BlockState state, CastingEntity previous) {
        var tag = previous.saveWithoutMetadata(level.registryAccess());
        level.removeBlockEntity(pos);
        var result = new CastingEntity(pos, state);
        result.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        level.setBlockEntity(result);
        return result;
    }

    private static void check(boolean valid, String reason) {
        if(!valid) throw new AssertionError(reason);
    }
}
