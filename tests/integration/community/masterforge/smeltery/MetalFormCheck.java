package community.masterforge.smeltery;

import community.masterforge.MasterForge;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class MetalFormCheck {
    private MetalFormCheck() {}

    private record Form(String name, Item template, Item cast, Item copperProduct, int volume) {}

    public static void run(ServerLevel level) {
        var pos = new BlockPos(8, 160, 12);
        level.setBlockAndUpdate(pos, MasterForge.CASTING_TABLE.get().defaultBlockState());
        var table = (CastingEntity)level.getBlockEntity(pos);
        var fill = level.getCapability(Capabilities.Fluid.BLOCK, pos, Direction.UP);
        var gold = MoltenFluids.resource(Metal.GOLD);
        var copper = MoltenFluids.resource(Metal.COPPER);
        var forms = List.of(new Form("nugget", Items.IRON_NUGGET, MasterForge.NUGGET_CAST.get(), Items.COPPER_NUGGET, 16),
            new Form("plate", item("iron_plate"), MasterForge.PLATE_CAST.get(), item("copper_plate"), 144),
            new Form("gear", item("iron_gear"), MasterForge.GEAR_CAST.get(), item("copper_gear"), 576));
        var iron = new SingleRecipeInput(Items.IRON_INGOT.getDefaultInstance());
        var recipes = level.getServer().getRecipeManager();
        check(recipes.getRecipeFor(RecipeType.STONECUTTING, iron, level).orElseThrow().value().assemble(iron).is(item("iron_plate")),
            "iron plate bootstrap missing");
        for(var form : forms) {
            check(table.place(form.template().getDefaultInstance()), "template refused: " + form.name());
            check(insert(fill, gold, 1000) == 144, "gold template did not cap at one ingot");
            finish(table);
            var goldCast = table.take();
            check(goldCast.is(form.cast()) && table.take().isEmpty(), "template did not create exactly one cast and consume master");
            check(table.place(goldCast), "mold refused: " + form.name());
            for(int repetition = 0; repetition < 2; repetition++) {
                check(insert(fill, copper, form.volume() - 1) == form.volume() - 1, "partial metal rejected");
                table.tick();
                check(table.cooling() == 0 && table.take().isEmpty(), "incomplete volume released the mold or product");
                check(insert(fill, copper, 999) == 1, "exact final mB was not accepted");
                finish(table);
                check(table.take().is(form.copperProduct()) && table.displayedItem().is(form.cast()), "product or reusable cast missing");
            }
            check(table.take().is(form.cast()) && table.take().isEmpty(), "cast could not be removed safely");
            var product = new SingleRecipeInput(form.copperProduct().getDefaultInstance());
            check(recipes.getRecipeFor(MasterForge.MELTING_TYPE.get(), product, level).orElseThrow().value().result().amount() == form.volume(),
                "remelting did not conserve metal volume for " + form.name());
        }
        check(table.place(Items.DIAMOND.getDefaultInstance()), "gem template refused diamond");
        check(insert(fill, gold, 1000) == 144, "gem template did not cap at one ingot");
        finish(table);
        check(table.take().is(MasterForge.GEM_CAST.get()) && table.take().isEmpty(), "gem cast did not consume the template");
        check(insert(fill, gold, 1000) == 144, "blank cast did not cap at one ingot");
        finish(table);
        check(table.take().is(MasterForge.BLANK_GOLD_CAST.get()) && table.take().isEmpty(),
            "empty table did not yield one blank gold cast");
        System.out.println("METAL_FORMS_CHECK_PASSED: gold masters, exact 16/144/576 mB, reusable molds and conserved remelting");
    }

    private static int insert(ResourceHandler<FluidResource> handler, FluidResource fluid, int amount) {
        try(var tx = Transaction.openRoot()) {
            int inserted = handler.insert(0, fluid, amount, tx);
            tx.commit();
            return inserted;
        }
    }

    private static void finish(CastingEntity table) {
        table.tick();
        check(table.cooling() > 0 && table.take().isEmpty(), "form did not start a locked casting cycle");
        int cooling = table.cooling();
        for(int tick = 0; tick < cooling; tick++) table.tick();
    }

    private static Item item(String name) {
        return BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, name));
    }

    private static void check(boolean valid, String message) {
        if(!valid) throw new AssertionError(message);
    }
}
