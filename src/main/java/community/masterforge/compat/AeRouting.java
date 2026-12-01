package community.masterforge.compat;

import appeng.api.config.Actionable;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.StorageHelper;
import appeng.recipes.handlers.InscriberRecipe;
import community.masterforge.MasterForge;
import community.masterforge.tool.ModularTool;
import community.masterforge.tool.ToolType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

public final class AeRouting {
    public static boolean installed() {
        return net.neoforged.fml.ModList.get().isLoaded("ae2");
    }

    public static void register() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(AeRouting::blockDrops);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(AeRouting::mobDrops);
    }

    public static ItemStack install(CraftingInput input) {
        var contents = input.items().stream().filter(stack -> !stack.isEmpty()).toList();
        if (contents.size() != 2) return ItemStack.EMPTY;
        var tool = contents.stream().filter(s -> s.getItem() instanceof ModularTool).findFirst().orElse(ItemStack.EMPTY);
        if (tool.isEmpty()) return ItemStack.EMPTY;
        var upgrade = contents.getFirst() == tool ? contents.getLast() : contents.getFirst();
        int mode = upgrade.is(MasterForge.FLUIX_UPGRADE.get()) ? 2 : upgrade.is(MasterForge.CERTUS_UPGRADE.get()) ? 1 : 0;
        if (mode == 0 || tool.getOrDefault(MasterForge.AE_UPGRADE.get(), 0) >= mode) return ItemStack.EMPTY;
        var result = tool.copyWithCount(1);
        result.set(MasterForge.AE_UPGRADE.get(), mode);
        return result;
    }

    public static InteractionResult use(UseOnContext ctx, ToolType type) {
        if (ctx.getPlayer() == null) return InteractionResult.PASS;
        if (ctx.getPlayer().isShiftKeyDown() && ctx.getItemInHand().getOrDefault(MasterForge.AE_UPGRADE.get(), 0) == 2
            && ctx.getLevel().getBlockEntity(ctx.getClickedPos()) instanceof IInWorldGridNodeHost) {
            if (!ctx.getLevel().isClientSide()) {
                ctx.getItemInHand().set(MasterForge.AE_TARGET.get(), GlobalPos.of(ctx.getLevel().dimension(), ctx.getClickedPos()));
                ctx.getPlayer().sendOverlayMessage(Component.translatable("message.masterforge.ae_bound"));
            }
            return InteractionResult.SUCCESS;
        }
        if (type != ToolType.FRY_PAN || ctx.getPlayer().isShiftKeyDown()) return InteractionResult.PASS;
        if (!(ctx.getLevel() instanceof ServerLevel level)) return InteractionResult.PASS;
        return stamp(level, ctx) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    private static boolean stamp(ServerLevel level, UseOnContext ctx) {
        var pan = ctx.getItemInHand();
        var area = new AABB(ctx.getClickedPos()).inflate(2.25);
        var drops = level.getEntitiesOfClass(ItemEntity.class, area, e -> e.isAlive() && !e.getItem().isEmpty());
        boolean success = false;
        if (drops.isEmpty()) return false;
        for (var holder : level.getServer().getRecipeManager().getRecipes()) {
            if (!(holder.value() instanceof InscriberRecipe recipe)
                || recipe.getTopOptional().isEmpty() || recipe.getBottomOptional().isEmpty()) continue;
            var inputs = List.of(recipe.getTopOptional().get(), recipe.getMiddleInput(), recipe.getBottomOptional().get());
            var chosen = new ArrayList<ItemEntity>(3);
            for (var ingredient : inputs) {
                var match = drops.stream().filter(drop -> !chosen.contains(drop) && ingredient.test(drop.getItem())).findFirst();
                if (match.isEmpty()) break;
                chosen.add(match.get());
            }
            if (chosen.size() != inputs.size()) continue;
            var output = recipe.result().create();
            int available = chosen.stream().mapToInt(drop -> drop.getItem().getCount()).min().orElse(0);
            int wear = Math.max(0, pan.getMaxDamage() - pan.getDamageValue() - 1);
            int count = Math.min(Math.min(available, wear), output.getMaxStackSize() / output.getCount());
            if (count == 0) continue;
            for (var drop : chosen) {
                drop.getItem().shrink(count);
                if (drop.getItem().isEmpty()) drop.discard();
                else drop.setItem(drop.getItem().copy());
            }
            output.setCount(output.getCount() * count);
            level.addFreshEntity(new ItemEntity(level, ctx.getClickLocation().x, ctx.getClickLocation().y + .15,
                ctx.getClickLocation().z, output));
            pan.hurtAndBreak(count, ctx.getPlayer(), ctx.getHand().asEquipmentSlot());
            success = true;
            break;
        }
        return success;
    }

    private static void blockDrops(BlockDropsEvent event) {
        if (event.getBreaker() instanceof ServerPlayer player) {
            route(player, event.getTool(), event.getDrops());
            event.getDrops().removeIf(drop -> drop.getItem().isEmpty());
        }
    }

    private static void mobDrops(LivingDropsEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        var weapon = event.getSource().getWeaponItem();
        if (weapon == null || weapon.isEmpty()) weapon = player.getMainHandItem();
        if (weapon.getOrDefault(MasterForge.AE_UPGRADE.get(), 0) == 2
            && event.getEntity() instanceof net.minecraft.world.entity.monster.Enemy) {
            var quartz = BuiltInRegistries.ITEM.getValue(Identifier.parse("ae2:certus_quartz_crystal"));
            var pos = event.getEntity().position();
            event.getDrops().add(new ItemEntity(player.level(), pos.x, pos.y, pos.z,
                new ItemStack(quartz, 2 + player.getRandom().nextInt(3))));
        }
        route(player, weapon, event.getDrops());
        event.getDrops().removeIf(drop -> drop.getItem().isEmpty());
    }

    private static void route(ServerPlayer player, ItemStack tool, java.util.Collection<ItemEntity> drops) {
        if (!(tool.getItem() instanceof ModularTool) || tool.getOrDefault(MasterForge.BROKEN.get(), false)) return;
        int mode = tool.getOrDefault(MasterForge.AE_UPGRADE.get(), 0);
        if (mode == 0 || !(player.level() instanceof ServerLevel level)) return;
        var anchor = tool.get(MasterForge.AE_TARGET.get());
        appeng.api.networking.IGrid grid = null;
        if (mode == 2 && anchor != null && anchor.dimension().equals(level.dimension()) && level.hasChunkAt(anchor.pos())
            && level.getBlockEntity(anchor.pos()) instanceof IInWorldGridNodeHost host) {
            for (var face : Direction.values()) {
                var node = host.getGridNode(face);
                if (node != null && node.isActive()) { grid = node.getGrid(); break; }
            }
        }
        for (var drop : drops) {
            var stack = drop.getItem().copy();
            int before = stack.getCount();
            if (grid != null && !stack.isEmpty()) {
                var key = AEItemKey.of(stack);
                long moved = StorageHelper.poweredInsert(grid.getEnergyService(), grid.getStorageService().getInventory(),
                    key, stack.getCount(), IActionSource.ofPlayer(player), Actionable.MODULATE);
                stack.shrink((int) moved);
            } else if (mode == 1) {
                player.getInventory().add(stack);
            }
            if (before == stack.getCount()) continue;
            var pos = drop.position();
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.x, pos.y + .2, pos.z, 10, .2, .2, .2, .06);
            if (stack.isEmpty()) {
                drop.discard();
                drop.setItem(ItemStack.EMPTY);
            } else {
                drop.setItem(stack);
            }
        }
    }
}
