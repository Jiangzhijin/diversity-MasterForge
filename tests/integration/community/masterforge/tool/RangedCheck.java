package community.masterforge.tool;

import community.masterforge.MasterForge;
import community.masterforge.parts.PartProduction;
import community.masterforge.station.ToolStationMenu;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.phys.AABB;

import static community.masterforge.tool.ToolPartItem.Kind.*;

public final class RangedCheck {
    private RangedCheck() {}

    public static void run(ServerLevel level, ServerPlayer player) {
        var limb = PartProduction.cut(BOW_LIMB, new ItemStack(Items.OAK_PLANKS, 3));
        var string = PartProduction.cut(BOWSTRING, new ItemStack(Items.STRING));
        var fletching = PartProduction.cut(FLETCHING, new ItemStack(Items.FEATHER, 2));
        check(limb != null && string != null && fletching != null, "ranged parts could not be cut");
        check(PartProduction.cut(BOWSTRING, new ItemStack(Items.OAK_PLANKS, 64)) == null, "wood turned into bowstring");
        check(PartProduction.cut(ARROW_SHAFT, new ItemStack(Items.COBBLESTONE, 64)) == null, "stone turned into an arrow shaft");
        check(PartProduction.cut(BOLT_CORE, new ItemStack(Items.BONE, 64)) == null, "bolt core skipped casting");

        var shortbow = assemble(ToolType.SHORTBOW, limb.part(), MasterForge.part(Material.BONE, BOW_LIMB), string.part());
        var longbow = assemble(ToolType.LONGBOW, limb.part(), MasterForge.part(Material.IRON, BOW_LIMB),
            MasterForge.part(Material.WOOD, LARGE_PLATE), string.part());
        var crossbow = assemble(ToolType.CROSSBOW, MasterForge.part(Material.WOOD, TOUGH_TOOL_ROD),
            MasterForge.part(Material.WOOD, BOW_LIMB), MasterForge.part(Material.WOOD, TOUGH_BINDING), string.part());
        var arrows = assemble(ToolType.ARROW, MasterForge.part(Material.WOOD, ARROW_SHAFT),
            MasterForge.part(Material.IRON, ARROW_HEAD), fletching.part());
        var bolts = assemble(ToolType.BOLT, fletching.part(), MasterForge.boltCore(Material.BRONZE, Material.BONE));
        var shuriken = assemble(ToolType.SHURIKEN, MasterForge.part(Material.WOOD, KNIFE_BLADE),
            MasterForge.part(Material.IRON, KNIFE_BLADE), MasterForge.part(Material.BONE, KNIFE_BLADE), MasterForge.part(Material.FLINT, KNIFE_BLADE));
        check(bolts.get(MasterForge.COMPOSITION.get()).handle() == Material.BONE, "bolt lost shaft material");
        check(shortbow.get(MasterForge.COMPOSITION.get()).binding() == Material.STRING, "bow lost string material");
        check(shuriken.get(MasterForge.COMPOSITION.get()).fourth().orElseThrow() == Material.FLINT, "shuriken lost fourth blade");
        check(((ModularBow)shortbow.getItem()).drawTime(shortbow) < ((ModularBow)longbow.getItem()).drawTime(longbow),
            "shortbow should draw faster than longbow");
        var station = new ToolStationMenu(49, player.getInventory(), ContainerLevelAccess.NULL, false);
        check(!station.clickMenuButton(player, ToolType.CROSSBOW.ordinal() + 1), "crossbow accepted in ordinary station");
        var forge = new ToolStationMenu(50, player.getInventory(), ContainerLevelAccess.NULL, true);
        check(forge.clickMenuButton(player, ToolType.BOLT.ordinal() + 1) && forge.visibleInputCount() == 2, "bolt needs two forge inputs");

        player.setPos(7.5, 130, 7.5);
        player.setXRot(0);
        player.setYRot(0);
        player.setItemSlot(EquipmentSlot.MAINHAND, shortbow);
        player.setItemSlot(EquipmentSlot.OFFHAND, arrows);
        var bow = (ModularBow)shortbow.getItem();
        int before = ModularAmmo.remaining(arrows);
        check(!bow.releaseUsing(shortbow, level, player, 71999) && ModularAmmo.remaining(arrows) == before, "low charge spent ammunition");
        check(bow.releaseUsing(shortbow, level, player, 72000 - bow.drawTime(shortbow))
            && ModularAmmo.remaining(arrows) == before - 1 && shortbow.getDamageValue() == 1, "shortbow fire or wear");
        var projectile = shots(level, player).getFirst();
        check(projectile.tryPickup(player) && ModularAmmo.remaining(arrows) == before, "arrow did not replenish its bundle");
        projectile.discard();
        checkSplitArrows(level, player, shortbow, bow, arrows);
        player.setItemSlot(EquipmentSlot.OFFHAND, arrows);

        player.setItemSlot(EquipmentSlot.MAINHAND, crossbow);
        var launcher = (ModularBow)crossbow.getItem();
        check(!launcher.releaseUsing(crossbow, level, player, 71900), "crossbow took an arrow bundle");
        player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.ARROW, 4));
        check(!launcher.releaseUsing(crossbow, level, player, 71900)
            && player.getOffhandItem().getCount() == 4, "crossbow accepted vanilla arrows");
        player.setItemSlot(EquipmentSlot.OFFHAND, bolts);
        int boltCount = ModularAmmo.remaining(bolts);
        check(launcher.releaseUsing(crossbow, level, player, 72000 - launcher.drawTime(crossbow))
            && ModularAmmo.remaining(bolts) == boltCount - 1 && crossbow.has(DataComponents.CHARGED_PROJECTILES)
            && crossbow.getDamageValue() == 0 && shots(level, player).isEmpty(), "crossbow did not load separately");
        check(!launcher.releaseUsing(crossbow, level, player, 71900)
            && ModularAmmo.remaining(bolts) == boltCount - 1, "loaded crossbow consumed an extra bolt");
        var ops = level.registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
        var saved = ItemStack.CODEC.encodeStart(ops, crossbow).getOrThrow();
        var loaded = ItemStack.CODEC.parse(ops, saved).getOrThrow();
        player.setItemSlot(EquipmentSlot.MAINHAND, loaded);
        check(launcher.use(level, player, InteractionHand.MAIN_HAND).consumesAction()
            && !loaded.has(DataComponents.CHARGED_PROJECTILES) && loaded.getDamageValue() == 1
            && ModularAmmo.remaining(bolts) == boltCount - 1, "reloaded crossbow did not fire exactly once");
        var firedBolt = shots(level, player).stream()
            .filter(shot -> shot.pickup == ModularProjectile.Pickup.ALLOWED).findFirst().orElseThrow();
        check(firedBolt.getPickupItemStackOrigin().is(MasterForge.BOLT.get()), "projectile lost bolt identity");
        shots(level, player).forEach(ModularProjectile::discard);

        int blades = ModularAmmo.remaining(shuriken);
        player.setItemSlot(EquipmentSlot.MAINHAND, shuriken);
        check(shuriken.getItem().use(level, player, InteractionHand.MAIN_HAND).consumesAction()
            && ModularAmmo.remaining(shuriken) == blades - 1
            && shots(level, player).getFirst().getPickupItemStackOrigin().is(MasterForge.SHURIKEN.get()), "shuriken throw or wear");
        shots(level, player).forEach(ModularProjectile::discard);
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        System.out.println("RANGED_CHECK_PASSED: six assemblies, part restrictions, firing, recovery, embossment splitting, and loaded crossbow persistence");
    }

    private static void checkSplitArrows(ServerLevel level, ServerPlayer player, ItemStack shortbow, ModularBow bow, ItemStack arrows) {
        var embossed = Embossment.assemble(CraftingInput.of(6, 1, List.of(arrows,
            MasterForge.part(Material.BONE, ARROW_SHAFT), new ItemStack(MasterForge.GREEN_SLIME_CRYSTAL.get()),
            new ItemStack(MasterForge.BLUE_SLIME_CRYSTAL.get()), new ItemStack(MasterForge.MAGMA_SLIME_CRYSTAL.get()),
            new ItemStack(Items.GOLD_BLOCK))));
        check(!embossed.isEmpty() && embossed.get(MasterForge.COMPOSITION.get()).handle() == Material.WOOD,
            "bone shaft could not emboss wooden arrows without replacing their shaft");
        player.setItemSlot(EquipmentSlot.OFFHAND, embossed);
        boolean sawSplit = false;
        for(int attempt = 0; attempt < 12 && !sawSplit; attempt++) {
            int rounds = ModularAmmo.remaining(embossed);
            int wear = shortbow.getDamageValue();
            check(bow.releaseUsing(shortbow, level, player, 72000 - bow.drawTime(shortbow))
                && ModularAmmo.remaining(embossed) == rounds - 1 && shortbow.getDamageValue() == wear + 1,
                "embossed shot spent extra ammunition or bow durability");
            var fired = shots(level, player);
            sawSplit = fired.size() == 2;
            check(fired.size() >= 1 && fired.size() <= 2
                && fired.stream().filter(shot -> shot.pickup == ModularProjectile.Pickup.ALLOWED).count() == 1,
                "split shot created extra recoverable ammunition");
            fired.stream().filter(shot -> shot.pickup == ModularProjectile.Pickup.ALLOWED).findFirst().orElseThrow().tryPickup(player);
            fired.forEach(ModularProjectile::discard);
        }
        check(sawSplit, "bone shaft embossment never split");
        checkMaterialImpact(level, player);
    }

    private static void checkMaterialImpact(ServerLevel level, ServerPlayer player) {
        var frag = new ToolComposition(Material.BONE, Material.IRON, Material.IRON, java.util.Optional.of(Material.IRON));
        var stars = MasterForge.createTool(frag, ToolType.SHURIKEN);
        check(MaterialTraits.sources(stars, frag).head(Material.BONE), "first shuriken blade lost its head trait");
        var prismarine = MasterForge.createTool(ToolType.ARROW.composition(Material.PRISMARINE, Material.WOOD, Material.FEATHER), ToolType.ARROW);
        prismarine.setDamageValue(36);
        var arrowStack = ModularAmmo.takeShot(prismarine, player, net.minecraft.world.InteractionHand.MAIN_HAND);
        check(arrowStack.get(MasterForge.SHOT_WEAR.get()) == 36, "arrow lost bundle wear at launch");
        var arrow = new ModularProjectile(level, player, arrowStack, Items.BOW.getDefaultInstance());
        var victim = net.minecraft.world.entity.EntityTypes.PIG.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        float health = victim.getHealth();
        check(victim.hurtServer(level, level.damageSources().arrow(arrow, player), 3F), "prismarine arrow did not hit");
        check(Math.abs(health - victim.getHealth() - (3 + 2 * Math.log1p(36D / 72))) < .01,
            "jagged arrow damage did not use the saved bundle wear");
        check(!arrow.getPickupItem().has(MasterForge.SHOT_WEAR.get()), "projectile wear snapshot leaked into a recovered stack");

        var bone = MasterForge.createTool(ToolType.ARROW.composition(Material.BONE, Material.WOOD, Material.FEATHER), ToolType.ARROW);
        var boneArrow = new ModularProjectile(level, player, bone, Items.BOW.getDefaultInstance());
        var other = net.minecraft.world.entity.EntityTypes.PIG.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        check(other.hurtServer(level, level.damageSources().arrow(boneArrow, player), 3F)
            && other.hasEffect(MasterForge.SPLINTERED), "bone arrowhead did not splinter on impact");
    }

    private static List<ModularProjectile> shots(ServerLevel level, ServerPlayer player) {
        return level.getEntitiesOfClass(ModularProjectile.class, new AABB(player.blockPosition()).inflate(3),
            shot -> shot.getOwner() == player);
    }

    private static ItemStack assemble(ToolType type, ItemStack... parts) {
        var result = AssemblyRecipe.assembleAtStation(CraftingInput.of(parts.length, 1, List.of(parts)), type);
        check(result.is(MasterForge.toolItem(type)), "bad assembly for " + type.id);
        return result;
    }

    private static void check(boolean condition, String message) {
        if(!condition) throw new AssertionError(message);
    }
}
