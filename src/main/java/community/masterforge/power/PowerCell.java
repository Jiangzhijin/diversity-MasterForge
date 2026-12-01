package community.masterforge.power;

import community.masterforge.MasterForge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class PowerCell extends Block implements EntityBlock {
    public static final int PORTABLE_CAPACITY = 1_000_000;

    public PowerCell(Properties properties) { super(properties); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Storage(pos, state); }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                         Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof Storage battery) {
            player.sendOverlayMessage(Component.literal(battery.handler.getAmountAsLong() + " / 16,000,000 FE"));
        }
        return InteractionResult.SUCCESS;
    }

    public static final class Storage extends BlockEntity {
        public final SimpleEnergyHandler handler = new SimpleEnergyHandler(16_000_000, 32_000, 32_000) {
            @Override protected void onEnergyChanged(int old) { setChanged(); }
        };
        public Storage(BlockPos pos, BlockState state) { super(MasterForge.POWER_CELL_ENTITY.get(), pos, state); }
        @Override protected void saveAdditional(ValueOutput out) {
            super.saveAdditional(out); handler.serialize(out);
        }
        @Override protected void loadAdditional(ValueInput in) {
            super.loadAdditional(in); handler.deserialize(in);
        }
    }

    public static final class Portable extends Item {
        public Portable(Properties properties) {
            super(properties.stacksTo(1).component(MasterForge.TOOL_ENERGY.get(), 0));
        }

        @Override public InteractionResult useOn(UseOnContext context) { return charge(context); }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                              java.util.function.Consumer<Component> output, TooltipFlag flag) {
            tooltip(stack, output);
        }
    }

    public static void tooltip(ItemStack stack, java.util.function.Consumer<Component> output) {
        if (stack.has(MasterForge.TOOL_ENERGY.get())) {
            output.accept(Component.translatable("tooltip.masterforge.power_cell",
                stack.getOrDefault(MasterForge.TOOL_ENERGY.get(), 0), PORTABLE_CAPACITY));
        }
    }

    public static InteractionResult charge(UseOnContext context) {
        var stack = context.getItemInHand();
        if (!stack.has(MasterForge.TOOL_ENERGY.get())) return InteractionResult.PASS;
        var source = context.getLevel().getCapability(Capabilities.Energy.BLOCK, context.getClickedPos(), context.getClickedFace());
        if (source == null) return InteractionResult.PASS;
        if (!context.getLevel().isClientSide()) {
            int current = stack.getOrDefault(MasterForge.TOOL_ENERGY.get(), 0);
            try (var tx = Transaction.openRoot()) {
                int moved = source.extract(PORTABLE_CAPACITY - current, tx);
                tx.commit();
                stack.set(MasterForge.TOOL_ENERGY.get(), current + moved);
            }
            if (context.getPlayer() != null) tooltip(stack, context.getPlayer()::sendOverlayMessage);
        }
        return InteractionResult.SUCCESS;
    }

    public static boolean power(Level level, BlockPos controller, int amount, boolean simulate) {
        if (level == null) return false;
        for (var side : Direction.values()) {
            var pos = controller.relative(side);
            if (!level.hasChunkAt(pos)) continue;
            var source = level.getCapability(Capabilities.Energy.BLOCK, pos, side.getOpposite());
            if (source == null || source.getAmountAsLong() < amount) continue;
            try (var tx = Transaction.openRoot()) {
                if (source.extract(amount, tx) != amount) continue;
                if (!simulate) tx.commit();
                return true;
            }
        }
        return false;
    }

    public static ItemStack install(CraftingInput input) {
        var stacks = input.items().stream().filter(stack -> !stack.isEmpty()).toList();
        if (stacks.size() != 2) return ItemStack.EMPTY;
        var tool = stacks.stream().filter(s -> s.getItem() instanceof community.masterforge.tool.ModularTool).findFirst().orElse(ItemStack.EMPTY);
        var battery = stacks.stream().filter(s -> s.is(MasterForge.PORTABLE_POWER_CELL.get())).findFirst().orElse(ItemStack.EMPTY);
        if (tool.isEmpty() || battery.isEmpty() || tool.has(MasterForge.TOOL_ENERGY.get())
            || tool.getOrDefault(MasterForge.BROKEN.get(), false)) return ItemStack.EMPTY;
        var result = tool.copyWithCount(1);
        result.set(MasterForge.TOOL_ENERGY.get(), battery.getOrDefault(MasterForge.TOOL_ENERGY.get(), 0));
        return result;
    }

    public static boolean pay(ItemStack stack, int wear) {
        if (wear <= 0 || !stack.has(MasterForge.TOOL_ENERGY.get())) return false;
        int available = stack.getOrDefault(MasterForge.TOOL_ENERGY.get(), 0);
        long cost = 120L * wear;
        if (cost > available) return false;
        stack.set(MasterForge.TOOL_ENERGY.get(), (int) (available - cost));
        return true;
    }
}
