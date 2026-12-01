package community.masterforge.smeltery;

import community.masterforge.MasterForge;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

public final class TinkerTankEntity extends BlockEntity {
    private final FoundryDrainLinks drainLinks = new FoundryDrainLinks();
    private final Storage storage = new Storage();
    private ClosedFoundryStructure.Check check;
    private int capacity;
    private long nextCheck;
    private boolean sync;
    public record Volume(BlockPos origin, int width, int height, int depth, int capacity) {}
    private Volume volume;

    public Volume volume() { return volume; }
    private List<FluidStack> visibleFluids = List.of();

    public List<FluidStack> visibleFluids() { return visibleFluids; }

    public TinkerTankEntity(BlockPos pos, BlockState state) {
        super(MasterForge.TINKER_TANK_ENTITY.get(), pos, state);
    }

    private final class Storage extends FluidStacksResourceHandler {
        Storage() { super(TinkerTankMenu.FLUID_SLOTS, 0); }

        @Override protected int getCapacity(int index, FluidResource resource) {
            return getAmountAsInt(index) + Math.max(0, TinkerTankEntity.this.capacity - total());
        }

        @Override public boolean isValid(int index, FluidResource resource) {
            if(isRemoved() || TinkerTankEntity.this.capacity == 0) return false;
            for(int slot = 0; slot < size(); slot++) {
                if(slot != index && resource.equals(getResource(slot))) return false;
            }
            return true;
        }

        @Override public int extract(int index, FluidResource resource, int amount, TransactionContext tx) {
            return isRemoved() ? 0 : super.extract(index, resource, amount, tx);
        }

        boolean prioritize(int index) {
            var selected = stacks.get(index);
            if(selected.isEmpty()) return false;
            if(index > 0) {
                for(int slot = index; slot > 0; slot--) stacks.set(slot, stacks.get(slot - 1));
                stacks.set(0, selected);
                setChanged();
                sync = true;
            }
            return true;
        }

        void restore(List<FluidStack> fluids) {
            for(int slot = 0; slot < size(); slot++) {
                stacks.set(slot, slot < fluids.size() ? fluids.get(slot).copy() : FluidStack.EMPTY);
            }
        }

        @Override protected void onContentsChanged(int index, FluidStack previous) {
            setChanged();
            sync = true;
        }
    }

    public FluidStacksResourceHandler fluids() { return storage; }
    int capacity() { return capacity; }

    boolean prioritize(int slot) { return storage.prioritize(slot); }

    int total() {
        int amount = 0;
        for(int slot = 0; slot < storage.size(); slot++) amount += storage.getAmountAsInt(slot);
        return amount;
    }

    ClosedFoundryStructure.Check structureCheck() { return check; }

    void tick(ServerLevel world) {
        if(world.getGameTime() >= nextCheck) {
            nextCheck = world.getGameTime() + 10;
            refresh(world);
        }
        if(sync) {
            sync = false;
            world.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
            world.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    void refresh(ServerLevel world) {
        check = ClosedFoundryStructure.inspect(world, worldPosition, ClosedFoundryStructure.Layout.TANK);
        var structure = check.structure();
        capacity = structure == null ? 0 : (structure.width() + 2) * (structure.height() + 2)
            * (structure.depth() + 2) * SearedTankEntity.CAPACITY;
        var nextVolume = structure == null ? null : new Volume(structure.interior(), structure.width(),
            structure.height(), structure.depth(), capacity);
        if(!java.util.Objects.equals(nextVolume, volume)) {
            volume = nextVolume;
            sync = true;
        }
        drainLinks.update(world, worldPosition, structure == null ? List.of() : structure.drains());
    }

    public static FluidStacksResourceHandler drainAt(Level level, BlockPos pos) {
        return FoundryDrainLinks.controllerAt(level, pos) instanceof TinkerTankEntity tank ? tank.fluids() : null;
    }

    @Override public void setRemoved() {
        drainLinks.clear(level, worldPosition);
        super.setRemoved();
    }

    @Override protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if(total() > 0) components.set(MasterForge.STORED_TANK_FLUIDS.get(), storage.copyToList().stream().map(FluidStack::copy).toList());
    }

    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        var fluids = components.get(MasterForge.STORED_TANK_FLUIDS.get());
        if(fluids != null) storage.restore(fluids);
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        var tag = saveWithoutMetadata(registries);
        if(volume != null) {
            tag.putLong("render_origin", volume.origin().asLong());
            tag.putInt("render_width", volume.width());
            tag.putInt("render_height", volume.height());
            tag.putInt("render_depth", volume.depth());
            tag.putInt("render_capacity", volume.capacity());
        }
        return tag;
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        storage.serialize(out);
    }

    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        storage.deserialize(in);
        visibleFluids = storage.copyToList().stream().filter(stack -> !stack.isEmpty()).map(FluidStack::copy).toList();
        volume = in.getLong("render_origin").map(origin -> new Volume(BlockPos.of(origin),
            in.getIntOr("render_width", 1), in.getIntOr("render_height", 1), in.getIntOr("render_depth", 1),
            in.getIntOr("render_capacity", 0))).orElse(null);
    }
}
