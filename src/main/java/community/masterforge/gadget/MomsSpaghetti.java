package community.masterforge.gadget;

import community.masterforge.MasterForge;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.Level;

public final class MomsSpaghetti extends Item {
    public static final int PORTIONS = 100;
    private static final int SAUCE = 1;
    private static final int MEAT = 2;

    public MomsSpaghetti(Properties properties) {
        super(properties.durability(PORTIONS).food(
            new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationModifier(.2F).build(),
            net.minecraft.world.item.component.Consumable.builder().consumeSeconds(.5F).build()));
    }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if(!player.canEat(false) || player.getItemInHand(hand).getDamageValue() >= PORTIONS) return InteractionResult.PASS;
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override public ItemUseAnimation getUseAnimation(ItemStack stack) { return ItemUseAnimation.EAT; }
    @Override public int getUseDuration(ItemStack stack, LivingEntity entity) { return 10; }

    @Override public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if(!(entity instanceof Player player) || level.isClientSide() || !player.canEat(false) || stack.getDamageValue() >= PORTIONS) return stack;
        int toppings = stack.getOrDefault(MasterForge.SPAGHETTI_TOPPINGS.get(), 0);
        player.getFoodData().eat(2 + ((toppings & MEAT) != 0 ? 1 : 0), (toppings & SAUCE) != 0 ? .4F : .2F);
        player.awardStat(Stats.ITEM_USED.get(this));
        player.playSound(SoundEvents.PLAYER_BURP, .5F, .95F);
        stack.setDamageValue(stack.getDamageValue() + 1);
        return stack;
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
            Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.masterforge.spaghetti_portions", PORTIONS - stack.getDamageValue(), PORTIONS));
        int toppings = stack.getOrDefault(MasterForge.SPAGHETTI_TOPPINGS.get(), 0);
        if((toppings & SAUCE) != 0) tooltip.accept(Component.translatable("tooltip.masterforge.spaghetti_sauce"));
        if((toppings & MEAT) != 0) tooltip.accept(Component.translatable("tooltip.masterforge.spaghetti_meat"));
    }

    public static ItemStack maintain(CraftingInput input) {
        ItemStack meal = ItemStack.EMPTY;
        int wheat = 0;
        int toppings = 0;
        for(var stack : input.items()) {
            if(stack.isEmpty()) continue;
            if(stack.is(MasterForge.MOMS_SPAGHETTI.get())) {
                if(!meal.isEmpty()) return ItemStack.EMPTY;
                meal = stack;
            } else if(stack.is(Items.WHEAT)) {
                wheat++;
            } else {
                int topping = topping(stack);
                if(topping == 0 || (toppings & topping) != 0) return ItemStack.EMPTY;
                toppings |= topping;
            }
        }
        int existing = meal.getOrDefault(MasterForge.SPAGHETTI_TOPPINGS.get(), 0);
        if(meal.isEmpty() || (wheat == 0 && toppings == 0) || wheat > meal.getDamageValue() || (existing & toppings) != 0) return ItemStack.EMPTY;
        var result = meal.copy();
        result.setDamageValue(meal.getDamageValue() - wheat);
        if(toppings != 0) result.set(MasterForge.SPAGHETTI_TOPPINGS.get(), existing | toppings);
        return result;
    }

    private static int topping(ItemStack input) {
        if(input.is(Items.BEETROOT_SOUP)) return SAUCE;
        return input.is(Items.COOKED_BEEF) || input.is(Items.COOKED_CHICKEN)
            || input.is(Items.COOKED_MUTTON) || input.is(Items.COOKED_PORKCHOP) ? MEAT : 0;
    }
}
