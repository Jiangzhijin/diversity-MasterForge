package community.masterforge.smeltery;

import community.masterforge.MasterForge;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;

public final class FluidChannelEntity extends BlockEntity {
    private static final int CAPACITY = FluidType.BUCKET_VOLUME;
    private static final int TRANSFER_RATE = MoltenFluids.INGOT;

    private final Buffer buffer = new Buffer();
    private boolean sync;

    public FluidStack visibleFluid() {
        return buffer.getResource(0).toStack(buffer.getAmountAsInt(0));
    }

    public FluidChannelEntity(BlockPos pos, BlockState state) {
        super(MasterForge.FLUID_CHANNEL_ENTITY.get(), pos, state);
    }

    private final class Buffer extends FluidStacksResourceHandler {
        Buffer() { super(1, CAPACITY); }

        @Override protected void onContentsChanged(int index, FluidStack previous) {
            setChanged();
            sync = true;
        }

        void restore(FluidStack fluid) {
            stacks.set(0, fluid.copyWithAmount(Math.min(CAPACITY, fluid.getAmount())));
        }
    }

    public ResourceHandler<FluidResource> fluids(Direction side) {
        var output = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        return side == null || side == output || side == output.getOpposite() || side == Direction.UP ? buffer : null;
    }

    void tick(ServerLevel world) {
        if(sync) {
            world.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
            sync = false;
        }
        if(world.getGameTime() % 8 == 0) transfer(world);
    }

    void transfer(ServerLevel world) {
        if(world.hasNeighborSignal(worldPosition)) return;
        var output = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        var targetPos = worldPosition.relative(output);
        var target = world.hasChunkAt(targetPos) ? world.getCapability(Capabilities.Fluid.BLOCK, targetPos, output.getOpposite()) : null;
        if(target != buffer) ResourceHandlerUtil.moveFirstStacking(buffer, target, fluid -> true, TRANSFER_RATE, null);
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        buffer.deserialize(in);
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        buffer.serialize(out);
    }

    @Override protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if(buffer.getAmountAsInt(0) > 0) components.set(MasterForge.STORED_TANK_FLUIDS.get(),
            List.of(buffer.getResource(0).toStack(buffer.getAmountAsInt(0))));
    }

    @Override protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        var fluid = components.getOrDefault(MasterForge.STORED_TANK_FLUIDS.get(), List.<FluidStack>of());
        if(!fluid.isEmpty()) buffer.restore(fluid.getFirst());
    }
}
