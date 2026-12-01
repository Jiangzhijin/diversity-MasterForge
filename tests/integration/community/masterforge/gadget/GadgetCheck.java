package community.masterforge.gadget;

import community.masterforge.MasterForge;
import community.masterforge.tool.ModifierGlowBlock;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

public final class GadgetCheck {
    private GadgetCheck() {}

    public static void run(ServerLevel level, Player player) {
        var recipes = level.getServer().getRecipeManager();
        for(var color : List.of("green", "blue", "purple", "blood", "magma")) {
            var gel = BuiltInRegistries.ITEM.getValue(id("congealed_" + color + "_slime")).getDefaultInstance();
            var input = new net.minecraft.world.item.crafting.SingleRecipeInput(gel);
            var result = recipes.getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMELTING, input, level)
                .orElseThrow().value().assemble(input);
            check(result.is(BuiltInRegistries.ITEM.getValue(id("slime_channel_" + color))) && result.getCount() == 3,
                "wrong channel smelting result for " + color);
        }
        for(var kind : List.of("slime_sling", "slime_boots")) {
            for(var variant : List.of("green", "blue", "purple", "magma", "blood")) {
                check(recipes.byKey(ResourceKey.create(Registries.RECIPE, id(kind + "_" + variant))).isPresent(),
                    "missing " + kind + " recipe for " + variant);
            }
        }
        for(var recipe : List.of("congealed_blood_slime", "congealed_green_slime", "punji_sticks", "glowball",
                "stone_stick", "stone_torch", "stone_ladder")) {
            check(recipes.byKey(ResourceKey.create(Registries.RECIPE, id(recipe))).isPresent(), "missing " + recipe);
        }

        player.setItemSlot(EquipmentSlot.FEET, BuiltInRegistries.ITEM.getValue(id("slime_boots_green")).getDefaultInstance());
        player.setShiftKeyDown(true);
        var fall = new LivingFallEvent(player, 10D, 1F);
        SlimeGadgets.protectLanding(fall);
        check(Math.abs(fall.getDamageMultiplier() - .2F) < .001F, "sneaking did not reduce damage to one fifth");
        player.setShiftKeyDown(false);
        player.setItemSlot(EquipmentSlot.FEET, net.minecraft.world.item.ItemStack.EMPTY);

        var point = new BlockPos(12, 150, 12);
        var spikes = MasterForge.PUNJI_BLOCK.get();
        for(var side : Direction.values()) {
            var support = point.relative(side);
            var state = spikes.defaultBlockState().setValue(BlockStateProperties.FACING, side);
            check(!state.canSurvive(level, point), "punji survived without " + side + " support");
            level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
            check(state.canSurvive(level, point), "punji rejected " + side + " support");
            level.setBlockAndUpdate(point, state);
            level.removeBlock(support, false);
            check(level.getBlockState(point).isAir(), "punji did not fall off " + side + " support");
        }
        level.setBlockAndUpdate(point.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(point, spikes.defaultBlockState());
        var zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
        var contact = Vec3.atBottomCenterOf(point);
        zombie.setPos(contact);
        float before = zombie.getHealth();
        zombie.applyEffectsFromBlocks(contact, contact);
        check(zombie.getHealth() <= before - 2F && zombie.hasEffect(MobEffects.SLOWNESS), "real mob touching punji was not hurt and slowed");
        zombie.discard();

        var wall = point.offset(-5, 0, 5);
        var light = wall.east();
        level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(light.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(light, Blocks.SHORT_GRASS.defaultBlockState());
        Consumer<BlockEvent.EntityPlaceEvent> protection = event -> {
            if(event.getPos().equals(light)) event.setCanceled(true);
        };
        NeoForge.EVENT_BUS.addListener(protection);
        try {
            check(!ModifierGlowBlock.place(level, light, Direction.WEST, player)
                && level.getBlockState(light).is(Blocks.SHORT_GRASS), "cancelled glow placement did not restore prior state");
        } finally {
            NeoForge.EVENT_BUS.unregister(protection);
        }
        level.removeBlock(light, false);
        var glowball = MasterForge.GLOWBALL.get();
        var stack = glowball.getDefaultInstance();
        stack.setCount(2);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.setPos(wall.getX() + 4.5, wall.getY() - .9, wall.getZ() + .5);
        player.setYRot(90);
        player.setXRot(0);
        check(glowball.use(level, player, InteractionHand.MAIN_HAND).consumesAction() && stack.getCount() == 1,
            "glowball right click did not consume one item");
        var projectile = level.getEntitiesOfClass(Glowball.class, new AABB(player.blockPosition()).inflate(5), shot -> true).getFirst();
        for(int tick = 0; tick < 12 && projectile.isAlive(); tick++) projectile.tick();
        var placed = level.getBlockState(light);
        check(!projectile.isAlive() && placed.is(MasterForge.MODIFIER_GLOW.get())
            && placed.getValue(BlockStateProperties.FACING) == Direction.WEST && placed.getLightEmission() == 14,
            "flying glowball did not attach light to the struck wall");
        level.removeBlock(wall, false);
        check(level.getBlockState(light).isAir(), "glow remained after support broke");
        level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        var dispenserPos = wall.east(4);
        var dispenserState = Blocks.DISPENSER.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST);
        level.setBlockAndUpdate(dispenserPos, dispenserState);
        var dispenser = (net.minecraft.world.level.block.entity.DispenserBlockEntity)level.getBlockEntity(dispenserPos);
        dispenser.setItem(0, glowball.getDefaultInstance());
        dispenserState.tick(level, dispenserPos, level.getRandom());
        var dispensed = level.getEntitiesOfClass(Glowball.class, new AABB(dispenserPos).inflate(5), shot -> true).getFirst();
        for(int tick = 0; tick < 12 && dispensed.isAlive(); tick++) dispensed.tick();
        check(dispenser.getItem(0).isEmpty() && level.getBlockState(light).is(MasterForge.MODIFIER_GLOW.get()),
            "native dispenser did not consume and launch the glowball");
        var stairSupport = point.offset(-9, 0, 0);
        level.setBlockAndUpdate(stairSupport, Blocks.STONE.defaultBlockState());
        var ladder = MasterForge.STONE_LADDER.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        check(ladder.is(net.minecraft.tags.BlockTags.CLIMBABLE) && ladder.canSurvive(level, stairSupport.north()),
            "stone ladder does not use native climb and wall support rules");
        var standing = MasterForge.STONE_TORCH.get().defaultBlockState();
        var mounted = MasterForge.WALL_STONE_TORCH.get().defaultBlockState()
            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        check(standing.canSurvive(level, stairSupport.above()) && mounted.canSurvive(level, stairSupport.north())
            && standing.getLightEmission() == 14 && mounted.getLightEmission() == 14
            && mounted.getBlock().getLootTable().equals(standing.getBlock().getLootTable()), "stone torch attachment, light or shared drops failed");
        player.setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        System.out.println("GADGET_CHECK_PASSED: recipes, crouching, six-face spikes, mob contact, hand and dispenser light, placement rollback and stone utilities");
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, path);
    }

    private static void check(boolean condition, String message) {
        if(!condition) throw new AssertionError(message);
    }
}
