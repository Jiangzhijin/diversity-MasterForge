package community.masterforge.smeltery;

import community.masterforge.MasterForge;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class SmelteryEntity extends BlockEntity {
    static final int CAPACITY = 16;
    private static final int MAX_FLUID = 4 * ((CAPACITY * FurnaceStructure.MAX_WIDTH * FurnaceStructure.MAX_WIDTH * FurnaceStructure.MAX_HEIGHT + 8) / 9) * MoltenFluids.INGOT;
    static final int TICKS_PER_INGOT = Melting.STANDARD_TICKS;
    static final int LAVA_PER_BURN = 50;
    static final int TICKS_PER_BURN = 400;
    static final int LEGACY_MELT_COST = 62;
    private static final ResourceKey<DamageType> MELTING_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE,
        Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "smeltery"));
    private RecipeMap lastAlloys;
    private List<net.minecraft.world.item.crafting.RecipeHolder<Alloy>> orderedAlloys = List.of();
    private static final int ALLOY_VOLUME_PER_PULSE = 10;
    private boolean needsAlloyCheck = true;
    private final RecipeManager.CachedCheck<SingleRecipeInput, Melting> meltingRecipes = RecipeManager.createCheck(MasterForge.MELTING_TYPE.get());
    private final FoundryDrainLinks drainLinks = new FoundryDrainLinks();
    private final Intake input = new Intake();
    private final ResourceHandler<ItemResource> itemIntake = new WorldlyContainerWrapper(input, Direction.UP);

    public ResourceHandler<ItemResource> items() { return itemIntake; }

    private final class Intake extends SimpleContainer implements WorldlyContainer {
        private static final int[] NO_SLOTS = {};
        private int[] exposed = NO_SLOTS;
        private final BitSet occupied = new BitSet(SmelteryMenu.MAX_INPUT);

        Intake() { super(SmelteryMenu.MAX_INPUT); }

        @Override public void setItem(int slot, ItemStack stack, boolean insideTransaction) {
            super.setItem(slot, stack, insideTransaction);
            occupied.set(slot, !getItem(slot).isEmpty());
        }

        @Override public ItemStack removeItem(int slot, int count) {
            ItemStack removed = super.removeItem(slot, count);
            if(getItem(slot).isEmpty()) occupied.clear(slot);
            return removed;
        }

        @Override public ItemStack removeItemNoUpdate(int slot) {
            ItemStack removed = super.removeItemNoUpdate(slot);
            occupied.clear(slot);
            return removed;
        }

        @Override public void clearContent() {
            super.clearContent();
            occupied.clear();
        }

        @Override public int[] getSlotsForFace(Direction side) {
            if(center == null || isRemoved()) return NO_SLOTS;
            int count = inputCount();
            if(exposed.length != count) exposed = java.util.stream.IntStream.range(0, count).toArray();
            return exposed;
        }

        @Override public boolean canPlaceItem(int slot, ItemStack stack) {
            return !isRemoved() && center != null && slot < inputCount() && !heating.containsKey(slot) && canMelt(stack);
        }

        @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
            return canPlaceItem(slot, stack);
        }

        @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }

        @Override public void setChanged() {
            super.setChanged();
            SmelteryEntity.this.setChanged();
        }
    }
    private static final Metal[] MATERIALS = Metal.values();
    private final LiquidTransfer liquidTransfer = new LiquidTransfer();
    private final List<Metal> liquidOrder = new ArrayList<>();

    public ResourceHandler<FluidResource> liquids() { return liquidTransfer; }

    private final class LiquidTransfer extends FluidStacksResourceHandler {
        LiquidTransfer() { super(MATERIALS.length, 0); }

        @Override protected int getCapacity(int index, FluidResource resource) {
            return getAmountAsInt(index) + transferSpace();
        }

        @Override public long getCapacityAsLong(int index, FluidResource resource) {
            return isValid(index, resource) ? getCapacity(index, resource) : 0;
        }

        @Override public boolean isValid(int index, FluidResource resource) {
            return !isRemoved() && center != null && (resource.isEmpty() || MoltenFluids.resource(MATERIALS[index]).equals(resource));
        }

        @Override public int extract(int index, FluidResource resource, int volume, TransactionContext transaction) {
            return isValid(index, resource) ? super.extract(index, resource, volume, transaction) : 0;
        }

        void restore(Metal metal, int volume) {
            stacks.set(metal.ordinal(), volume == 0 ? FluidStack.EMPTY : MoltenFluids.resource(metal).toStack(volume));
            updateLayer(metal);
        }

        @Override protected void onContentsChanged(int index, FluidStack previous) {
            updateLayer(MATERIALS[index]);
            synchronize();
        }
    }
    private int legacyLava;
    private int burnTicks;
    private int hotBurnTicks;
    private int height = 1, width = 3, depth = 3;
    private final TreeMap<Integer, Charge> heating = new TreeMap<>();
    private long reservedVolume;

    private static final class Charge {
        private static final Codec<Metal> METAL = net.minecraft.util.StringRepresentable.fromEnum(Metal::values);
        private static final Codec<Charge> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(-1, SmelteryMenu.MAX_INPUT - 1).fieldOf("slot").forGetter(charge -> charge.slot),
            METAL.fieldOf("metal").forGetter(charge -> charge.metal),
            Codec.intRange(1, CAPACITY * SmelteryMenu.MAX_INPUT * MoltenFluids.INGOT)
                .fieldOf("volume").forGetter(charge -> charge.volume),
            ItemStack.OPTIONAL_CODEC.fieldOf("input").forGetter(charge -> charge.input),
            Melting.TICKS.fieldOf("remaining").forGetter(charge -> charge.remaining),
            Melting.TICKS.optionalFieldOf("ticks", TICKS_PER_INGOT).forGetter(charge -> charge.ticks),
            Codec.BOOL.optionalFieldOf("prepaid", true).forGetter(charge -> charge.prepaid),
            Codec.intRange(0, Melting.BLAZING_BLOOD_TEMPERATURE).optionalFieldOf("temperature", 0).forGetter(charge -> charge.temperature)
        ).apply(instance, Charge::new));
        private static final Codec<List<Charge>> LIST_CODEC = CODEC.listOf();

        private final int slot;
        private final Metal metal;
        private final int volume;
        private final ItemStack input;
        private final int ticks;
        private final boolean prepaid;
        private final int temperature;
        private int remaining;

        Charge(int slot, Metal metal, int volume, ItemStack input, int remaining, int ticks, boolean prepaid, int temperature) {
            this.temperature = temperature;
            this.prepaid = prepaid;
            this.slot = slot;
            this.metal = metal;
            this.volume = volume;
            this.input = input;
            this.ticks = ticks;
            this.remaining = Math.min(remaining, ticks);
        }
    }

    private void addCharge(Charge charge) {
        if(heating.putIfAbsent(charge.slot, charge) == null) reservedVolume += charge.volume;
    }

    private BlockPos center;
    private BlockPos tank;
    private java.util.List<BlockPos> tanks = java.util.List.of();
    private long nextStructureCheck;
    private long nextEntityCheck;
    private FurnaceStructure.Check structureCheck;

    public FurnaceStructure.Check structureCheck() { return structureCheck; }

    public SmelteryEntity(BlockPos pos, BlockState state) {
        super(MasterForge.SMELTERY_ENTITY.get(), pos, state);
    }

    boolean start(Metal metal) {
        if(!heating.isEmpty() || availableFuelTemperature() == 0 || !start(-1, metal, MoltenFluids.INGOT, metal.ingot().getDefaultInstance(), TICKS_PER_INGOT, 0)) return false;
        setChanged();
        return true;
    }

    private boolean start(int slot, Metal metal, int volume, ItemStack stack, int ticks, int temperature) {
        if(volume <= 0 || volume > transferSpace()) return false;
        addCharge(new Charge(slot, metal, volume, stack.copyWithCount(1), ticks, ticks, false, temperature));
        return true;
    }

    void tickStructure(net.minecraft.world.level.Level world, BlockPos pos) {
        long time = world.getGameTime();
        if(time >= nextStructureCheck || (center != null && !FurnaceStructure.chunksLoaded(world, center, width, depth))) {
            nextStructureCheck = time + (width * depth > 49 ? 40 : 10);
            refreshStructure(world, pos);
        }
        if(center == null) return;
        if(world instanceof ServerLevel server && time >= nextEntityCheck) {
            nextEntityCheck = time + 20;
            processInterior(server);
        }
        tick();
        if((time & 3) == 0) alloy();
        if (transferSpace() == 0 || input.occupied.isEmpty()) return;
        int availableHeat = availableFuelTemperature();
        if (availableHeat == 0) return;
        for(int slot = input.occupied.nextSetBit(0), count = inputCount();
                slot >= 0 && slot < count; slot = input.occupied.nextSetBit(slot + 1)) {
            if(heating.containsKey(slot)) continue;
            ItemStack stack = input.getItem(slot);
            var recipe = meltingRecipe(stack);
            if(recipe == null) continue;
            var result = recipe.result();
            var metal = MoltenFluids.metal(result.fluid().value());
            int volume = result.amount();
            if(metal != null && availableHeat >= recipe.temperature() && start(slot, metal, volume, stack, recipe.heatingTicks(), recipe.temperature())) {
                input.removeItem(slot, 1);
                if(transferSpace() == 0) break;
            }
        }
    }

    private void processInterior(ServerLevel server) {
        var chamber = new AABB(center.getX(), center.getY(), center.getZ(),
            center.getX() + width, center.getY() + height, center.getZ() + depth);
        int slot = 0;
        for(ItemEntity drop : server.getEntitiesOfClass(ItemEntity.class, chamber, ItemEntity::isAlive)) {
            ItemStack stack = drop.getItem();
            if(!canMelt(stack)) continue;
            stack = stack.copy();
            while(!stack.isEmpty() && slot < inputCount()) {
                if(input.getItem(slot).isEmpty() && !heating.containsKey(slot)) {
                    input.setItem(slot, stack.copyWithCount(1));
                    stack.shrink(1);
                }
                slot++;
            }
            if(stack.isEmpty()) drop.discard();
            else drop.setItem(stack);
            if(slot == inputCount()) break;
        }
        if(totalMb() == 0) return;
        var type = server.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(MELTING_DAMAGE);
        var damage = new DamageSource(type);
        boolean changed = false;
        for(LivingEntity entity : server.getEntitiesOfClass(LivingEntity.class, chamber, LivingEntity::isAlive)) {
            Metal fluid;
            int volume;
            if(entity.getType() == EntityTypes.IRON_GOLEM) {
                fluid = Metal.IRON;
                volume = 18;
            } else if(entity.getType() == EntityTypes.SNOW_GOLEM) {
                fluid = Metal.WATER;
                volume = 100;
            } else if(entity instanceof net.minecraft.world.entity.npc.villager.Villager
                || entity instanceof net.minecraft.world.entity.monster.illager.AbstractIllager) {
                fluid = Metal.EMERALD;
                volume = 6;
            } else {
                fluid = Metal.BLOOD;
                volume = 20;
            }
            if(!entity.hurtServer(server, damage, 2F)) continue;
            int accepted = Math.min(volume, transferSpace());
            if(accepted > 0) {
                liquidTransfer.restore(fluid, amountMb(fluid) + accepted);
                changed = true;
            }
        }
        if(changed) synchronize();
    }

    int progress(int slot) {
        Charge charge = heating.get(slot);
        return charge == null ? 0 : charge.remaining;
    }

    int remainingPercent(int slot) {
        Charge charge = heating.get(slot);
        return charge == null ? 0 : Math.ceilDiv(100 * charge.remaining, charge.ticks);
    }

    ItemStack displayedInput(int slot) {
        Charge charge = heating.get(slot);
        return charge == null ? input.getItem(slot) : charge.input;
    }

    ItemStack takeInput(int slot, int amount) {
        if(amount <= 0) return ItemStack.EMPTY;
        Charge charge = heating.remove(slot);
        if(charge == null) return input.removeItem(slot, amount);
        reservedVolume -= charge.volume;
        setChanged();
        return charge.input;
    }

    private Melting meltingRecipe(ItemStack stack) {
        if(stack.isEmpty() || !(level instanceof ServerLevel server)) return null;
        var packedMaterial = stack.get(MasterForge.PACK_PART_MATERIAL.get());
        if (packedMaterial != null && packedMaterial.id.equals(MasterForge.MOD_ID + ":rose_gold")
                && stack.getItem() instanceof community.masterforge.tool.ToolPartItem part && part.kind.castable()) {
            int amount = community.masterforge.parts.PartProduction.castingVolume(part.kind);
            return new Melting(net.minecraft.world.item.crafting.Ingredient.of(stack.getItem()),
                new net.neoforged.neoforge.fluids.FluidStackTemplate(MoltenFluids.source(Metal.ROSE_GOLD), amount),
                Melting.STANDARD_TICKS, Metal.ROSE_GOLD.temperature());
        }
        return meltingRecipes.getRecipeFor(new SingleRecipeInput(stack), server).map(holder -> holder.value()).orElse(null);
    }

    boolean canMelt(ItemStack stack) {
        var recipe = meltingRecipe(stack);
        return recipe != null && MoltenFluids.metal(recipe.result().fluid().value()) != null;
    }

    void refreshStructure(net.minecraft.world.level.Level world, BlockPos pos) {
        structureCheck = FurnaceStructure.inspect(world, pos);
        FurnaceStructure structure = structureCheck.structure();
        BlockPos validated = structure == null ? null : structure.center();
        BlockPos validatedTank = structure == null ? null : structure.tank();
        tanks = structure == null ? java.util.List.of() : structure.tanks();
        if(world instanceof net.minecraft.server.level.ServerLevel server && server.getBlockEntity(pos) == this) {
            drainLinks.update(server, pos, structure == null ? java.util.List.of() : structure.drains());
        }
        int validatedHeight = structure == null ? 1 : structure.height();
        if(!java.util.Objects.equals(center, validated) || !java.util.Objects.equals(tank, validatedTank)
            || height != validatedHeight || (structure != null && (width != structure.width() || depth != structure.depth()))) {
            height = validatedHeight;
            if(structure != null) {
                width = structure.width();
                depth = structure.depth();
            }
            center = validated;
            tank = validatedTank;
            synchronize();
        }
    }

    public int height() { return height; }
    public int width() { return width; }
    public int depth() { return depth; }
    public int occupiedInputExtent() {
        return Math.max(input.occupied.length(), heating.isEmpty() ? 0 : heating.lastKey() + 1);
    }

    public int inputCount() { return Math.min(SmelteryMenu.MAX_INPUT, width * depth * height); }
    public int capacity() { return (CAPACITY * width * depth * height + 8) / 9; }

    public BlockPos center() { return center; }
    public Metal selected() {
        return liquidOrder.isEmpty() ? Metal.IRON : liquidOrder.getFirst();
    }

    Metal layer(int index) {
        return index < liquidOrder.size() ? liquidOrder.get(index) : null;
    }

    private void updateLayer(Metal material) {
        if(amountMb(material) == 0) liquidOrder.remove(material);
        else if(!liquidOrder.contains(material)) liquidOrder.add(material);
    }

    public int amount(Metal metal) { return amountMb(metal) / MoltenFluids.INGOT; }
    public int amountMb(Metal metal) { return liquidTransfer.getAmountAsInt(metal.ordinal()); }
    public int totalAmount() { return totalMb() / MoltenFluids.INGOT; }
    public int totalMb() {
        int amount = 0;
        for(int slot = 0; slot < liquidTransfer.size(); slot++) amount += liquidTransfer.getAmountAsInt(slot);
        return amount;
    }
    public int capacityMb() { return capacity() * MoltenFluids.INGOT * 4; }
    private int freeVolume() { return Math.max(0, capacityMb() - totalMb()); }
    private int transferSpace() {
        return (int)Math.max(0, freeVolume() - reservedVolume);
    }

    void select(Metal metal) {
        if(metal != selected() && liquidOrder.remove(metal)) {
            liquidOrder.addFirst(metal);
            synchronize();
        }
    }

    void cycleMetal() {
        if(liquidOrder.size() > 1) {
            liquidOrder.addLast(liquidOrder.removeFirst());
            synchronize();
        }
    }

    net.minecraft.world.Container input() { return input; }

    @Override public void setRemoved() {
        drainLinks.clear(level, worldPosition);
        super.setRemoved();
    }

    @Override public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if(level != null) {
            net.minecraft.world.Containers.dropContents(level, pos, input);
            for(Charge charge : heating.values()) {
                if(!charge.input.isEmpty()) net.minecraft.world.Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), charge.input);
            }
            heating.clear();
            reservedVolume = 0;
        }
        super.preRemoveSideEffects(pos, state);
    }

    private void synchronize() {
        needsAlloyCheck = true;
        setChanged();
        if(level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        var tag = new net.minecraft.nbt.CompoundTag();
        tag.putBoolean("visual_only", true);
        tag.putInt("height", height);
        tag.putInt("width", width);
        tag.putInt("depth", depth);
        tag.putInt("legacy_lava", legacyLava);
        tag.putString("selected", selected().name());
        tag.store("liquids", FluidStack.CODEC.listOf(),
            registries.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), visibleFluids());
        if(center != null) tag.putLong("center", center.asLong());
        if(tank != null) tag.putLong("tank", tank.asLong());
        return tag;
    }

    void tick() {
        if(heating.isEmpty()) return;
        int available = freeVolume();
        boolean advanced = false;
        boolean completed = false;
        boolean heated = false;
        boolean hotHeated = false;
        boolean triedColdFuel = false;
        boolean triedHotFuel = false;
        var iterator = heating.values().iterator();
        while(iterator.hasNext()) {
            Charge charge = iterator.next();
            if(charge.volume > available) continue;
            if (!charge.prepaid) {
                boolean needsHot = charge.temperature > Melting.LAVA_TEMPERATURE;
                if (!needsHot && burnTicks == 0 && hotBurnTicks == 0 && !triedColdFuel) {
                    triedColdFuel = true;
                    refuel(false);
                }
                if ((needsHot || burnTicks == 0) && hotBurnTicks == 0 && !triedHotFuel) {
                    triedHotFuel = true;
                    refuel(true);
                }
                if (needsHot || burnTicks == 0) {
                    if (hotBurnTicks == 0) continue;
                    hotHeated = true;
                } else {
                    heated = true;
                }
            }
            available -= charge.volume;
            advanced = true;
            if(--charge.remaining == 0) {
                liquidTransfer.restore(charge.metal, amountMb(charge.metal) + charge.volume);
                reservedVolume -= charge.volume;
                iterator.remove();
                completed = true;
            }
        }
        if(heated) burnTicks--;
        if(hotHeated) hotBurnTicks--;
        if(completed) synchronize();
        else if(advanced) setChanged();
    }

    public BlockPos tank() { return tank; }

    private SearedTankEntity fuelTank(BlockPos pos) {
        if(level == null || !level.hasChunkAt(pos)) return null;
        return level.getBlockEntity(pos) instanceof SearedTankEntity storage ? storage : null;
    }

    private int availableFuelTemperature() {
        if (hotBurnTicks > 0) return Melting.BLAZING_BLOOD_TEMPERATURE;
        int available = burnTicks > 0 || legacyLava > 0 ? Melting.LAVA_TEMPERATURE : 0;
        for (BlockPos pos : tanks) {
            var storage = fuelTank(pos);
            if (storage == null || storage.amount() < LAVA_PER_BURN) continue;
            available = Math.max(available, storage.fuelTemperature());
            if (available >= Melting.BLAZING_BLOOD_TEMPERATURE) return available;
        }
        if (available == 0 && community.masterforge.power.PowerCell.power(level, worldPosition, 2400, true)) {
            return Melting.LAVA_TEMPERATURE;
        }
        return available;
    }

    private void refuel(boolean hot) {
        if (!hot && community.masterforge.power.PowerCell.power(level, worldPosition, 2400, false)) {
            burnTicks = TICKS_PER_BURN;
            synchronize();
            return;
        }
        if(!hot && legacyLava > 0) {
            int usable = Math.min(legacyLava, LAVA_PER_BURN);
            legacyLava -= usable;
            burnTicks = usable * TICKS_PER_BURN / LAVA_PER_BURN;
            synchronize();
            return;
        }
        for(BlockPos pos : tanks) {
            var storage = fuelTank(pos);
            if (storage != null && storage.fuelTemperature() ==
                    (hot ? Melting.BLAZING_BLOOD_TEMPERATURE : Melting.LAVA_TEMPERATURE)
                    && storage.burn(LAVA_PER_BURN)) {
                if (hot) hotBurnTicks = TICKS_PER_BURN;
                else burnTicks = TICKS_PER_BURN;
                return;
            }
        }
    }

    public int lavaAmount() {
        int amount = legacyLava;
        for(BlockPos pos : tanks) {
            var storage = fuelTank(pos);
            if(storage != null) amount += storage.amount();
        }
        return amount;
    }

    public int lavaCapacity() {
        return Math.max(1, tanks.size()) * SearedTankEntity.CAPACITY;
    }

    public int legacyLava() { return legacyLava; }
    int burnTicks() { return Math.max(burnTicks, hotBurnTicks); }

    boolean alloy() {
        if(!(level instanceof ServerLevel server) || totalMb() == 0) return false;
        var recipes = server.getServer().getRecipeManager().recipeMap();
        if(recipes != lastAlloys) {
            var ordered = new java.util.ArrayList<>(recipes.byType(MasterForge.ALLOY_TYPE.get()));
            ordered.sort(java.util.Comparator
                .<net.minecraft.world.item.crafting.RecipeHolder<Alloy>>comparingInt(
                    holder -> holder.value().ingredients().size())
                .reversed()
                .thenComparing(holder -> holder.id().identifier().toString()));
            orderedAlloys = List.copyOf(ordered);
            lastAlloys = recipes;
        } else if(!needsAlloyCheck) {
            return false;
        }
        needsAlloyCheck = false;
        int produced = 0;
        for(var holder : orderedAlloys) {
            var recipe = holder.value();
            int batch = recipe.result().amount();
            while(produced == 0 || batch <= ALLOY_VOLUME_PER_PULSE - produced) {
                if(!recipe.apply(liquidTransfer)) break;
                produced += batch;
                if(produced >= ALLOY_VOLUME_PER_PULSE) return true;
            }
        }
        return produced > 0;
    }

    boolean drain(Metal metal, int count) {
        if(count <= 0 || count > amount(metal)) return false;
        return drainVolume(metal, count * MoltenFluids.INGOT);
    }

    boolean drainVolume(Metal metal, int volume) {
        if(volume <= 0 || amountMb(metal) < volume) return false;
        try(var transaction = Transaction.openRoot()) {
            if(liquidTransfer.extract(metal.ordinal(), MoltenFluids.resource(metal), volume, transaction) != volume) return false;
            transaction.commit();
        }
        return true;
    }

    public List<FluidStack> visibleFluids() {
        return liquidOrder.stream().map(metal -> MoltenFluids.resource(metal).toStack(amountMb(metal))).toList();
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        for(int i = input.occupied.nextSetBit(0); i >= 0; i = input.occupied.nextSetBit(i + 1)) {
            out.store("input_" + i, ItemStack.OPTIONAL_CODEC, input.getItem(i));
        }
        out.putInt("height", height);
        out.putInt("width", width);
        out.putInt("depth", depth);
        out.store("liquids", FluidStack.CODEC.listOf(), visibleFluids());
        out.putInt("legacy_lava", legacyLava);
        out.putInt("burn_ticks", burnTicks);
        out.putInt("hot_burn_ticks", hotBurnTicks);
        out.putString("selected", selected().name());
        if(center != null) out.putLong("center", center.asLong());
        if(tank != null) out.putLong("tank", tank.asLong());
        if(!heating.isEmpty()) out.store("heating", Charge.LIST_CODEC, List.copyOf(heating.values()));
    }

    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        needsAlloyCheck = true;
        boolean visualOnly = in.getBooleanOr("visual_only", false);
        if(!visualOnly) {
            input.clearContent();
            for(int i = 0; i < input.getContainerSize(); i++) {
                ItemStack stack = in.read("input_" + i, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
                if(!stack.isEmpty()) input.setItem(i, stack, true);
            }
        }
        width = Math.clamp(in.getIntOr("width", 3), 1, FurnaceStructure.MAX_WIDTH);
        depth = Math.clamp(in.getIntOr("depth", 3), 1, FurnaceStructure.MAX_WIDTH);
        height = Math.clamp(in.getIntOr("height", 1), 1, FurnaceStructure.MAX_HEIGHT);
        liquidOrder.clear();
        var savedLiquids = in.read("liquids", FluidStack.CODEC.listOf());
        for(Metal metal : MATERIALS) {
            int legacy = savedLiquids.isPresent() ? 0 : Math.clamp(in.getIntOr(metal.id(), 0), 0, CAPACITY * SmelteryMenu.MAX_INPUT)
                * MoltenFluids.INGOT + Math.clamp(in.getIntOr(metal.id() + "_remainder", 0), 0, MoltenFluids.INGOT - 1);
            liquidTransfer.restore(metal, legacy);
        }
        savedLiquids.ifPresent(stacks -> {
            for(var stack : stacks) {
                Metal material = MoltenFluids.metal(stack.getFluid());
                if(material != null) {
                    liquidTransfer.restore(material, Math.min(stack.getAmount(), MAX_FLUID));
                }
            }
        });
        int previousFuel = Math.clamp(in.getIntOr("fuel", 0), 0, 16);
        legacyLava = Math.clamp(in.getIntOr("legacy_lava", previousFuel * LEGACY_MELT_COST), 0, 16 * LEGACY_MELT_COST);
        burnTicks = Math.clamp(in.getIntOr("burn_ticks", 0), 0, TICKS_PER_BURN);
        hotBurnTicks = Math.clamp(in.getIntOr("hot_burn_ticks", 0), 0, TICKS_PER_BURN);
        Metal preferred = Metal.read(in.getStringOr("selected", ""));
        if(preferred != null && liquidOrder.remove(preferred)) liquidOrder.addFirst(preferred);
        center = in.getLong("center").map(BlockPos::of).orElse(null);
        tank = in.getLong("tank").map(BlockPos::of).orElse(null);
        if(visualOnly) return;
        heating.clear();
        reservedVolume = 0;
        var savedHeating = in.read("heating", Charge.LIST_CODEC);
        if(savedHeating.isPresent()) savedHeating.get().forEach(this::addCharge);
        else loadLegacyCharge(in);
    }

    private void loadLegacyCharge(ValueInput in) {
        Metal metal = Metal.read(in.getStringOr("pending", ""));
        int remaining = Math.clamp(in.getIntOr("progress", 0), 0, TICKS_PER_INGOT);
        int slot = Math.clamp(in.getIntOr("heating_slot", -1), -1, SmelteryMenu.MAX_INPUT - 1);
        int units = Math.clamp(in.getIntOr("pending_amount", 1), 1, 9);
        int volume = Math.clamp(in.getIntOr("pending_volume", units * MoltenFluids.INGOT), 0,
            CAPACITY * SmelteryMenu.MAX_INPUT * MoltenFluids.INGOT);
        if(metal == null || remaining == 0 || volume == 0) return;
        ItemStack stack = in.read("pending_input", ItemStack.OPTIONAL_CODEC)
            .orElseGet(() -> new ItemStack(metal.ingot(), units));
        addCharge(new Charge(slot, metal, volume, stack, remaining, TICKS_PER_INGOT, true, 0));
    }
}
