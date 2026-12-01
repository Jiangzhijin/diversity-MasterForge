package community.masterforge.building;

import community.masterforge.MasterForge;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class BrownstoneCheck {
    private BrownstoneCheck() {}

    public static void run(ServerLevel level) {
        var recipes = level.getServer().getRecipeManager();
        var empty = ItemStack.EMPTY;
        var sand = Items.SANDSTONE.getDefaultInstance();
        var red = Items.REDSTONE.getDefaultInstance();
        var roughRecipe = CraftingInput.of(3, 3, List.of(empty, sand, empty, red, sand, red, empty, sand, empty));
        var rough = recipes.getRecipeFor(RecipeType.CRAFTING, roughRecipe, level).orElseThrow().value().assemble(roughRecipe);
        check(rough.is(block("rough_brownstone").asItem()) && rough.getCount() == 3, "wrong rough brownstone recipe");
        var ingredients = new SingleRecipeInput(rough.copyWithCount(1));
        var smooth = recipes.getRecipeFor(RecipeType.SMELTING, ingredients, level).orElseThrow().value().assemble(ingredients);
        check(smooth.is(block("brownstone").asItem()), "rough brownstone did not smelt into smooth");
        var patterns = List.of("brownstone_paver", "brownstone_bricks", "fancy_brownstone_bricks", "square_brownstone_bricks",
            "triangular_brownstone_bricks", "creeper_brownstone_bricks", "small_brownstone_bricks", "brownstone_tiles", "brownstone_road", "brownstone_paver");
        var current = smooth;
        for(String pattern : patterns) {
            var input = CraftingInput.of(1, 1, List.of(current));
            current = recipes.getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow().value().assemble(input);
            check(current.is(block(pattern).asItem()), "brownstone cycle failed at " + pattern);
        }
        var bricks = new SingleRecipeInput(block("brownstone_bricks").asItem().getDefaultInstance());
        check(recipes.getRecipeFor(RecipeType.SMELTING, bricks, level).orElseThrow().value().assemble(bricks)
            .is(block("cracked_brownstone_bricks").asItem()), "wrong cracked variant");
        var shapes = new java.util.ArrayList<>(patterns.subList(0, patterns.size() - 1));
        shapes.addAll(List.of("brownstone", "rough_brownstone", "cracked_brownstone_bricks", "dried_clay", "dried_clay_brick"));
        for(String id : shapes) {
            check(block(id + "_slab") instanceof SlabBlock && block(id + "_stairs") instanceof StairBlock,
                "missing native masonry shapes for " + id);
        }

        var pos = new BlockPos(10, 158, 10);
        var road = block("brownstone_road");
        level.setBlockAndUpdate(pos, road.defaultBlockState());
        var walker = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
        walker.setDeltaMovement(new Vec3(.2, -.1, .4));
        road.stepOn(level, pos, road.defaultBlockState(), walker);
        check(walker.getDeltaMovement().distanceTo(new Vec3(.25, -.1, .5)) < .0001, "road did not apply a horizontal boost");
        level.setBlockAndUpdate(pos.above(), Blocks.WATER.defaultBlockState());
        walker.setPos(Vec3.atBottomCenterOf(pos.above()).add(0, .05, 0));
        walker.baseTick();
        check(walker.isInWater(), "the wet brownstone fixture did not submerge the entity");
        walker.setDeltaMovement(new Vec3(.2, -.1, .4));
        road.stepOn(level, pos, road.defaultBlockState(), walker);
        check(walker.getDeltaMovement().distanceTo(new Vec3(.24, -.1, .48)) < .0001, "wet road did not apply the smaller boost");
        walker.discard();
        level.removeBlock(pos.above(), false);

        var driedBrick = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "dried_brick")).getDefaultInstance();
        var mortar = CraftingInput.of(2, 2, List.of(driedBrick, driedBrick, driedBrick, driedBrick));
        check(recipes.getRecipeFor(RecipeType.CRAFTING, mortar, level).orElseThrow().value().assemble(mortar)
            .is(block("dried_clay_bricks").asItem()), "dried bricks did not give the masonry block");
        var slab = block("dried_clay_brick_slab");
        var doubleSlab = slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE);
        check(doubleSlab.is(BlockTags.SLABS) && doubleSlab.is(BlockTags.MINEABLE_WITH_PICKAXE), "slab tags missing");
        level.setBlockAndUpdate(pos, doubleSlab);
        level.destroyBlock(pos, true);
        var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1), item -> item.getItem().is(slab.asItem()));
        check(drops.stream().mapToInt(item -> item.getItem().getCount()).sum() == 2, "double dried brick slab did not drop two items");
        System.out.println("BROWNSTONE_CHECK_PASSED: input crafting, two smelts, pattern cycle, all shapes, movement multiplier and double slab drops");
    }

    private static Block block(String path) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, path));
    }

    private static void check(boolean condition, String reason) {
        if(!condition) throw new AssertionError(reason);
    }
}
