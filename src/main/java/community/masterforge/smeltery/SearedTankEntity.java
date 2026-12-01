package community.masterforge.smeltery;

import community.masterforge.MasterForge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class SearedTankEntity extends BlockEntity {
    public static final int CAPACITY = 4 * FluidType.BUCKET_VOLUME;

    private static final net.minecraft.tags.TagKey<net.minecraft.world.level.material.Fluid> BLAZING_BLOOD =
        net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.FLUID,
            net.minecraft.resources.Identifier.fromNamespaceAndPath("c", "blazing_blood"));

    int fuelTemperature() { return temperature(lava.getResource(0)); }

    private static int temperature(FluidResource fuel) {
        if (fuel.isEmpty()) return 0;
        if (fuel.is(Fluids.LAVA)) return Melting.LAVA_TEMPERATURE;
        return fuel.toStack(1).getFluid().is(BLAZING_BLOOD) ? Melting.BLAZING_BLOOD_TEMPERATURE : 0;
    }

    private final LavaStorage lava = new LavaStorage();

    private final class LavaStorage extends FluidStacksResourceHandler {
        LavaStorage() { super(1, CAPACITY); }

        void load(FluidStack stack) { stacks.set(0, stack); }

        @Override public boolean isValid(int slot, FluidResource resource) {
            return !isRemoved() && temperature(resource) > 0 && resource.isComponentsPatchEmpty();
        }

        @Override protected void onContentsChanged(int slot, FluidStack previous) {
            if(level != null && !level.isClientSide() && !isRemoved()) {
                setChanged();
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
            }
        }
    }

    public SearedTankEntity(BlockPos pos, BlockState state) {
        super(MasterForge.SEARED_TANK_ENTITY.get(), pos, state);
    }

    public static boolean isTank(BlockState state) {
        return state.is(MasterForge.SEARED_TANK.get()) || state.is(MasterForge.SEARED_GAUGE.get()) || state.is(MasterForge.SEARED_WINDOW.get());
    }

    public ResourceHandler<FluidResource> fluids() { return lava; }
    public FluidStack storedFuel() {
        return lava.getResource(0).toStack(amount());
    }

    public int amount() { return lava.getAmountAsInt(0); }

    boolean burn(int cost) {
        if(amount() < cost || isRemoved()) return false;
        try(var transaction = Transaction.openRoot()) {
            if(lava.extract(0, lava.getResource(0), cost, transaction) != cost) return false;
            transaction.commit();
            return true;
        }
    }

    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        int stored = Math.clamp(input.getIntOr("lava", 0), 0, CAPACITY);
        var resource = stored == 0 ? FluidResource.EMPTY : FluidResource.of(Fluids.LAVA);
        lava.load(input.read("fuel", FluidStack.OPTIONAL_CODEC).orElseGet(() -> resource.toStack(stored)));
    }

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (fuelTemperature() == Melting.LAVA_TEMPERATURE) output.putInt("lava", amount());
        else if (amount() > 0) output.store("fuel", FluidStack.OPTIONAL_CODEC, lava.getResource(0).toStack(amount()));
    }

    @Override protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (amount() > 0) {
            if (fuelTemperature() == Melting.LAVA_TEMPERATURE) components.set(MasterForge.STORED_LAVA.get(), amount());
            else components.set(MasterForge.STORED_TANK_FLUIDS.get(), java.util.List.of(lava.getResource(0).toStack(amount())));
        }
    }

    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        var fuel = components.get(MasterForge.STORED_TANK_FLUIDS.get());
        if (fuel != null && !fuel.isEmpty()) {
            lava.load(fuel.getFirst().copyWithAmount(Math.min(CAPACITY, fuel.getFirst().getAmount())));
            return;
        }
        var stored = components.get(MasterForge.STORED_LAVA.get());
        if(stored != null) lava.load(stored == 0 ? FluidStack.EMPTY : new FluidStack(Fluids.LAVA, Math.clamp(stored, 0, CAPACITY)));
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }
}
