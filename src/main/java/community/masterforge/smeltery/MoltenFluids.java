package community.masterforge.smeltery;

import community.masterforge.MasterForge;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.transfer.fluid.FluidResource;

public final class MoltenFluids {
    public static final int INGOT = 144;
    private static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, MasterForge.MOD_ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, MasterForge.MOD_ID);
    private static final Map<Metal, Supplier<Fluid>> SOURCES = new EnumMap<>(Metal.class);
    private static final Map<Metal, Supplier<Fluid>> FLOWS = new EnumMap<>(Metal.class);

    private static final Map<Metal, Supplier<? extends LiquidBlock>> BLOCKS = new EnumMap<>(Metal.class);
    private static final Map<Metal, Supplier<BucketItem>> BUCKETS = new EnumMap<>(Metal.class);

    static {
        for(var metal : Metal.values()) {
            if(metal == Metal.WATER || metal == Metal.LAVA || metal == Metal.MILK) continue;
            String id = "molten_" + metal.id();
            var type = TYPES.register(id, () -> isIslandSlime(metal)
                ? new IslandSlimeFluidType(fluidType(metal)) : new FluidType(fluidType(metal)));
            SOURCES.put(metal, FLUIDS.register(id, () -> new BaseFlowingFluid.Source(properties(metal, type))));
            FLOWS.put(metal, FLUIDS.register("flowing_" + id, () -> new BaseFlowingFluid.Flowing(properties(metal, type))));
        }
    }

    private MoltenFluids() {}

    public static boolean isIslandSlime(Metal material) {
        return material == Metal.BLUE_SLIME || material == Metal.PURPLE_SLIME;
    }

    private static final class IslandSlimeFluidType extends FluidType {
        private IslandSlimeFluidType(Properties properties) {
            super(properties);
        }

        @Override
        public boolean move(LivingEntity entity, Vec3 input, double gravity) {
            // 自定义液体需要显式执行游泳移动，否则不会进入原版水或岩浆的移动分支。
            boolean falling = entity.getDeltaMovement().y <= 0.0;
            double oldY = entity.getY();
            float speed = 0.02F * (float) entity.getAttributeValue(NeoForgeMod.SWIM_SPEED);
            entity.moveRelative(speed, input);
            entity.move(MoverType.SELF, entity.getDeltaMovement());

            Vec3 motion = entity.getDeltaMovement().multiply(0.8, 0.8, 0.8);
            motion = entity.getFluidFallingAdjustedMovement(gravity, falling, motion);
            // 池边有足够空间时抬升实体，使其能越过一格高的池壁。
            if (entity.horizontalCollision && entity.isFree(motion.x, motion.y + 0.6 - entity.getY() + oldY, motion.z)) {
                motion = motion.with(net.minecraft.core.Direction.Axis.Y, 0.3);
            }
            entity.setDeltaMovement(motion);
            return true;
        }
    }

    private static FluidType.Properties fluidType(Metal material) {
        var properties = FluidType.Properties.create().canConvertToSource(false);
        if(isIslandSlime(material)) {
            int viscosity = material == Metal.BLUE_SLIME ? 1500 : 1600;
            return properties.temperature(material.temperature()).viscosity(viscosity).density(viscosity)
                .motionScale(.01D).canSwim(true).canDrown(true)
                .sound(net.neoforged.neoforge.common.SoundActions.BUCKET_FILL, net.minecraft.sounds.SoundEvents.BUCKET_FILL)
                .sound(net.neoforged.neoforge.common.SoundActions.BUCKET_EMPTY, net.minecraft.sounds.SoundEvents.BUCKET_EMPTY);
        }
        return properties.temperature(material.temperature()).viscosity(6000).density(3000).lightLevel(material == Metal.BLOOD ? 0 : 8)
            .sound(net.neoforged.neoforge.common.SoundActions.BUCKET_FILL, net.minecraft.sounds.SoundEvents.BUCKET_FILL_LAVA)
            .sound(net.neoforged.neoforge.common.SoundActions.BUCKET_EMPTY, net.minecraft.sounds.SoundEvents.BUCKET_EMPTY_LAVA);
    }

    private static BaseFlowingFluid.Properties properties(Metal metal, Supplier<FluidType> type) {
        var properties = new BaseFlowingFluid.Properties(type, SOURCES.get(metal), FLOWS.get(metal));
        return switch(metal) {
            case BLUE_SLIME -> properties.block(MasterForge.BLUE_SLIME_LIQUID).bucket(MasterForge.BLUE_SLIME_BUCKET).tickRate(12);
            case PURPLE_SLIME -> properties.block(MasterForge.PURPLE_SLIME_LIQUID).bucket(MasterForge.PURPLE_SLIME_BUCKET).tickRate(14);
            default -> properties.block(BLOCKS.get(metal)).bucket(BUCKETS.get(metal)).tickRate(30);
        };
    }

    // TEXTURE_REWORK[masterforge:molten_iron_bucket]: refine the fill and metal rim.
    // TEXTURE_REWORK[masterforge:molten_gold_bucket]: refine the fill and metal rim.
    // TEXTURE_REWORK[masterforge:molten_copper_bucket]: refine the fill and metal rim.
    // TEXTURE_REWORK[masterforge:molten_tin_bucket]: refine the fill and metal rim.
    // TEXTURE_REWORK[masterforge:molten_bronze_bucket]: refine the fill and metal rim.
    // TEXTURE_REWORK[masterforge:molten_cobalt_bucket]: refine the fill and metal rim.
    // TEXTURE_REWORK[masterforge:molten_ardite_bucket]: refine the fill and metal rim.
    // TEXTURE_REWORK[masterforge:molten_manyullyn_bucket]: refine the fill and metal rim.
    // TEXTURE_REWORK[masterforge:molten_pigiron_bucket]: refine the fill and metal rim.
    // TEXTURE_REWORK[masterforge:molten_knightslime_bucket]: refine the fill and metal rim.
    // TEXTURE_REWORK[masterforge:molten_blood_bucket]: refine the fill and metal rim.
    // TEXTURE_REWORK[masterforge:molten_clay_bucket]: refine the fill and metal rim.
    // TEXTURE_REWORK[masterforge:molten_seared_stone_bucket]: refine the fill and metal rim.
    // TEXTURE_REWORK[masterforge:molten_aluminum_bucket]: refine the fill and metal rim.
    // TEXTURE_REWORK[masterforge:molten_alubrass_bucket]: refine the fill and metal rim.
    // TEXTURE_REWORK[masterforge:molten_obsidian_bucket]: refine the fill and metal rim.
    // TEXTURE_REWORK[masterforge:molten_emerald_bucket]: refine the fill and metal rim.
    // TEXTURE_REWORK[masterforge:molten_glass_bucket]: refine the fill and metal rim.
    // TEXTURE_REWORK[masterforge:molten_mud_bucket]: refine the fill and metal rim.
    public static void registerContainers(DeferredRegister.Blocks blocks, DeferredRegister.Items items) {
        for(Metal metal : SOURCES.keySet()) {
            if(isIslandSlime(metal)) continue;
            String id = "molten_" + metal.id();
            BLOCKS.put(metal, blocks.registerBlock(id, properties ->
                new MoltenFluidBlock((FlowingFluid)source(metal), properties, metal != Metal.BLOOD),
                properties -> properties.replaceable().noCollision().strength(100F).noLootTable().liquid()
                    .lightLevel(state -> metal == Metal.BLOOD ? 0 : 8)
                    .pushReaction(PushReaction.POPPED).sound(SoundType.EMPTY)));
            BUCKETS.put(metal, items.registerItem(id + "_bucket",
                properties -> new BucketItem(source(metal), properties.stacksTo(1).craftRemainder(Items.BUCKET))));
        }
    }

    public static java.util.stream.Stream<BucketItem> buckets() {
        return BUCKETS.values().stream().map(Supplier::get);
    }

    public static void register(IEventBus bus) {
        MasterForge.registerWithLegacyAliases(TYPES, bus);
        MasterForge.registerWithLegacyAliases(FLUIDS, bus);
    }

    public static Fluid source(Metal metal) {
        return switch(metal) {
            case WATER -> Fluids.WATER;
            case LAVA -> Fluids.LAVA;
            case MILK -> NeoForgeMod.MILK.get();
            default -> SOURCES.get(metal).get();
        };
    }

    public static Fluid flowing(Metal metal) {
        return switch(metal) {
            case WATER -> Fluids.FLOWING_WATER;
            case LAVA -> Fluids.FLOWING_LAVA;
            case MILK -> NeoForgeMod.FLOWING_MILK.get();
            default -> FLOWS.get(metal).get();
        };
    }
    public static FluidResource resource(Metal metal) { return FluidResource.of(source(metal)); }

    public static Metal metal(Fluid fluid) {
        if(fluid == Fluids.WATER) return Metal.WATER;
        if(fluid == Fluids.LAVA) return Metal.LAVA;
        if(fluid == NeoForgeMod.MILK.get()) return Metal.MILK;
        for(var entry : SOURCES.entrySet()) if(entry.getValue().get() == fluid) return entry.getKey();
        return null;
    }
}
