package community.masterforge.smeltery;

import community.masterforge.MasterForge;
import community.masterforge.parts.PartProduction;
import community.masterforge.tool.Material;
import community.masterforge.tool.ToolPartItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStackResourceHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;

public final class CastingEntity extends BlockEntity {
    static final int COOLING_TICKS = 60;
    private ItemStack mold = ItemStack.EMPTY;
    private ItemStack result = ItemStack.EMPTY;
    private int cooling;
    private int totalCooling;
    private Metal liquid;
    private FluidStack recipeFluid = FluidStack.EMPTY;
    private int targetVolume;
    private final RecipeIntake intake = new RecipeIntake();
    private final RecipeManager.CachedCheck<TableCastingRecipe.Input, TableCastingRecipe> castingRecipes =
        RecipeManager.createCheck(MasterForge.TABLE_CASTING_TYPE.get());
    private boolean stream;
    private long receivedAt;
    private final ItemStackResourceHandler moldHandler = new ItemStackResourceHandler() {
        @Override protected ItemStack getStack() { return mold; }
        @Override protected void setStack(ItemStack stack) { mold = stack; }
        @Override protected boolean isValid(ItemResource resource) {
            return !isRemoved() && result.isEmpty() && cooling == 0 && !hasPendingFluid() && accepts(resource.toStack());
        }
        @Override protected int getCapacity(ItemResource resource) { return 1; }
        @Override public int extract(int slot, ItemResource resource, int amount, TransactionContext tx) { return 0; }
        @Override protected void onRootCommit(ItemStack original) { synchronize(); }
    };
    private final ItemStackResourceHandler resultHandler = new ItemStackResourceHandler() {
        @Override protected ItemStack getStack() { return hasCooledResult() ? result : ItemStack.EMPTY; }
        @Override protected void setStack(ItemStack stack) { result = stack; }
        @Override protected boolean isValid(ItemResource resource) { return false; }
        @Override protected void onRootCommit(ItemStack original) { synchronize(); }
    };

    public ResourceHandler<ItemResource> items(Direction side) {
        return side == Direction.DOWN ? resultHandler : moldHandler;
    }

    public ResourceHandler<FluidResource> fluids(Direction side) {
        return side == Direction.DOWN ? null : intake;
    }

    private final class RecipeIntake extends FluidStacksResourceHandler {
        RecipeIntake() { super(1, 0); }

        @Override public boolean isValid(int index, FluidResource resource) {
            return !isRemoved() && result.isEmpty()
                && planFor(resource) != null;
        }

        @Override protected int getCapacity(int index, FluidResource resource) {
            var plan = planFor(resource);
            return plan == null ? 0 : plan.volume();
        }

        @Override protected void onContentsChanged(int index, FluidStack previous) {
            var fluid = getResource(0);
            var plan = planFor(fluid);
            targetVolume = plan == null ? 0 : plan.volume();
            if(level == null || previous.isEmpty() || fluid.isEmpty() || (level.getGameTime() & 3) == 0) synchronize();
            else setChanged();
        }

        void clear() { stacks.set(0, FluidStack.EMPTY); }
    }

    private TableCastingRecipe recipeFor(ItemStack stack, FluidResource fluid) {
        if(!(level instanceof ServerLevel server)) return null;
        return castingRecipes.getRecipeFor(new TableCastingRecipe.Input(stack, fluid, isBasin()), server).map(net.minecraft.world.item.crafting.RecipeHolder::value).orElse(null);
    }

    public FluidStack visibleRecipeFluid() {
        return recipeFluid.isEmpty() ? intake.getResource(0).toStack(intake.getAmountAsInt(0)) : recipeFluid;
    }

    boolean needsFluidRecovery() { return cooling == 0 && hasPendingFluid() && targetVolume == 0; }

    public boolean hasPendingFluid() { return intake.getAmountAsInt(0) > 0; }

    public boolean canInteractWithFluidContainer() {
        return hasPendingFluid() || !isBasin() && acceptsLegacyMold(mold)
            || (level != null && level.isClientSide()
                ? TableCastingRecipe.clientAccepts(mold, isBasin()) : recipeFor(mold, FluidResource.EMPTY) != null);
    }

    public boolean hasCooledResult() { return !isRemoved() && cooling == 0 && !result.isEmpty(); }

    public float fill(float partialTick) {
        if(hasPendingFluid()) return Math.min(1F, intake.getAmountAsInt(0) / (float)Math.max(1, targetVolume));
        if(!stream || level == null) return 1F;
        return Math.clamp((level.getGameTime() - receivedAt + partialTick) / 20F, 0F, 1F);
    }

    public boolean isBasin() { return getBlockState().is(MasterForge.CASTING_BASIN.get()); }
    public ItemStack displayedItem() {
        return cooling > 0 && (recipeFluid.isEmpty() || !mold.isEmpty()) || result.isEmpty() ? mold : result;
    }
    public Metal liquid() { return liquid; }
    public boolean streaming() { return stream; }

    private void synchronize() {
        setChanged();
        if(level instanceof ServerLevel server) {
            server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
            server.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    public CastingEntity(BlockPos pos, BlockState state) {
        super(MasterForge.CASTING_ENTITY.get(), pos, state);
    }

    static boolean acceptsLegacyMold(ItemStack stack) {
        return stack.getItem() instanceof CastItem || stack.getItem() instanceof ToolPartItem
            || stack.is(MasterForge.INGOT_CAST.get()) || Metal.isIngot(stack);
    }

    boolean accepts(ItemStack stack) {
        return !stack.isEmpty() && (!isBasin() && acceptsLegacyMold(stack) || recipeFor(stack, FluidResource.EMPTY) != null);
    }

    boolean place(ItemStack stack) {
        if(!mold.isEmpty() || !result.isEmpty() || hasPendingFluid()
            || !accepts(stack)) return false;
        mold = stack.copyWithCount(1);
        synchronize();
        return true;
    }

    ItemStack take() {
        if(cooling > 0 || hasPendingFluid()) return ItemStack.EMPTY;
        ItemStack taken;
        if(!result.isEmpty()) {
            taken = result;
            result = ItemStack.EMPTY;
        } else {
            taken = mold;
            mold = ItemStack.EMPTY;
        }
        synchronize();
        return taken;
    }

    private record PourPlan(int volume, int ticks, ItemStack result, boolean consume, Metal legacyMetal) {}

    private PourPlan planFor(FluidResource resource) {
        if(resource.isEmpty()) return null;
        var recipe = recipeFor(mold, resource);
        if(recipe != null) {
            return new PourPlan(recipe.fluid().amount(), recipe.ticks(),
                recipe.assemble(new TableCastingRecipe.Input(mold, resource, isBasin())), recipe.consumeMold(), null);
        }
        Metal selected = MoltenFluids.metal(resource.getFluid());
        if(selected == null || !resource.isComponentsPatchEmpty()) return null;
        if(isBasin()) {
            return !mold.isEmpty() || selected.basinVolume() == 0 ? null
                : new PourPlan(selected.basinVolume(), selected.coolingTicks(selected.basinVolume()), new ItemStack(selected.block()), false, selected);
        }
        Material material = selected.toolMaterial(level == null ? null : level.registryAccess());
        if(mold.getItem() instanceof CastItem cast) {
            var castMaterial = selected == Metal.OBSIDIAN ? Material.OBSIDIAN : material;
            return castMaterial == null ? null : standardPlan(selected, PartProduction.castingVolume(cast.kind),
                MasterForge.part(castMaterial, cast.kind), cast.disposable);
        }
        if(mold.is(MasterForge.INGOT_CAST.get())) {
            return !selected.hasIngotCast() ? null : standardPlan(selected, selected.ingotCastVolume(), new ItemStack(selected.ingot()), false);
        }
        if(mold.isEmpty() && selected == Metal.BLOOD) {
            return standardPlan(selected, 160, new ItemStack(MasterForge.BLOOD_SLIMEBALL.get()), false);
        }
        if(Metal.isIngot(mold) && selected.castMetalVolume() > 0) {
            return standardPlan(selected, selected.castMetalVolume(), new ItemStack(MasterForge.INGOT_CAST.get()), true);
        }
        if(mold.getItem() instanceof ToolPartItem part) {
            if(part.kind == ToolPartItem.Kind.ARROW_SHAFT && material != null) {
                return standardPlan(selected, PartProduction.castingVolume(ToolPartItem.Kind.BOLT_CORE),
                    MasterForge.boltCore(material, part.material), true);
            }
            if(part.kind.castable()) {
                if(selected == Metal.CLAY && community.masterforge.CommunityConfig.CLAY_CASTS.get()) {
                    return standardPlan(selected, CastItem.CLAY_VOLUME, MasterForge.clayCast(part.kind), true);
                }
                if(selected.castMetalVolume() > 0) {
                    return standardPlan(selected, selected.castMetalVolume(), MasterForge.cast(part.kind), true);
                }
            }
        }
        return null;
    }

    private static PourPlan standardPlan(Metal metal, int volume, ItemStack result, boolean consume) {
        return new PourPlan(volume, metal.coolingTicks(volume), result, consume, metal);
    }

    boolean pour(SmelteryEntity source) {
        if(!result.isEmpty() || hasPendingFluid()) return false;
        Metal selected = source.selected();
        var resource = MoltenFluids.resource(selected);
        var plan = planFor(resource);
        if(plan == null || !source.drainVolume(selected, plan.volume())) return false;
        startCasting(plan, resource, true);
        return true;
    }

    private void startCasting(PourPlan plan, FluidResource resource, boolean animatePour) {
        liquid = plan.legacyMetal();
        recipeFluid = liquid == null ? resource.toStack(plan.volume()) : FluidStack.EMPTY;
        result = plan.result();
        if(plan.consume()) mold = ItemStack.EMPTY;
        intake.clear();
        targetVolume = plan.volume();
        startCooling(plan.ticks(), animatePour);
    }

    private void startCooling(int ticks, boolean animatePour) {
        totalCooling = cooling = ticks;
        stream = animatePour;
        if(level != null) receivedAt = level.getGameTime();
        synchronize();
    }

    boolean hasResult() { return !result.isEmpty(); }

    public int cooling() { return cooling; }

    public int visibleCastingAmount() { return cooling > 0 ? targetVolume : 0; }

    void tick() {
        if (hasCooledResult() && level instanceof ServerLevel && (level.getGameTime() & 3) == 0) {
            var destination = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK,
                worldPosition.below(), Direction.UP);
            if (destination != null) {
                net.neoforged.neoforge.transfer.ResourceHandlerUtil.moveFirstStacking(
                    resultHandler, destination, resource -> true, result.getCount(), null);
            }
        }
        if(cooling == 0 && hasPendingFluid() && result.isEmpty()) {
            var resource = intake.getResource(0);
            var plan = planFor(resource);
            int stored = intake.getAmountAsInt(0);
            if(plan != null && stored == plan.volume()) {
                startCasting(plan, resource, false);
            } else {
                int reachableTarget = plan != null && stored < plan.volume() ? plan.volume() : 0;
                if(targetVolume != reachableTarget) {
                    targetVolume = reachableTarget;
                    synchronize();
                }
            }
            return;
        }
        if(cooling > 0) {
            int rate = 1;
            if (level != null) {
                for (Direction direction : Direction.Plane.HORIZONTAL) {
                    var medium = level.getBlockState(worldPosition.relative(direction));
                    if (medium.is(net.minecraft.world.level.block.Blocks.BLUE_ICE)) rate += 4;
                    else if (medium.is(net.minecraft.world.level.block.Blocks.PACKED_ICE)) rate += 2;
                }
            }
            cooling = Math.max(0, cooling - rate);
            if(cooling == 0) {
                targetVolume = 0;
                liquid = null;
                recipeFluid = FluidStack.EMPTY;
                stream = false;
                synchronize();
            } else if(stream && totalCooling - cooling >= 20) {
                stream = false;
                synchronize();
            } else setChanged();
        }
    }

    @Override public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if(level != null) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), mold);
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), result);
            mold = ItemStack.EMPTY;
            result = ItemStack.EMPTY;
        }
        super.preRemoveSideEffects(pos, state);
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.store("mold", ItemStack.OPTIONAL_CODEC, mold);
        out.store("result", ItemStack.OPTIONAL_CODEC, result);
        out.putInt("cooling", cooling);
        if(cooling > 0) out.putInt("total_cooling", totalCooling);
        if(liquid != null) out.putString("liquid", liquid.name());
        if(!recipeFluid.isEmpty()) out.store("recipe_fluid", FluidStack.CODEC, recipeFluid);
        intake.serialize(out);
        if(targetVolume > 0) out.putInt("target_volume", targetVolume);
        out.putBoolean("stream", stream);
    }

    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        mold = in.read("mold", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        result = in.read("result", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        totalCooling = Math.clamp(in.getIntOr("total_cooling", isBasin() ? COOLING_TICKS * 2 : COOLING_TICKS), 1, TableCastingRecipe.MAX_TICKS);
        cooling = result.isEmpty() ? 0 : Math.clamp(in.getIntOr("cooling", 0), 0, totalCooling);
        liquid = cooling == 0 ? null : Metal.read(in.getStringOr("liquid", ""));
        recipeFluid = cooling == 0 ? FluidStack.EMPTY : in.read("recipe_fluid", FluidStack.CODEC).orElse(FluidStack.EMPTY);
        intake.deserialize(in);
        targetVolume = Math.max(0, in.getIntOr("target_volume", intake.getAmountAsInt(0)));
        stream = (liquid != null || !recipeFluid.isEmpty()) && in.getBooleanOr("stream", false);
        if(level != null) receivedAt = level.getGameTime() - (stream ? totalCooling - cooling : 0);
    }
}
