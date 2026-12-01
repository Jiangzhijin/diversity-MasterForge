package community.masterforge.tool;

import community.masterforge.MasterForge;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;

@EventBusSubscriber(modid = MasterForge.MOD_ID)
public final class MendingMoss extends Item {
    private static final int LEVEL_COST = 10;
    private static final int REPAIR_INTERVAL = 150;

    public MendingMoss(Properties properties) {
        super(properties);
    }

    @Override public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        if(context.getPlayer() == null || !context.getLevel().getBlockState(context.getClickedPos()).is(Blocks.ENCHANTING_TABLE)) {
            return InteractionResult.PASS;
        }
        var player = context.getPlayer();
        if(context.getLevel() instanceof ServerLevel) {
            if(player.experienceLevel >= LEVEL_COST || player.hasInfiniteMaterials()) {
                if(!player.hasInfiniteMaterials()) player.giveExperienceLevels(-LEVEL_COST);
                player.setItemInHand(context.getHand(), net.minecraft.world.item.ItemUtils.createFilledResult(
                    stack, player, MasterForge.MENDING_MOSS.get().getDefaultInstance()));
                player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP);
            } else {
                player.sendOverlayMessage(Component.translatable("item.masterforge.moss.levels", LEVEL_COST));
            }
        }
        return InteractionResult.SUCCESS;
    }

    static int level(ItemStack stack) {
        return ToolModifiers.of(stack).points(ToolModifiers.Upgrade.MENDING_MOSS);
    }

    static int capacity(int level) {
        return switch(level) { case 1 -> 100; case 2 -> 300; case 3 -> 900; default -> 0; };
    }

    @SubscribeEvent public static void pickup(PlayerXpEvent.PickupXp event) {
        Player player = event.getEntity();
        if(!(player.level() instanceof ServerLevel)) return;
        var orb = event.getOrb();
        int remaining = store(player.getMainHandItem(), orb.getValue());
        remaining = store(player.getOffhandItem(), remaining);
        if(remaining != orb.getValue()) orb.setValue(remaining);
    }

    private static int store(ItemStack tool, int incoming) {
        if(!(tool.getItem() instanceof ModularTool) || incoming <= 0) return incoming;
        int stored = tool.getOrDefault(MasterForge.MOSS_XP.get(), 0);
        int accepted = Math.max(0, Math.min(incoming, capacity(level(tool)) - stored));
        if(accepted > 0) tool.set(MasterForge.MOSS_XP.get(), stored + accepted);
        return incoming - accepted;
    }

    static void repair(ItemStack stack, ServerLevel world, Player player) {
        int stored = stack.getOrDefault(MasterForge.MOSS_XP.get(), 0);
        if(stored <= 0 || !stack.isDamaged()) return;
        int level = level(stack);
        if(level <= 0) return;
        boolean hotbar = player.getOffhandItem() == stack;
        for(int i = 0; !hotbar && Inventory.isHotbarSlot(i); i++) hotbar = player.getInventory().getItem(i) == stack;
        if(!hotbar) return;

        long now = world.getGameTime();
        long last = stack.getOrDefault(MasterForge.MOSS_LAST_REPAIR.get(), 0L);
        if(last <= now && now - last < REPAIR_INTERVAL) return;
        stack.set(MasterForge.MOSS_XP.get(), stored - 1);
        stack.set(MasterForge.MOSS_LAST_REPAIR.get(), now);
        stack.setDamageValue(Math.max(0, stack.getDamageValue() - level - 2));
    }
}
