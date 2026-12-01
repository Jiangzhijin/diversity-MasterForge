package community.masterforge.gadget;

import community.masterforge.MasterForge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;

public final class RackEntity extends BlockEntity implements WorldlyContainer {
    private static final int[] SLOTS = {0, 1};
    private ItemStack input = ItemStack.EMPTY;
    private ItemStack output = ItemStack.EMPTY;
    private int progress;
    private final RecipeManager.CachedCheck<SingleRecipeInput, DryingRecipe> recipes = RecipeManager.createCheck(MasterForge.DRYING_TYPE.get());
    private final WorldlyContainerWrapper automation = new WorldlyContainerWrapper(this, Direction.DOWN);

    public RackEntity(BlockPos pos, BlockState state) { super(MasterForge.RACK_ENTITY.get(), pos, state); }

    public WorldlyContainerWrapper automation() { return automation; }
    public ItemStack displayedItem() { return outputReady() ? output : input; }
    public boolean outputReady() { return !output.isEmpty(); }

    static void tick(Level level, BlockPos pos, BlockState state, RackEntity rack) {
        if(!(level instanceof ServerLevel server) || rack.input.isEmpty()) return;
        var ingredient = new SingleRecipeInput(rack.input);
        var recipe = state.is(MasterForge.DRYING_RACK.get()) ? rack.recipes.getRecipeFor(ingredient, server).orElse(null) : null;
        if(recipe == null) {
            rack.finish(rack.input);
        } else if(++rack.progress >= recipe.value().ticks()) {
            rack.finish(recipe.value().assemble(ingredient));
        } else {
            level.blockEntityChanged(pos);
        }
    }

    private void finish(ItemStack result) {
        input = ItemStack.EMPTY;
        output = result;
        progress = 0;
        setChanged();
    }

    @Override public int getContainerSize() { return 2; }
    @Override public int getMaxStackSize() { return 1; }
    @Override public boolean isEmpty() { return input.isEmpty() && output.isEmpty(); }
    @Override public ItemStack getItem(int slot) { return slot == 0 ? input : output; }
    @Override public int[] getSlotsForFace(Direction direction) { return SLOTS; }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot == 0 && isEmpty(); }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction direction) { return canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) { return slot == 1; }
    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }

    @Override public void setItem(int slot, ItemStack stack, boolean insideTransaction) {
        if(!insideTransaction) {
            setItem(slot, stack);
        } else if(slot == 0) {
            input = stack;
        } else {
            output = stack;
        }
    }

    @Override public void setItem(int slot, ItemStack stack) {
        if(slot == 0) {
            if(!stack.isEmpty() && outputReady()) return;
            progress = 0;
            input = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
            if(!input.isEmpty() && level instanceof ServerLevel server &&
                (!getBlockState().is(MasterForge.DRYING_RACK.get())
                    || recipes.getRecipeFor(new SingleRecipeInput(input), server).isEmpty())) {
                finish(input);
                return;
            }
        } else {
            output = stack;
        }
        setChanged();
    }

    @Override public ItemStack removeItem(int slot, int count) {
        var stack = getItem(slot);
        if(stack.isEmpty() || count <= 0) return ItemStack.EMPTY;
        var removed = stack.split(count);
        if(stack.isEmpty()) setItem(slot, ItemStack.EMPTY);
        else setChanged();
        return removed;
    }

    @Override public ItemStack removeItemNoUpdate(int slot) {
        var stack = getItem(slot);
        if(slot == 0) {
            input = ItemStack.EMPTY;
            progress = 0;
        } else {
            output = ItemStack.EMPTY;
        }
        return stack;
    }

    @Override public void clearContent() {
        input = ItemStack.EMPTY;
        output = ItemStack.EMPTY;
        progress = 0;
        setChanged();
    }

    @Override public void setChanged() {
        super.setChanged();
        if(level instanceof ServerLevel) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override protected void saveAdditional(ValueOutput data) {
        super.saveAdditional(data);
        if(!input.isEmpty()) data.store("input", ItemStack.CODEC, input);
        if(!output.isEmpty()) data.store("output", ItemStack.CODEC, output);
        if(progress > 0) data.putInt("progress", progress);
    }

    @Override protected void loadAdditional(ValueInput data) {
        super.loadAdditional(data);
        input = data.read("input", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        output = data.read("output", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        progress = Math.max(0, data.getIntOr("progress", 0));
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveWithoutMetadata(registries); }
}
