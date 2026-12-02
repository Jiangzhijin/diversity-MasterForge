package community.masterforge;

import community.masterforge.parts.PartProduction;
import community.masterforge.parts.PartStorageEntity;
import community.masterforge.parts.PartTableMenu;
import community.masterforge.tool.Material;
import community.masterforge.tool.ToolPartItem.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;
import community.masterforge.tool.ModularTool;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.CraftingInput;
import java.util.List;
import community.masterforge.tool.RepairRecipe;
import community.masterforge.tool.ToolComposition;
import community.masterforge.tool.ToolModifiers;
import community.masterforge.tool.ToolType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = MasterForge.MOD_ID)
public final class PartProductionCheck {
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel level = event.getServer().overworld();
        if(event.getServer().getTickCount() == 1) {
            for(int x = -1; x <= 1; x++) for(int z = -1; z <= 1; z++) level.setChunkForced(x, z, true);
        }
        if(event.getServer().getTickCount() != 60) return;
        if(Boolean.getBoolean("masterforge.beta.check")) {
            community.masterforge.station.CraftingStationCheck.run(level);
            community.masterforge.smeltery.PublicBetaCheck.run(level);
            event.getServer().halt(false);
            return;
        }
        Player player = FakePlayerFactory.getMinecraft(level);
        BlockPos builderPos = new BlockPos(0, 100, 0);
        BlockPos chestPos = builderPos.east();
        level.setBlockAndUpdate(builderPos, MasterForge.PART_BUILDER.get().defaultBlockState());
        level.setBlockAndUpdate(chestPos, MasterForge.PATTERN_CHEST.get().defaultBlockState());
        player.setPos(0.5, 100, 0.5);

        ItemStack[] materials = {
            new ItemStack(Items.OAK_PLANKS, 2), new ItemStack(Items.COBBLESTONE, 2),
            new ItemStack(Items.FLINT, 2), new ItemStack(Items.BONE, 2),
            new ItemStack(Items.CACTUS, 2), new ItemStack(Items.PAPER, 8), new ItemStack(Items.SPONGE, 2),
            new ItemStack(Items.END_STONE), MasterForge.GREEN_SLIME_CRYSTAL.get().getDefaultInstance(),
            MasterForge.BLUE_SLIME_CRYSTAL.get().getDefaultInstance(), MasterForge.MAGMA_SLIME_CRYSTAL.get().getDefaultInstance()
        };
        Material[] ids = {Material.WOOD, Material.STONE, Material.FLINT, Material.BONE, Material.CACTUS, Material.PAPER, Material.SPONGE, Material.ENDSTONE, Material.SLIME, Material.BLUESLIME, Material.MAGMASLIME};
        for(int i = 0; i < materials.length; i++) {
            for(Kind kind : Kind.values()) {
                if(!kind.supports(ids[i]) || !kind.patternable()) continue;
                PartProduction.Cut cut = PartProduction.cut(kind, materials[i].copyWithCount(64));
                check(cut != null && ItemStack.isSameItemSameComponents(cut.part(), MasterForge.part(ids[i], kind)), "wrong part output");
                check(PartProduction.cut(kind, materials[i].copyWithCount(cut.consumed() - 1)) == null,
                    "accepted less than part cost");
            }
        }
        check(PartProduction.cut(Kind.HEAD, new ItemStack(Items.IRON_INGOT, 2)) == null, "builder accepted iron");
        var recipeManager = event.getServer().getRecipeManager();
        for(String name : List.of("green_slimy_mud", "blue_slimy_mud", "magma_slimy_mud", "expander_width", "expander_height")) {
            check(recipeManager.byKey(ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, name)))
                .isPresent(), "missing material recipe " + name);
        }
        checkMaterialUpgrades(level, (net.minecraft.server.level.ServerPlayer)player);
        checkEmbossment(level, player);
        checkSlimeIsland(level, player);
        community.masterforge.gadget.GadgetCheck.run(level, player);
        community.masterforge.gadget.RackCheck.run(level);
        community.masterforge.gadget.TransportCheck.run(level);
        community.masterforge.gadget.FancyFrameCheck.run(level, player);
        community.masterforge.building.BrownstoneCheck.run(level);
        community.masterforge.smeltery.SpaghettiCheck.run(level, player);
        community.masterforge.gadget.SlimeChannelCheck.run(level);
        community.masterforge.smeltery.MetalFormCheck.run(level);
        player.setPos(0.5, 100, 0.5);
        for(String name : List.of("blank_pattern", "stencil_table", "part_builder", "pattern_chest", "part_chest", "smeltery_controller", "casting_table")) {
            var key = ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, name));
            check(recipeManager.byKey(key).isPresent(), "missing registered recipe: " + name);
        }
        check(recipeManager.byKey(ResourceKey.create(Registries.RECIPE,
            Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "wood_head"))).isEmpty(), "legacy recipe bypassed builder");
        ItemStack damagedPaper = MasterForge.createTool(new ToolComposition(Material.PAPER, Material.WOOD, Material.PAPER), ToolType.PICKAXE);
        damagedPaper.setDamageValue(8);
        ItemStack repaired = new RepairRecipe().assemble(CraftingInput.of(2, 1, List.of(damagedPaper, new ItemStack(Items.PAPER, 64))));
        check(repaired.getDamageValue() == 7, "single repair slot overcounted paper");
        check(!PartStorageEntity.accepts(true, MasterForge.part(Material.BONE, Kind.HEAD)), "pattern chest accepted part");
        check(!PartStorageEntity.accepts(false, MasterForge.pattern(Kind.HEAD)), "part chest accepted pattern");

        ItemStack damagedIron = MasterForge.createTool(new ToolComposition(Material.IRON, Material.IRON, Material.IRON), ToolType.PICKAXE);
        damagedIron.setDamageValue(150);
        var ironKit = MasterForge.part(Material.IRON, Kind.SHARPENING_KIT);
        var wrongKit = MasterForge.part(Material.CACTUS, Kind.SHARPENING_KIT);
        check(new RepairRecipe().assemble(CraftingInput.of(2, 1, List.of(damagedIron, wrongKit))).isEmpty(),
            "wrong kit material was accepted");
        check(new RepairRecipe().assemble(CraftingInput.of(2, 1, List.of(damagedIron, ironKit))).getDamageValue() == 0,
            "matching kit did not repair");
        check(damagedIron.getDamageValue() == 150 && ironKit.getCount() == 1, "repair preview mutated its inputs");
        damagedIron.set(MasterForge.BROKEN.get(), true);
        ItemStack restoredTool = new RepairRecipe().assemble(CraftingInput.of(2, 1, List.of(damagedIron, ironKit)));
        check(!restoredTool.getOrDefault(MasterForge.BROKEN.get(), false), "matching kit did not restore broken tool");

        check(MasterForge.createTool(new ToolComposition(Material.STONE, Material.STONE, Material.STONE), ToolType.PICKAXE)
            .getMaxDamage() == 80, "stone head durability penalty missing");
        ToolComposition oldStoneParts = new ToolComposition(Material.STONE, Material.STONE, Material.STONE);
        ItemStack legacyStone = MasterForge.createTool(oldStoneParts, ToolType.PICKAXE);
        legacyStone.set(DataComponents.MAX_DAMAGE, 100);
        legacyStone.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Old stone pick"));
        legacyStone.setDamageValue(90);
        ((ModularTool) legacyStone.getItem()).inventoryTick(legacyStone, level, player, EquipmentSlot.MAINHAND);
        check(legacyStone.getMaxDamage() == 80 && legacyStone.getDamageValue() == 79
            && legacyStone.getOrDefault(MasterForge.BROKEN.get(), false)
            && legacyStone.getCustomName().getString().equals("Old stone pick"), "legacy stone tool migration lost data");
        ItemStack fractured = MasterForge.createTool(new ToolComposition(Material.IRON, Material.BONE, Material.BONE), ToolType.PICKAXE);
        double extraAttack = fractured.get(DataComponents.ATTRIBUTE_MODIFIERS).compute(Attributes.ATTACK_DAMAGE, 0, EquipmentSlot.MAINHAND);
        check(extraAttack == 5.5, "fractured must contribute 1.5 damage only once");
        ItemStack flint = MasterForge.createTool(new ToolComposition(Material.FLINT, Material.FLINT, Material.FLINT), ToolType.BROADSWORD);
        player.setItemSlot(EquipmentSlot.MAINHAND, flint);
        var naked = EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND);
        var armored = EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND);
        armored.getAttribute(Attributes.ARMOR).setBaseValue(10);
        float before = naked.getHealth();
        naked.hurtServer(level, level.damageSources().playerAttack(player), 4F);
        check(Math.abs(before - naked.getHealth() - 4.4F) < .01F, "flint head bonus missing on actual unarmored damage");
        var armoredControl = EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND);
        armoredControl.getAttribute(Attributes.ARMOR).setBaseValue(10);
        armored.hurtServer(level, level.damageSources().playerAttack(player), 4F);
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        armoredControl.hurtServer(level, level.damageSources().playerAttack(player), 4F);
        check(armored.getArmorValue() > 0 && Math.abs(armored.getHealth() - armoredControl.getHealth()) < .01F,
            "flint bonus bypassed armor condition");
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);

        ItemStack bone = MasterForge.createTool(new ToolComposition(Material.BONE, Material.WOOD, Material.FLINT), ToolType.BROADSWORD);
        player.setItemSlot(EquipmentSlot.MAINHAND, bone);
        var splinterTarget = EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND);
        splinterTarget.hurtServer(level, level.damageSources().playerAttack(player), 2F);
        check(splinterTarget.getEffect(MasterForge.SPLINTERED).getAmplifier() == 0, "first bone hit did not apply splinters");
        splinterTarget.damageCooldownTime = 0;
        float health = splinterTarget.getHealth();
        splinterTarget.hurtServer(level, level.damageSources().playerAttack(player), 2F);
        check(Math.abs(health - splinterTarget.getHealth() - 2.4F) < .01F, "repeat bone hit did not gain splinter damage");
        check(splinterTarget.getEffect(MasterForge.SPLINTERED).getAmplifier() == 1, "second bone hit did not stack");
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);

        ItemStack magnet = MasterForge.createTool(new ToolComposition(Material.IRON, Material.WOOD, Material.WOOD), ToolType.PICKAXE);
        player.setItemSlot(EquipmentSlot.MAINHAND, magnet);
        var magnetTarget = EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND);
        magnetTarget.hurtServer(level, level.damageSources().playerAttack(player), 2F);
        var magnetic = player.getEffect(MasterForge.MAGNETIC);
        check(magnetic != null && magnetic.getAmplifier() == 1, "iron head did not grant magnetism");
        ItemEntity drop = new ItemEntity(level, player.getX() + 1.5, player.getY(), player.getZ(), new ItemStack(Items.STICK));
        drop.setDeltaMovement(Vec3.ZERO);
        check(level.addFreshEntity(drop), "magnetic drop fixture could not spawn");
        MasterForge.MAGNETIC.value().applyEffectTick(level, player, 1);
        check(drop.getDeltaMovement().x < -0.06, "magnetism did not accelerate drop toward the player");
        drop.discard();

        ToolComposition spongeParts = new ToolComposition(Material.IRON, Material.WOOD, Material.SPONGE);
        ItemStack sponge = MasterForge.createTool(spongeParts, ToolType.PICKAXE);
        ModularTool spongeTool = (ModularTool) sponge.getItem();
        spongeTool.inventoryTick(sponge, level, player, EquipmentSlot.MAINHAND);
        var silk = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH);
        check(sponge.getEnchantments().getLevel(silk) == 1, "sponge did not grant silk touch");
        var stoneDrops = Block.getDrops(Blocks.STONE.defaultBlockState(), level, builderPos, null, player, sponge);
        check(stoneDrops.stream().anyMatch(stack -> stack.is(Items.STONE)), "sponge tool did not collect intact stone");
        player.setItemSlot(EquipmentSlot.MAINHAND, sponge);
        var unharmed = EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND);
        float fullHealth = unharmed.getHealth();
        unharmed.hurtServer(level, level.damageSources().playerAttack(player), 2F);
        check(unharmed.getHealth() == fullHealth, "sponge tool damaged its target");
        var noSponge = new ToolComposition(Material.IRON, Material.WOOD, Material.WOOD);
        MasterForge.applyComposition(sponge, noSponge);
        spongeTool.inventoryTick(sponge, level, player, EquipmentSlot.MAINHAND);
        check(sponge.getEnchantments().getLevel(silk) == 0, "sponge-granted enchantment outlived the sponge part");
        ItemStack enchanted = MasterForge.createTool(spongeParts, ToolType.PICKAXE);
        enchanted.enchant(silk, 1);
        spongeTool.inventoryTick(enchanted, level, player, EquipmentSlot.MAINHAND);
        MasterForge.applyComposition(enchanted, noSponge);
        spongeTool.inventoryTick(enchanted, level, player, EquipmentSlot.MAINHAND);
        check(enchanted.getEnchantments().getLevel(silk) == 1, "player's existing enchantment was discarded");
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);

        ItemStack cactus = MasterForge.createTool(new ToolComposition(Material.CACTUS, Material.CACTUS, Material.WOOD), ToolType.BROADSWORD);
        player.setItemSlot(EquipmentSlot.MAINHAND, cactus);
        var attacker = EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND);
        attacker.getAttribute(Attributes.ARMOR).setBaseValue(20);
        float attackerHealth = attacker.getHealth();
        ((net.minecraft.server.level.ServerPlayer) player).connection.markClientLoaded();
        player.setPermanentlyInvulnerable(false);
        player.getAbilities().invulnerable = false;
        check(player.hurtServer(level, level.damageSources().mobAttack(attacker), 2F), "defender did not accept attack");
        player.setPermanentlyInvulnerable(true);
        check(attackerHealth - attacker.getHealth() > 2F, "cactus retaliation did not bypass armor");
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);

        PartTableMenu stencil = new PartTableMenu(1, player.getInventory(), ContainerLevelAccess.NULL, true);
        stencil.getSlot(0).set(new ItemStack(MasterForge.BLANK_PATTERN.get(), 2));
        check(!stencil.clickMenuButton(player, -1) && !stencil.clickMenuButton(player, Kind.values().length), "accepted invalid button");
        check(stencil.clickMenuButton(player, Kind.AXE_HEAD.ordinal()), "valid stencil rejected");
        stencil.clicked(1, 0, ContainerInput.PICKUP, player);
        check(ItemStack.isSameItemSameComponents(stencil.getCarried(), MasterForge.pattern(Kind.AXE_HEAD)), "stencil pickup failed");
        check(stencil.getSlot(0).getItem().getCount() == 1, "blank pattern consumption wrong");
        stencil.setCarried(ItemStack.EMPTY);
        stencil.getSlot(0).set(MasterForge.pattern(Kind.AXE_HEAD));
        check(stencil.getSlot(0).mayPlace(MasterForge.pattern(Kind.AXE_HEAD))
            && stencil.clickMenuButton(player, Kind.SHARD.ordinal()), "reusable stencil could not be reshaped");
        stencil.clicked(1, 0, ContainerInput.PICKUP, player);
        check(stencil.getCarried().is(MasterForge.pattern(Kind.SHARD).getItem()) && stencil.getSlot(0).getItem().isEmpty(),
            "reshaping did not consume exactly one pattern");
        var halfStone = PartProduction.cut(Kind.SHARD, Items.COBBLESTONE.getDefaultInstance());
        check(halfStone != null && halfStone.consumed() == 1
            && ItemStack.isSameItemSameComponents(halfStone.part(), halfStone.offcutStack())
            && PartProduction.stock(halfStone.part()).units() == PartProduction.UNITS_PER_SHARD,
            "one cobblestone must yield two half-unit stone shards");
        check(PartProduction.cut(Kind.BINDING, halfStone.part().copyWithCount(2)).consumed() == 2,
            "two stone shards did not provide one full material");

        var access = ContainerLevelAccess.create(level, builderPos);
        PartTableMenu builder = new PartTableMenu(2, player.getInventory(), access, false);
        builder.getSlot(0).set(MasterForge.pattern(Kind.HEAD));
        builder.getSlot(1).set(new ItemStack(Items.COBBLESTONE, 5));
        builder.clicked(2, 0, ContainerInput.PICKUP, player);
        check(ItemStack.isSameItemSameComponents(builder.getCarried(), MasterForge.part(Material.STONE, Kind.HEAD)), "builder pickup failed");
        check(builder.getSlot(0).hasItem() && builder.getSlot(1).getItem().getCount() == 3, "builder consumed wrong input");
        check(!builder.quickMoveStack(player, 2).isEmpty() && builder.getSlot(1).getItem().getCount() == 1,
            "shift-click did not consume exactly one recipe");
        check(!builder.getSlot(2).hasItem() && builder.quickMoveStack(player, 2).isEmpty(), "craft below cost");

        var chest = (PartStorageEntity) level.getBlockEntity(chestPos);
        chest.setItem(4, MasterForge.pattern(Kind.WIDE_GUARD));
        var restored = (PartStorageEntity) BlockEntity.loadStatic(chestPos, chest.getBlockState(),
            chest.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
        check(restored != null && ItemStack.isSameItemSameComponents(restored.getItem(4), chest.getItem(4)),
            "pattern not retained in block entity save");
        builder.getSlot(0).set(ItemStack.EMPTY);
        builder.getSlot(1).set(new ItemStack(Items.BONE, 2));
        check(builder.clickMenuButton(player, Kind.WIDE_GUARD.ordinal()), "stored pattern not recognized");
        check(builder.getSlot(2).hasItem(), "stored pattern did not produce output");
        check(!builder.quickMoveStack(player, 2).isEmpty() && chest.getItem(4).getCount() == 1
            && builder.getSlot(1).getItem().getCount() == 1, "borrowed pattern was consumed or material cost wrong");

        var chestDrops = Block.getDrops(chest.getBlockState(), level, chestPos, chest, player,
            Items.IRON_AXE.getDefaultInstance());
        check(chestDrops.size() == 1 && chestDrops.getFirst().getMaxStackSize() == 1,
            "a packed chest must drop exactly one unstackable item");
        var movedChest = new PartStorageEntity(chestPos.above(), chest.getBlockState());
        movedChest.applyComponentsFromItemStack(chestDrops.getFirst());
        check(ItemStack.isSameItemSameComponents(movedChest.getItem(4), chest.getItem(4)),
            "replacing a packed chest did not restore the original item and slot");
        var nearbyDrops = new net.minecraft.world.phys.AABB(chestPos).inflate(1);
        int countBeforeRemoving = level.getEntitiesOfClass(ItemEntity.class, nearbyDrops).size();
        level.setBlockAndUpdate(chestPos, Blocks.AIR.defaultBlockState());
        check(level.getEntitiesOfClass(ItemEntity.class, nearbyDrops).size() == countBeforeRemoving,
            "chest dropped a second copy of its stored pattern");
        level.setBlockAndUpdate(chestPos, chest.getBlockState());
        chest = (PartStorageEntity) level.getBlockEntity(chestPos);
        chest.applyComponentsFromItemStack(chestDrops.getFirst());

        builder.getSlot(0).set(MasterForge.pattern(Kind.HEAD));
        builder.getSlot(1).set(new ItemStack(Items.PAPER, 9));
        check(!builder.quickMoveStack(player, 2).isEmpty() && builder.getSlot(1).getItem().getCount() == 1,
            "paper recipe did not consume eight sheets");
        builder.getSlot(0).set(ItemStack.EMPTY);
        builder.getSlot(1).set(new ItemStack(Items.BONE, 1));
        check(builder.getSlot(2).hasItem(), "stored pattern did not resume after direct pattern removed");
        var otherBuilder = new PartTableMenu(3, player.getInventory(), access, false);
        otherBuilder.getSlot(1).set(new ItemStack(Items.BONE, 1));
        check(otherBuilder.clickMenuButton(player, Kind.WIDE_GUARD.ordinal()) && otherBuilder.getSlot(2).hasItem(),
            "second menu cannot use stored pattern");
        chest.setItem(4, ItemStack.EMPTY);
        check(!otherBuilder.getSlot(2).mayPickup(player), "second menu accepted stale output");
        check(!builder.getSlot(2).mayPickup(player) && builder.quickMoveStack(player, 2).isEmpty(), "stale output could be taken");
        builder.broadcastChanges();
        check(!builder.getSlot(2).hasItem(), "stale output not cleared");

        builder.getSlot(0).set(MasterForge.pattern(Kind.HANDLE));
        builder.getSlot(1).set(new ItemStack(Items.OAK_LOG));
        check(!builder.quickMoveStack(player, 2).isEmpty() && builder.getSlot(1).getItem().isEmpty(), "log did not consume one item");
        int offcuts = player.getInventory().getNonEquipmentItems().stream()
            .filter(stack -> stack.is(MasterForge.WOOD_SHARD.get())).mapToInt(ItemStack::getCount).sum();
        check(offcuts == 6, "one log should return six half-unit offcuts after cutting a handle");
        var recycled = PartProduction.cut(Kind.HEAD, new ItemStack(MasterForge.WOOD_SHARD.get(), 4));
        check(recycled != null && recycled.consumed() == 4 && recycled.offcuts() == 0, "offcut conversion is incorrect");
        check(PartProduction.cut(Kind.BINDING, new ItemStack(Items.STICK, 2)).consumed() == 2, "stick cost incorrect");

        for(int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            player.getInventory().setItem(slot, new ItemStack(Items.DIRT, 64));
        }
        builder.getSlot(0).set(MasterForge.pattern(Kind.HANDLE));
        builder.getSlot(1).set(new ItemStack(Items.BONE));
        check(builder.getSlot(2).hasItem(), "fixture lacks output");
        check(builder.quickMoveStack(player, 2).isEmpty() && builder.getSlot(1).getItem().getCount() == 1,
            "full inventory consumed material");
        level.setBlock(builderPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        check(!builder.stillValid(player), "removed table left menu valid");
        var direct = new PartTableMenu(4, player.getInventory(), ContainerLevelAccess.NULL, false);
        direct.getSlot(0).set(new ItemStack(MasterForge.BLANK_PATTERN.get(), 2));
        direct.getSlot(1).set(new ItemStack(Items.COBBLESTONE, 2));
        check(direct.clickMenuButton(player, Kind.BINDING.ordinal()), "blank template cannot select binding");
        direct.clicked(2, 0, ContainerInput.PICKUP, player);
        check(direct.getCarried().is(MasterForge.part(Material.STONE, Kind.BINDING).getItem())
            && direct.getSlot(0).getItem().getCount() == 1 && direct.getSlot(1).getItem().getCount() == 1,
            "direct builder material and template costs");
        var station = new community.masterforge.station.ToolStationMenu(6, player.getInventory());
        station.getSlot(0).set(MasterForge.part(Material.WOOD, Kind.HEAD));
        station.getSlot(1).set(MasterForge.part(Material.WOOD, Kind.HANDLE));
        station.getSlot(2).set(MasterForge.part(Material.WOOD, Kind.BINDING));
        check(station.clickMenuButton(player, ToolType.AXE.ordinal() + 1) && !station.getSlot(station.inputCount()).hasItem(), "axe mode accepted pickaxe parts");
        check(station.clickMenuButton(player, ToolType.PICKAXE.ordinal() + 1) && station.getSlot(station.inputCount()).getItem().is(MasterForge.PICKAXE.get()),
            "pickaxe mode did not produce the selected tool");
        station.setToolName("Test pickaxe");
        check(station.getSlot(station.inputCount()).getItem().getHoverName().getString().equals("Test pickaxe"), "station name not reflected");
        check(station.getSlot(0).x == 15 && station.getSlot(1).y == 22, "source slot coordinates not applied");
        level.setBlockAndUpdate(builderPos, MasterForge.PART_BUILDER.get().defaultBlockState());
        level.setBlockAndUpdate(builderPos.west(), MasterForge.TOOL_STATION.get().defaultBlockState());
        var tabs = community.masterforge.station.StationTabs.mask(access);
        check((tabs & 14) == 14, "adjacent builder, tool station and template chest were not linked");
        checkForge(level, (net.minecraft.server.level.ServerPlayer) player);
        community.masterforge.station.CraftingStationCheck.run(level);
        community.masterforge.tool.RangedCheck.run(level, (net.minecraft.server.level.ServerPlayer) player);
        checkModifiers(level, player);
        var damagedWood = MasterForge.createTool(ToolType.PICKAXE.composition(Material.WOOD, Material.WOOD, Material.WOOD), ToolType.PICKAXE);
        damagedWood.setDamageValue(30);
        var offcut = MasterForge.WOOD_SHARD.get().getDefaultInstance();
        var repairShards = new community.masterforge.tool.RepairRecipe().assemble(
            net.minecraft.world.item.crafting.CraftingInput.of(3, 1, java.util.List.of(damagedWood, offcut, offcut)));
        var repairPlank = new community.masterforge.tool.RepairRecipe().assemble(
            net.minecraft.world.item.crafting.CraftingInput.of(2, 1, java.util.List.of(damagedWood, Items.OAK_PLANKS.getDefaultInstance())));
        check(!repairShards.isEmpty() && repairShards.getDamageValue() == repairPlank.getDamageValue(),
            "wooden offcut repair did not preserve the shared part stock units");

        var unmodified = MasterForge.createTool(ToolType.PICKAXE.composition(Material.IRON, Material.WOOD, Material.WOOD), ToolType.PICKAXE);
        var rawGlow = net.minecraft.world.item.crafting.CraftingInput.of(4, 1, java.util.List.of(unmodified,
            Items.GLOWSTONE_DUST.getDefaultInstance(), Items.ENDER_EYE.getDefaultInstance(), Items.GLOWSTONE_DUST.getDefaultInstance()));
        var rawBlast = net.minecraft.world.item.crafting.CraftingInput.of(4, 1, java.util.List.of(unmodified,
            Items.TNT.getDefaultInstance(), Items.TNT.getDefaultInstance(), Items.TNT.getDefaultInstance()));
        check(ToolModifiers.of(ToolModifiers.assemble(rawGlow)).points(ToolModifiers.Upgrade.GLOWING) == 1
            && ToolModifiers.of(ToolModifiers.assemble(rawBlast)).points(ToolModifiers.Upgrade.BLASTING) == 1,
            "original raw ingredients did not apply Glowing or Blasting");
        community.masterforge.smeltery.CastingCheck.run(level);
        community.masterforge.smeltery.NonmetalCastingCheck.run(level);
        community.masterforge.smeltery.SearedFurnaceCheck.run(level);
        community.masterforge.smeltery.TinkerTankCheck.run(level);
        community.masterforge.smeltery.MaximumSmelteryCheck.run(level, player);
        System.out.println("PART_PRODUCTION_CHECK_PASSED: part outputs, costs, crafting clicks, save/load, invalidation");
        if(!community.masterforge.smeltery.FoundrySoakCheck.enabled()) event.getServer().halt(false);
    }

    private static void checkForge(ServerLevel level, net.minecraft.server.level.ServerPlayer player) {
        var forge = new community.masterforge.station.ToolStationMenu(20, player.getInventory(), ContainerLevelAccess.NULL, true);
        var station = new community.masterforge.station.ToolStationMenu(21, player.getInventory());
        int hammerMode = ToolType.HAMMER.ordinal() + 1;
        check(!station.clickMenuButton(player, hammerMode), "ordinary station allowed hammer mode");
        check(forge.clickMenuButton(player, hammerMode) && forge.visibleInputCount() == 4, "forge did not expose four slots");
        forge.getSlot(0).set(MasterForge.part(Material.WOOD, Kind.TOUGH_TOOL_ROD).copyWithCount(2));
        forge.getSlot(1).set(MasterForge.part(Material.IRON, Kind.HAMMER_HEAD));
        forge.getSlot(2).set(MasterForge.part(Material.BRONZE, Kind.LARGE_PLATE));
        check(!forge.getSlot(forge.inputCount()).hasItem(), "hammer crafted with three parts");
        forge.getSlot(3).set(MasterForge.part(Material.STONE, Kind.LARGE_PLATE));
        forge.setToolName("Forge fixture");
        check(forge.clickMenuButton(player, ToolType.PICKAXE.ordinal() + 1) && !forge.getSlot(3).isActive(), "fourth slot did not hide");
        forge.clicked(3, 0, ContainerInput.PICKUP, player);
        check(forge.getCarried().isEmpty(), "hidden slot accepted direct click");
        check(forge.clickMenuButton(player, hammerMode), "could not return to hammer");
        check(forge.quickMoveStack(player, forge.inputCount()).isEmpty() && forge.getSlot(1).hasItem() && forge.getSlot(3).hasItem(),
            "failed shift-click with a full inventory consumed forge parts");
        forge.clicked(forge.inputCount(), 0, ContainerInput.PICKUP, player);
        ItemStack hammer = forge.getCarried();
        check(hammer.is(MasterForge.HAMMER.get()) && hammer.getHoverName().getString().equals("Forge fixture"), "forge result incorrect");
        check(forge.getSlot(0).getItem().getCount() == 1 && !forge.getSlot(1).hasItem()
            && !forge.getSlot(2).hasItem() && !forge.getSlot(3).hasItem(), "forge did not spend one of each part");
        var composition = hammer.get(MasterForge.COMPOSITION.get());
        check(composition.fourth().orElseThrow() == Material.STONE && composition.binding() == Material.BRONZE,
            "the two plates were not distinct");
        var ops = level.registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
        var saved = ItemStack.CODEC.encodeStart(ops, hammer).getOrThrow();
        check(ItemStack.CODEC.parse(ops, saved).getOrThrow().get(MasterForge.COMPOSITION.get()).equals(composition),
            "second plate did not survive save/load");
        hammer.setDamageValue(100);
        var repair = new RepairRecipe().assemble(CraftingInput.of(2, 1, List.of(hammer, new ItemStack(Items.COBBLESTONE))));
        check(!repair.isEmpty() && repair.getDamageValue() < 100, "secondary plate material did not repair hammer");
        var changed = community.masterforge.tool.PartReplacement.assemble(CraftingInput.of(4, 1,
            List.of(hammer, ItemStack.EMPTY, ItemStack.EMPTY, MasterForge.part(Material.COPPER, Kind.LARGE_PLATE))));
        check(!changed.isEmpty() && changed.get(MasterForge.COMPOSITION.get()).fourth().orElseThrow() == Material.COPPER
            && changed.get(MasterForge.COMPOSITION.get()).binding() == Material.BRONZE, "second plate replacement incorrect");

        // Use a non-random plate for the exact wear assertion.
        MasterForge.applyComposition(hammer, composition.replace(2, Material.STONE));
        player.setItemSlot(EquipmentSlot.MAINHAND, hammer);
        BlockPos target = new BlockPos(0, 102, 2);
        player.setPos(.5, 100, .5);
        for(int x = -1; x <= 1; x++) for(int y = -1; y <= 1; y++) {
            level.setBlockAndUpdate(target.offset(x, y, 0), Blocks.STONE.defaultBlockState());
        }
        BlockPos hard = target.offset(1, 1, 0);
        level.setBlockAndUpdate(hard, Blocks.OBSIDIAN.defaultBlockState());
        var action = net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock.Action.START;
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock(
            player, target, net.minecraft.core.Direction.NORTH, action));
        check(player.gameMode.destroyBlock(target), "could not harvest hammer fixture");
        for(int x = -1; x <= 1; x++) for(int y = -1; y <= 1; y++) {
            BlockPos checkPos = target.offset(x, y, 0);
            if(!checkPos.equals(hard)) check(level.isEmptyBlock(checkPos), "hammer skipped " + checkPos);
        }
        check(level.getBlockState(hard).is(Blocks.OBSIDIAN), "hammer broke unharvestable obsidian");
        check(hammer.getDamageValue() == 108, "hammer durability should account for eight blocks");
        checkForgeBases(level, player);
        checkForgeTools(level, player);
        checkMeleeTools(level, player);
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        System.out.println("FORGE_CHECK_PASSED: gated assembly, consumption, saved plates, repair, replacement and 3-by-3 mining");
    }

    private static void checkEmbossment(ServerLevel level, Player player) {
        var parts = new ToolComposition(Material.IRON, Material.WOOD, Material.WOOD);
        var tool = MasterForge.createTool(parts, ToolType.BROADSWORD);
        tool.setDamageValue(10);
        var menu = new community.masterforge.station.ToolStationMenu(32, player.getInventory());
        menu.getSlot(0).set(tool);
        menu.getSlot(1).set(MasterForge.part(Material.BONE, Kind.SWORD_BLADE));
        var reagents = community.masterforge.tool.Embossment.ingredients();
        for(int i = 0; i < reagents.size() - 1; i++) menu.getSlot(i + 2).set(new ItemStack(reagents.get(i), 2));
        check(!menu.getSlot(menu.inputCount()).hasItem(), "embossment accepted missing gold block");
        menu.getSlot(5).set(new ItemStack(reagents.getLast(), 2));
        var preview = menu.getSlot(menu.inputCount()).getItem();
        check(preview.has(MasterForge.EMBOSSMENT.get()) && !tool.has(MasterForge.EMBOSSMENT.get()), "embossment preview mutated source");
        check(parts.equals(preview.get(MasterForge.COMPOSITION.get())) && preview.getDamageValue() == 10
            && preview.getMaxDamage() == tool.getMaxDamage(), "embossment changed base parts, durability or wear");
        menu.clicked(menu.inputCount(), 0, ContainerInput.PICKUP, player);
        var result = menu.getCarried();
        check(result.has(MasterForge.EMBOSSMENT.get()) && menu.getSlot(0).getItem().isEmpty() && menu.getSlot(1).getItem().isEmpty(),
            "taking embossment did not consume tool and donor");
        for(int i = 2; i < 6; i++) check(menu.getSlot(i).getItem().getCount() == 1, "embossment spent wrong reagent count");
        menu.setCarried(ItemStack.EMPTY);
        menu.getSlot(0).set(result);
        menu.getSlot(1).set(MasterForge.part(Material.CACTUS, Kind.SWORD_BLADE));
        check(!menu.getSlot(menu.inputCount()).hasItem(), "tool accepted a second embossment");

        var changed = community.masterforge.tool.PartReplacement.assemble(CraftingInput.of(2, 1,
            List.of(result, MasterForge.part(Material.COPPER, Kind.SWORD_BLADE))));
        var ops = level.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
        var saved = ItemStack.CODEC.encodeStart(ops, changed).getOrThrow();
        var restored = ItemStack.CODEC.parse(ops, saved).getOrThrow();
        check(restored.get(MasterForge.EMBOSSMENT.get()).material() == Material.BONE
            && restored.get(MasterForge.COMPOSITION.get()).head() == Material.COPPER, "swap or save erased embossment");
        player.setItemSlot(EquipmentSlot.MAINHAND, restored);
        var target = EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND);
        check(target.hurtServer(level, level.damageSources().playerAttack(player), 2F)
            && target.hasEffect(MasterForge.SPLINTERED), "embossed head trait did not trigger in combat");
        target.discard();
        System.out.println("EMBOSSMENT_CHECK_PASSED: six-slot recipe, tool stats, one-time limit, wear, replacement, save and combat");
    }

    private static void checkSlimeIsland(ServerLevel level, Player player) {
        var lookup = level.registryAccess().lookupOrThrow(Registries.FEATURE);
        var key = ResourceKey.create(Registries.FEATURE, Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "slime_island"));
        var island = lookup.getOrThrow(key).value();
        var origin = new BlockPos(0, 178, 224);
        var generator = level.getChunkSource().getGenerator();
        check(island.place(level, generator, net.minecraft.util.RandomSource.create(47), origin), "slime island did not generate in open air");
        check(level.getBlockState(origin.offset(8, 0, 8)).is(MasterForge.SLIMY_SOIL.get()), "slime island surface missing");
        check(level.getBlockState(origin.offset(8, -1, 8)).getBlock() instanceof net.minecraft.world.level.block.SlimeBlock,
            "colored gel layer missing");
        check(level.getBlockState(origin.offset(6, 5, 8)).is(MasterForge.PURPLE_SLIME_FOLIAGE.get()), "purple canopy missing");
        check(!island.place(level, generator, net.minecraft.util.RandomSource.create(47), origin), "island replaced existing blocks");
        var islandPlant = BlockPos.betweenClosedStream(origin.offset(2, 1, 2), origin.offset(14, 1, 14))
            .filter(pos -> level.getBlockState(pos).getBlock() instanceof community.masterforge.world.SlimyPlantBlock)
            .findFirst().orElseThrow(() -> new AssertionError("slime island has no tall plants"));
        var plant = level.getBlockState(islandPlant);
        check(plant.canSurvive(level, islandPlant) && !plant.canSurvive(level, origin.above(12)),
            "slime plant accepted ordinary soil");
        check(Block.getDrops(plant, level, islandPlant, null, player, ItemStack.EMPTY).isEmpty()
            && Block.getDrops(plant, level, islandPlant, null, player, new ItemStack(Items.SHEARS)).getFirst().is(plant.getBlock().asItem()),
            "slime plant should be harvested with shears");
        var pool = origin.offset(8, 0, 7);
        var fluid = level.getFluidState(pool);
        var material = community.masterforge.smeltery.MoltenFluids.metal(fluid.getType());
        check(fluid.isSource() && community.masterforge.smeltery.MoltenFluids.isIslandSlime(material), "island did not contain a genuine slime fluid source");
        var liquid = (net.minecraft.world.level.block.LiquidBlock)level.getBlockState(pool).getBlock();
        var bucket = liquid.pickupBlock(player, level, pool, level.getBlockState(pool));
        check(bucket.getItem() instanceof net.minecraft.world.item.BucketItem && level.getFluidState(pool).isEmpty(),
            "could not pick up the slime source");
        check(((net.minecraft.world.item.BucketItem)bucket.getItem()).emptyContents(player, level, pool, null, bucket)
            && level.getFluidState(pool).getType() == fluid.getType(), "bucket did not restore the exact slime source");
        var magmaKey = ResourceKey.create(Registries.FEATURE,
            Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "magma_slime_island"));
        var magma = lookup.getOrThrow(magmaKey).value();
        var magmaOrigin = origin.offset(40, 0, 0);
        check(magma.place(level, generator, net.minecraft.util.RandomSource.create(19), magmaOrigin)
            && level.getFluidState(magmaOrigin.offset(8, 0, 7)).is(net.minecraft.world.level.material.Fluids.LAVA),
            "magma island failed to generate a contained lava pool");
        var spawn = new net.neoforged.neoforge.event.level.LevelEvent.PotentialSpawns(level,
            net.minecraft.world.entity.MobCategory.MONSTER, origin.offset(8, 1, 8), net.minecraft.util.random.WeightedList.of());
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(spawn);
        check(spawn.getSpawnerDataList().stream().anyMatch(entry -> entry.value().type() == MasterForge.BLUE_SLIME.get()),
            "generated slimy soil did not add blue slime to the island spawn table");
        checkSlimeTree(level, origin.offset(4, 0, 29), MasterForge.BLUE_SLIME_SAPLING.get(),
            MasterForge.SLIMY_DIRT.get(), MasterForge.CONGEALED_BLUE_SLIME_BLOCK.get(), MasterForge.BLUE_SLIME_FOLIAGE.get());
        checkSlimeTree(level, origin.offset(10, 0, 29), MasterForge.PURPLE_SLIME_SAPLING.get(),
            MasterForge.SLIMY_SOIL.get(), MasterForge.CONGEALED_PURPLE_SLIME_BLOCK.get(), MasterForge.PURPLE_SLIME_FOLIAGE.get());
        checkSlimeTree(level, origin.offset(16, 0, 29), MasterForge.MAGMA_SLIME_SAPLING.get(),
            MasterForge.MAGMA_SLIMY_DIRT.get(), MasterForge.CONGEALED_MAGMA_SLIME_BLOCK.get(), MasterForge.ORANGE_SLIME_FOLIAGE.get());
        var nursery = new BlockPos(-5, 184, 6);
        var soil = MasterForge.SLIMY_SOIL.get();
        level.setBlockAndUpdate(nursery, soil.defaultBlockState());
        var random = net.minecraft.util.RandomSource.create(53);
        soil.performBonemeal(level, random, nursery, soil.defaultBlockState(),
            net.minecraft.world.level.block.BonemealSource.INTERACTION);
        check(level.getBlockState(nursery.above()).getBlock() instanceof community.masterforge.world.SlimyPlantBlock,
            "bone meal did not regrow a slimy plant");
        var anchor = nursery.above(10);
        level.setBlockAndUpdate(anchor, MasterForge.BLUE_SLIME_FOLIAGE.get().defaultBlockState()
            .setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
        var tip = anchor.below();
        var vine = MasterForge.BLUE_SLIME_VINE.get().defaultBlockState()
            .setValue(net.minecraft.world.level.block.VineBlock.UP, true);
        level.setBlockAndUpdate(tip, vine);
        for(int segment = 0; segment < 4; segment++) {
            var end = tip.below(segment);
            for(int attempt = 0; attempt < 40; attempt++) level.getBlockState(end).randomTick(level, end, random);
        }
        check(level.getBlockState(tip.below(3)).is(vine.getBlock()) && level.getBlockState(tip.below(4)).isAir(),
            "hanging slime vine did not grow downward to its length limit");
        level.setBlockAndUpdate(anchor, Blocks.AIR.defaultBlockState());
        check(level.getBlockState(tip).isAir(), "hanging slime vine remained after its support was removed");
        var blue = MasterForge.BLUE_SLIME_VINE_ITEM.get().getDefaultInstance();
        var purple = MasterForge.PURPLE_SLIME_FOLIAGE_ITEM.get().getDefaultInstance();
        check(PartProduction.cut(Kind.BOWSTRING, blue).part().is(MasterForge.part(Material.SLIMEVINE_BLUE, Kind.BOWSTRING).getItem()),
            "slime vine did not produce a bowstring");
        check(PartProduction.cut(Kind.FLETCHING, purple.copyWithCount(4)).part().is(MasterForge.part(Material.SLIMELEAF_PURPLE, Kind.FLETCHING).getItem()),
            "slime foliage did not produce fletching");
        var slime = MasterForge.BLUE_SLIME.get().create(level, EntitySpawnReason.COMMAND);
        slime.setSize(2, true);
        check(slime.getMaxHealth() == 4F, "blue slime attribute registration failed");
        System.out.println("SLIME_ISLAND_CHECK_PASSED: both island variants, bucketable pooled fluids, spawn entries and all three renewable trees");
    }

    private static void checkSlimeTree(ServerLevel world, BlockPos position,
            community.masterforge.world.SlimeSaplingBlock sapling, Block soil, Block trunk, Block foliage) {
        var random = net.minecraft.util.RandomSource.create(position.asLong());
        var initial = sapling.defaultBlockState();
        check(!initial.canSurvive(world, position), "slime sapling survived without slime soil");
        world.setBlockAndUpdate(position.below(), soil.defaultBlockState());
        world.setBlockAndUpdate(position, initial);
        check(initial.canSurvive(world, position), "slime sapling rejected the correct soil");
        sapling.advanceTree(world, position, initial, random);
        var ready = world.getBlockState(position);
        check(ready.getValue(net.minecraft.world.level.block.SaplingBlock.STAGE) == 1, "sapling did not advance");
        world.setBlockAndUpdate(position.above(), Blocks.OBSIDIAN.defaultBlockState());
        sapling.advanceTree(world, position, ready, random);
        check(world.getBlockState(position).equals(ready) && world.getBlockState(position.above()).is(Blocks.OBSIDIAN),
            "obstructed slime tree destroyed blocks or its sapling");
        world.setBlockAndUpdate(position.above(), Blocks.AIR.defaultBlockState());
        sapling.advanceTree(world, position, ready, random);
        check(world.getBlockState(position).is(trunk) && world.getBlockState(position.above(4)).is(foliage)
            && world.getBlockState(position.above(4)).getValue(net.minecraft.world.level.block.LeavesBlock.DISTANCE) < 7,
            "grown slime tree lacks the expected canopy or trunk");
        var leaf = world.getBlockState(position.above(4));
        var clipped = Block.getDrops(leaf, world, position.above(4), null, null, new ItemStack(Items.SHEARS));
        check(clipped.stream().anyMatch(stack -> stack.is(foliage.asItem())), "shears did not harvest slime foliage");
    }

    private static void checkMaterialUpgrades(ServerLevel level, net.minecraft.server.level.ServerPlayer player) {
        var endstone = MasterForge.createTool(new ToolComposition(Material.ENDSTONE, Material.WOOD, Material.WOOD), ToolType.BROADSWORD);
        player.setItemSlot(EquipmentSlot.MAINHAND, endstone);
        var enderman = EntityTypes.ENDERMAN.create(level, EntitySpawnReason.COMMAND);
        check(enderman != null, "missing enderman fixture");
        enderman.setPos(player.getX(), player.getY(), player.getZ() + 1);
        check(enderman.hurtServer(level, level.damageSources().playerAttack(player), 2F), "endstone hit missed");
        check(enderman.hasEffect(MasterForge.ENDERFERENCE), "enderman did not receive teleport suppression");
        var teleport = new net.neoforged.neoforge.event.entity.EntityTeleportEvent.EnderEntity(enderman, 0, 100, 0);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(teleport);
        check(teleport.isCanceled(), "affected enderman could teleport");
        enderman.discard();

        var ammo = MasterForge.createTool(ToolType.ARROW.composition(Material.IRON, Material.WOOD, Material.FEATHER), ToolType.ARROW);
        var fins = new ItemStack(Items.COD);
        check(ToolModifiers.assemble(CraftingInput.of(2, 1, List.of(ammo, fins))).isEmpty(), "fins accepted one fish");
        check(ToolModifiers.assemble(CraftingInput.of(3, 1, List.of(endstone, fins, new ItemStack(Items.SALMON)))).isEmpty(),
            "fins accepted a melee weapon");
        var finned = ToolModifiers.assemble(CraftingInput.of(3, 1, List.of(ammo, fins, new ItemStack(Items.SALMON))));
        check(!finned.isEmpty() && ToolModifiers.of(finned).points(ToolModifiers.Upgrade.FINS) == 2, "fins rejected two fish");

        var creative = MasterForge.CREATIVE_MODIFIER.get().getDefaultInstance();
        var slotted = ToolModifiers.assemble(CraftingInput.of(2, 1, List.of(endstone, creative)));
        check(!slotted.isEmpty() && ToolModifiers.of(slotted).used() == 0
            && ToolModifiers.of(slotted).points(ToolModifiers.Upgrade.CREATIVE) == 1, "creative slot consumed capacity");
        var width = MasterForge.EXPANDER_WIDTH.get().getDefaultInstance();
        var pick = MasterForge.createTool(new ToolComposition(Material.IRON, Material.WOOD, Material.WOOD), ToolType.PICKAXE);
        var expanded = ToolModifiers.assemble(CraftingInput.of(2, 1, List.of(pick, width)));
        check(!expanded.isEmpty() && ToolModifiers.of(expanded).used() == 0, "width expander consumed a slot");
        check(ToolModifiers.assemble(CraftingInput.of(2, 1, List.of(expanded, width))).isEmpty(), "second width expander was allowed");
        check(ToolModifiers.assemble(CraftingInput.of(2, 1, List.of(endstone, width))).isEmpty(), "width expander accepted a sword");

        player.setItemSlot(EquipmentSlot.MAINHAND, expanded);
        var origin = new BlockPos(0, 102, 2);
        for(int x = -1; x <= 1; x++) level.setBlockAndUpdate(origin.offset(x, 0, 0), Blocks.STONE.defaultBlockState());
        var action = net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock.Action.START;
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock(
            player, origin, net.minecraft.core.Direction.NORTH, action));
        check(player.gameMode.destroyBlock(origin), "could not harvest expanded pickaxe fixture");
        check(level.isEmptyBlock(origin.west()) ^ level.isEmptyBlock(origin.east()), "width expander must add exactly one adjacent block");
        check(expanded.getDamageValue() == 2, "width expander ignored durability");
        System.out.println("MATERIAL_UPGRADES_CHECK_PASSED: enderman suppression, fins, creative slot and live expansion");
    }

    private static void checkForgeBases(ServerLevel level, net.minecraft.server.level.ServerPlayer player) {
        var manager = level.getServer().getRecipeManager();
        var baseProperty = community.masterforge.station.ToolStationForgeBlock.BASE;
        for(var metal : community.masterforge.smeltery.Metal.values()) {
            if(!metal.canForge()) continue;
            String path = metal == community.masterforge.smeltery.Metal.IRON ? "tool_forge" : "tool_forge_" + metal.id();
            var key = ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, path));
            var recipe = (net.minecraft.world.item.crafting.CraftingRecipe) manager.byKey(key).orElseThrow().value();
            var brick = MasterForge.SEARED_BRICKS_ITEM.get().getDefaultInstance();
            var base = metal.block().getDefaultInstance();
            var station = MasterForge.TOOL_STATION_ITEM.get().getDefaultInstance();
            var input = CraftingInput.of(3, 3, List.of(brick, brick, brick, base, station, base, base, ItemStack.EMPTY, base));
            var forged = recipe.assemble(input);
            check(recipe.matches(input, level) && forged.is(MasterForge.TOOL_FORGE_ITEM.get())
                && forged.get(DataComponents.BLOCK_STATE).get(baseProperty) == metal, "wrong forge recipe base: " + metal);
            BlockPos pos = new BlockPos(7, 125, 4);
            player.setPos(7.5, 125, 2.5);
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false);
            player.setItemSlot(EquipmentSlot.MAINHAND, forged);
            var placed = forged.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND, hit));
            var state = level.getBlockState(pos);
            check(placed.consumesAction() && state.is(MasterForge.TOOL_FORGE.get()) && state.getValue(baseProperty) == metal,
                "forge block lost its crafted base: " + metal);
            var drops = Block.getDrops(state, level, pos, null, player, new ItemStack(Items.IRON_PICKAXE));
            check(drops.size() == 1 && drops.getFirst().get(DataComponents.BLOCK_STATE).get(baseProperty) == metal,
                "forge drop lost its base: " + metal);
        }
        System.out.println("FORGE_BASES_CHECK_PASSED: all metals crafted, placed and looted with their base intact");
    }

    private static void checkForgeTools(ServerLevel level, net.minecraft.server.level.ServerPlayer player) {
        for(ToolType type : List.of(ToolType.EXCAVATOR, ToolType.LUMBERAXE, ToolType.CLEAVER, ToolType.SCYTHE)) {
            var materials = List.of(Material.WOOD, Material.IRON, Material.STONE, Material.COPPER);
            var inputs = new java.util.ArrayList<ItemStack>();
            for(int i = 0; i < type.parts.size(); i++) inputs.add(MasterForge.part(materials.get(i), type.parts.get(i)));
            var stack = community.masterforge.tool.AssemblyRecipe.assembleAtStation(CraftingInput.of(4, 1, inputs), type);
            check(stack.is(MasterForge.toolItem(type)), "forge layout failed for " + type.id);
            check(stack.get(MasterForge.COMPOSITION.get()).fourth().orElseThrow() == Material.COPPER,
                "fourth part was not set for " + type.id);
        }

        var excavator = MasterForge.createTool(ToolType.EXCAVATOR.composition(Material.IRON, Material.WOOD, Material.STONE), ToolType.EXCAVATOR);
        player.setItemSlot(EquipmentSlot.MAINHAND, excavator);
        BlockPos target = new BlockPos(3, 100, 4);
        player.setPos(3.5, 101, 4.5);
        for(int x = -1; x <= 1; x++) for(int z = -1; z <= 1; z++) {
            level.setBlockAndUpdate(target.offset(x, 0, z), Blocks.DIRT.defaultBlockState());
        }
        level.setBlockAndUpdate(target.east(), Blocks.STONE.defaultBlockState());
        aimAndBreak(player, target, net.minecraft.core.Direction.UP);
        check(level.isEmptyBlock(target.north().west()) && level.getBlockState(target.east()).is(Blocks.STONE),
            "excavator did not respect shovel mining and hit plane");
        check(excavator.getDamageValue() == 8, "excavator did not spend wear per block");
        level.setBlockAndUpdate(target, Blocks.DIRT.defaultBlockState());
        level.setBlockAndUpdate(target.west(), Blocks.DIRT.defaultBlockState());
        player.setShiftKeyDown(true);
        aimAndBreak(player, target, net.minecraft.core.Direction.UP);
        player.setShiftKeyDown(false);
        check(level.getBlockState(target.west()).is(Blocks.DIRT), "sneaking did not make a single break");

        var axe = MasterForge.createTool(ToolType.LUMBERAXE.composition(Material.IRON, Material.WOOD, Material.STONE), ToolType.LUMBERAXE);
        player.setItemSlot(EquipmentSlot.MAINHAND, axe);
        target = new BlockPos(3, 101, 7);
        player.setPos(3.5, 101, 5.5);
        for(int i = 0; i < 5; i++) level.setBlockAndUpdate(target.above(i), Blocks.OAK_LOG.defaultBlockState());
        for(int x = -1; x <= 1; x++) for(int z = -1; z <= 1; z++) {
            if(x != 0 || z != 0) level.setBlockAndUpdate(target.above(4).offset(x, 0, z), Blocks.OAK_LEAVES.defaultBlockState());
        }
        aimAndBreak(player, target, net.minecraft.core.Direction.NORTH);
        for(int i = 0; i < 6; i++) net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(
            new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(player));
        check(level.isEmptyBlock(target.above(4)) && axe.getDamageValue() == 5,
            "lumber axe failed to remove the canopy-connected log stack");
        var scythe = MasterForge.createTool(ToolType.SCYTHE.composition(Material.IRON, Material.WOOD, Material.STONE), ToolType.SCYTHE);
        player.setItemSlot(EquipmentSlot.MAINHAND, scythe);
        target = new BlockPos(5, 131, 5);
        player.setPos(5.5, 131, 3.5);
        level.setBlockAndUpdate(target.above(), Blocks.GLOWSTONE.defaultBlockState());
        var wheat = (net.minecraft.world.level.block.CropBlock) Blocks.CARROTS;
        for(int x = -1; x <= 1; x++) {
            level.setBlockAndUpdate(target.offset(x, -1, 0), Blocks.FARMLAND.defaultBlockState());
            level.setBlockAndUpdate(target.offset(x, 0, 0), wheat.getStateForAge(x == 1 ? 0 : wheat.getMaxAge()));
        }
        var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(target), net.minecraft.core.Direction.UP, target, false);
        var harvest = scythe.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND, hit));
        check(harvest.consumesAction() && wheat.getAge(level.getBlockState(target)) == 0
            && wheat.getAge(level.getBlockState(target.west())) == 0 && scythe.getDamageValue() == 2,
            "scythe did not reap and replant only ripe crops");
        System.out.println("ADVANCED_TOOL_CHECK_PASSED: excavator tags and sneaking, lumber axe tree job, cleaver assembly, and scythe reap/replant");
    }

    private static void checkMeleeTools(ServerLevel level, net.minecraft.server.level.ServerPlayer player) {
        for(ToolType type : List.of(ToolType.MATTOCK, ToolType.LONGSWORD, ToolType.RAPIER, ToolType.BATTLE_SIGN, ToolType.FRY_PAN)) {
            var inputs = new java.util.ArrayList<ItemStack>();
            for(var part : type.parts) inputs.add(MasterForge.part(Material.IRON, part));
            var input = CraftingInput.of(inputs.size(), 1, inputs);
            var result = new community.masterforge.tool.AssemblyRecipe().assemble(input);
            check(result.is(MasterForge.toolItem(type)), "workstation pattern failed for " + type.id);
        }
        var mattock = MasterForge.createTool(ToolType.MATTOCK.composition(Material.IRON, Material.WOOD, Material.WOOD), ToolType.MATTOCK);
        check(mattock.isCorrectToolForDrops(Blocks.OAK_LOG.defaultBlockState())
            && mattock.isCorrectToolForDrops(Blocks.DIRT.defaultBlockState())
            && !mattock.isCorrectToolForDrops(Blocks.STONE.defaultBlockState()), "mattock harvest tags");
        var soil = new BlockPos(6, 102, 2);
        level.setBlockAndUpdate(soil, Blocks.DIRT.defaultBlockState());
        player.setPos(6.5, 102, .5);
        player.setItemSlot(EquipmentSlot.MAINHAND, mattock);
        var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(soil), net.minecraft.core.Direction.UP, soil, false);
        mattock.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND, hit));
        check(level.getBlockState(soil).is(Blocks.FARMLAND) && mattock.getDamageValue() == 1,
            "mattock did not till and take wear");

        player.setXRot(0);
        player.setYRot(0);
        player.setDeltaMovement(Vec3.ZERO);
        var longsword = MasterForge.createTool(ToolType.LONGSWORD.composition(Material.IRON, Material.WOOD, Material.WOOD), ToolType.LONGSWORD);
        check(!longsword.getItem().releaseUsing(longsword, level, player, 197), "unprepared lunge triggered");
        check(longsword.getItem().releaseUsing(longsword, level, player, 180) && player.getDeltaMovement().z > .9
            && player.getDeltaMovement().y > .5, "charged longsword did not move forward");
        var rapier = MasterForge.createTool(ToolType.RAPIER.composition(Material.IRON, Material.WOOD, Material.WOOD), ToolType.RAPIER);
        player.setItemSlot(EquipmentSlot.MAINHAND, rapier);
        player.setOnGround(true);
        player.setDeltaMovement(Vec3.ZERO);
        check(rapier.getItem().use(level, player, net.minecraft.world.InteractionHand.MAIN_HAND).consumesAction()
            && player.getDeltaMovement().z < -.45, "rapier did not dodge backward");
        var unarmored = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
        var armored = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
        check(unarmored != null && armored != null, "zombie fixture could not spawn");
        armored.getAttribute(Attributes.ARMOR).setBaseValue(20);
        unarmored.getAttribute(Attributes.ARMOR).setBaseValue(20);
        armored.hurtServer(level, level.damageSources().playerAttack(player), 10);
        player.setItemSlot(EquipmentSlot.MAINHAND, longsword);
        unarmored.hurtServer(level, level.damageSources().playerAttack(player), 10);
        check(armored.getHealth() < unarmored.getHealth(), "rapier armor bypass was not applied");

        var sign = MasterForge.createTool(ToolType.BATTLE_SIGN.composition(Material.IRON, Material.WOOD, Material.WOOD), ToolType.BATTLE_SIGN);
        player.setItemSlot(EquipmentSlot.MAINHAND, sign);
        check(sign.getItem().use(level, player, net.minecraft.world.InteractionHand.MAIN_HAND).consumesAction()
            && player.isUsingItem() && sign.has(DataComponents.BLOCKS_ATTACKS), "battle sign did not initiate blocking");
        player.stopUsingItem();
        var pan = MasterForge.createTool(ToolType.FRY_PAN.composition(Material.IRON, Material.WOOD, Material.WOOD), ToolType.FRY_PAN);
        player.setItemSlot(EquipmentSlot.MAINHAND, pan);
        player.setPos(8.5, 105, 4.5);
        armored.setPos(8.5, 105, 6.5);
        armored.damageCooldownTime = 0;
        level.addFreshEntity(armored);
        check(pan.getItem().releaseUsing(pan, level, player, 70) && armored.getDeltaMovement().z > 2,
            "charged pan did not knock back its target");
        armored.discard();
        System.out.println("MELEE_TOOLS_CHECK_PASSED: station recipes, mattock tilling, lunge, dodge, armor bypass, sign block and pan knockback");
    }

    private static void aimAndBreak(net.minecraft.server.level.ServerPlayer player, BlockPos target,
                                   net.minecraft.core.Direction face) {
        var action = net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock.Action.START;
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock(
            player, target, face, action));
        check(player.gameMode.destroyBlock(target), "could not break fixture at " + target);
    }

    private static void checkModifiers(ServerLevel level, Player player) {
        var base = new ToolComposition(Material.IRON, Material.WOOD, Material.WOOD);
        var plain = MasterForge.createTool(base, ToolType.PICKAXE);
        var dropped = new ItemEntity(level, player.getX(), player.getY(), player.getZ(), plain.copy());
        check(dropped.fireImmune() && !dropped.hurtServer(level, level.damageSources().cactus(), 10F),
            "ordinary damage destroyed a dropped modular tool");
        dropped.makeFakeItem();
        dropped.tick();
        check(dropped.isAlive(), "a dropped modular tool expired");
        dropped.discard();
        int baseDurability = plain.getMaxDamage();
        float baseSpeed = plain.getDestroySpeed(net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        plain.setDamageValue(23);
        var station = new community.masterforge.station.ToolStationMenu(12, player.getInventory());
        station.getSlot(0).set(plain);
        station.getSlot(1).set(new ItemStack(Items.DIAMOND, 3));
        var preview = station.getSlot(station.inputCount()).getItem();
        check(preview.getMaxDamage() == plain.getMaxDamage() + 2500 && preview.getDamageValue() == 23,
            "diamond preview durability");
        check(!plain.has(MasterForge.MODIFIERS.get()), "preview mutated original tool");
        station.clicked(station.inputCount(), 0, ContainerInput.PICKUP, player);
        var upgraded = station.getCarried();
        check(upgraded.getOrDefault(MasterForge.MODIFIERS.get(), ToolModifiers.EMPTY).points(ToolModifiers.Upgrade.DIAMOND) == 1
            && station.getSlot(0).getItem().isEmpty() && station.getSlot(1).getItem().getCount() == 2, "wrong station deduction");
        check(modify(upgraded, new ItemStack(Items.DIAMOND)).isEmpty(), "duplicate diamond accepted");
        check(upgraded.isCorrectToolForDrops(net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState()),
            "diamond did not promote iron mining level");
        var emerald = modify(upgraded, new ItemStack(Items.EMERALD));
        check(emerald.getMaxDamage() == baseDurability + 2500 + (baseDurability / 5 / 2) * 5, "emerald bonus included diamond");
        var haste = modify(emerald, new ItemStack(Items.REDSTONE_BLOCK, 64));
        check(ToolModifiers.of(haste).points(ToolModifiers.Upgrade.HASTE) == 9 && ToolModifiers.of(haste).used() == 3, "redstone block or slots");
        for(int n = 9; n < 50; n++) haste = modify(haste, new ItemStack(Items.REDSTONE));
        check(ToolModifiers.of(haste).points(ToolModifiers.Upgrade.HASTE) == 50 && modify(haste, new ItemStack(Items.REDSTONE)).isEmpty(),
            "failed haste slot boundary");
        check(modify(haste, new ItemStack(Items.QUARTZ)).isEmpty(), "allowed a fourth modifier");
        check(haste.getDestroySpeed(net.minecraft.world.level.block.Blocks.STONE.defaultBlockState())
            > baseSpeed, "haste had no mining effect");

        var reinforced = MasterForge.createTool(new ToolComposition(Material.PAPER, Material.WOOD, Material.WOOD), ToolType.PICKAXE);
        for(int n = 0; n < 5; n++) reinforced = modify(reinforced, new ItemStack(MasterForge.REINFORCEMENT.get()));
        check(ToolModifiers.of(reinforced).points(ToolModifiers.Upgrade.REINFORCED) == 5, "paper head did not grant two slots");
        check(community.masterforge.tool.PartReplacement.assemble(CraftingInput.of(2, 1,
            List.of(reinforced, MasterForge.part(Material.IRON, Kind.HEAD)))).isEmpty(), "replacement invalidated modifier slots");
        var extremeDefinition = community.masterforge.tool.PackMaterial.resolve(level.registryAccess(),
            Identifier.parse("masterforge_test:extreme_armor"));
        var extremeMaterial = Material.fromPack(Identifier.parse("masterforge_test:extreme_armor"), extremeDefinition.value());
        var extremeComposition = new ToolComposition(extremeMaterial, extremeMaterial, extremeMaterial)
            .withFourth(extremeMaterial);
        var extremeTool = MasterForge.createTool(extremeComposition, ToolType.LUMBERAXE);
        var upgradedExtremeTool = ToolModifiers.assemble(CraftingInput.of(2, 1,
            List.of(extremeTool, Items.EMERALD.getDefaultInstance())));
        int extremeBase = ToolType.LUMBERAXE.durability(extremeComposition);
        int expectedExtreme = (int) Math.min(Integer.MAX_VALUE, 5L * (extremeBase + extremeBase / 2L));
        check(upgradedExtremeTool.getMaxDamage() == expectedExtreme,
            "high-durability data pack tool did not bound durability after upgrade");
        var extremeParts = List.of(MasterForge.part(extremeMaterial, Kind.ARMOR_CORE),
            MasterForge.part(extremeMaterial, Kind.ARMOR_PLATE), MasterForge.part(extremeMaterial, Kind.ARMOR_LINING));
        var extremeArmor = community.masterforge.tool.ModularArmor.assembleAtStation(CraftingInput.of(3, 1, extremeParts), 1);
        check(extremeArmor.getMaxDamage() == Integer.MAX_VALUE, "valid datapack armor durability overflowed");
        extremeArmor.setDamageValue(Integer.MAX_VALUE / 2);
        var reforged = community.masterforge.tool.ModularArmor.assemble(CraftingInput.of(4, 1,
            List.of(extremeArmor, extremeParts.get(0), extremeParts.get(1), extremeParts.get(2))));
        check(reforged.getMaxDamage() == Integer.MAX_VALUE && reforged.getDamageValue() == extremeArmor.getDamageValue(),
            "high-durability armor reforge lost wear");
        var armorParts = List.of(MasterForge.part(Material.IRON, Kind.ARMOR_CORE),
            MasterForge.part(Material.IRON, Kind.ARMOR_PLATE), MasterForge.part(Material.WOOD, Kind.ARMOR_LINING));
        var helmet = community.masterforge.tool.ModularArmor.assembleAtStation(CraftingInput.of(3, 1, armorParts), 0);
        var armorStation = new community.masterforge.station.ToolStationMenu(13, player.getInventory());
        armorStation.getSlot(0).set(helmet.copy());
        armorStation.getSlot(1).set(Items.SLIME_BALL.getDefaultInstance());
        armorStation.clicked(armorStation.inputCount(), 0, ContainerInput.PICKUP, player);
        var shieldedArmor = armorStation.getCarried();
        check(shieldedArmor.getOrDefault(MasterForge.OVERSLIME.get(), 0) == 10
            && armorStation.getSlot(1).getItem().isEmpty(), "armor overslime charging failed");
        shieldedArmor.hurtAndBreak(12, level, (net.minecraft.world.entity.LivingEntity) null, unused -> {});
        check(shieldedArmor.getDamageValue() == 2 && !shieldedArmor.has(MasterForge.OVERSLIME.get()),
            "armor overslime did not absorb wear before durability");

        var vision = community.masterforge.tool.ModularArmor.applyArmorUpgrade(CraftingInput.of(2, 1,
            List.of(helmet, Items.GOLDEN_CARROT.getDefaultInstance())));
        check(ToolModifiers.of(vision).points(ToolModifiers.Upgrade.NIGHT_VISION) == 1
            && ToolModifiers.of(vision).used() == 0, "night vision did not use a separate ability slot");
        var boots = community.masterforge.tool.ModularArmor.assembleAtStation(CraftingInput.of(3, 1, armorParts), 3);
        var highStep = community.masterforge.tool.ModularArmor.applyArmorUpgrade(CraftingInput.of(2, 1,
            List.of(boots, Items.RABBIT_FOOT.getDefaultInstance())));
        var cushioned = community.masterforge.tool.ModularArmor.applyArmorUpgrade(CraftingInput.of(2, 1,
            List.of(highStep, Items.FEATHER.getDefaultInstance())));
        var bootAttributes = cushioned.get(DataComponents.ATTRIBUTE_MODIFIERS);
        check(bootAttributes.compute(Attributes.STEP_HEIGHT, 0, EquipmentSlot.FEET) == 0.5
            && bootAttributes.compute(Attributes.SAFE_FALL_DISTANCE, 0, EquipmentSlot.FEET) == 1,
            "equipped boot modifiers did not retain both budgets and attributes");
        var frost = community.masterforge.tool.ModularArmor.applyArmorUpgrade(CraftingInput.of(2, 1,
            List.of(cushioned, Items.PACKED_ICE.getDefaultInstance())));
        var enchants = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var frostWalker = enchants.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.FROST_WALKER);
        check(frost.getAllEnchantments(enchants).getLevel(frostWalker) == 1, "frost walker did not participate in vanilla enchantment hooks");
        frost.set(MasterForge.BROKEN.get(), true);
        check(frost.getAllEnchantments(enchants).getLevel(frostWalker) == 0, "broken boots kept frost walker");

        var netherite = community.masterforge.tool.ModularArmor.applyArmorUpgrade(CraftingInput.of(3, 1,
            List.of(helmet, Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE.getDefaultInstance(), Items.NETHERITE_INGOT.getDefaultInstance())));
        check(ToolModifiers.of(netherite).points(ToolModifiers.Upgrade.NETHERITE) == 1
            && netherite.getMaxDamage() > helmet.getMaxDamage(), "netherite recipe did not improve armor durability");

        var chestplate = community.masterforge.tool.ModularArmor.assembleAtStation(CraftingInput.of(3, 1, armorParts), 1);
        var fireproof = community.masterforge.tool.ModularArmor.applyArmorUpgrade(CraftingInput.of(2, 1,
            List.of(chestplate, Items.BLAZE_POWDER.getDefaultInstance())));
        var wearer = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
        wearer.setItemSlot(EquipmentSlot.CHEST, fireproof);
        var fireDamage = new net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre(wearer,
            new net.neoforged.neoforge.common.damagesource.DamageContainer(level.damageSources().onFire(), 10));
        community.masterforge.tool.MaterialTraits.protectWithArmor(fireDamage);
        check(Math.abs(fireDamage.getNewDamage() - 9.2F) < 0.001F, "fire protection did not match incoming damage");
        var genericDamage = new net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre(wearer,
            new net.neoforged.neoforge.common.damagesource.DamageContainer(level.damageSources().generic(), 10));
        community.masterforge.tool.MaterialTraits.protectWithArmor(genericDamage);
        check(genericDamage.getNewDamage() == 10, "fire protection reduced unrelated damage");

        var orb = new net.minecraft.world.entity.ExperienceOrb(level, player.getX() + 1.4, player.getY(), player.getZ(), 1);
        orb.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        level.addFreshEntity(orb);
        new community.masterforge.tool.MagneticEffect().applyEffectTick(level, player, 0);
        check(orb.getDeltaMovement().x < 0, "magnetic effect did not attract an experience orb");
        orb.discard();

        var hammer = MasterForge.createTool(new ToolComposition(Material.IRON, Material.WOOD, Material.PAPER)
            .withFourth(Material.PAPER), ToolType.HAMMER);
        for(int n = 0; n < 5; n++) hammer = modify(hammer, new ItemStack(MasterForge.REINFORCEMENT.get()));
        check(!hammer.isEmpty() && ToolModifiers.of(hammer).used() == 5
            && modify(hammer, new ItemStack(Items.DIAMOND)).isEmpty(), "two paper heads must share Writable II");
        var sword = MasterForge.createTool(base, ToolType.BROADSWORD);
        var sharp = modify(sword, new ItemStack(Items.QUARTZ_BLOCK));
        check(ToolModifiers.of(sharp).points(ToolModifiers.Upgrade.SHARPNESS) == 4 && ToolModifiers.of(sharp).attack(5F) > 5F, "quartz upgrade");
        var restored = ItemStack.CODEC.parse(level.registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE),
            ItemStack.CODEC.encodeStart(level.registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE),
                reinforced).getOrThrow()).getOrThrow();
        check(ToolModifiers.of(restored).equals(ToolModifiers.of(reinforced)), "modifier save/load");
        int damage = reinforced.getDamageValue();
        reinforced.hurtAndBreak(10, level, player, unused -> {});
        check(reinforced.getDamageValue() == damage && !reinforced.getOrDefault(MasterForge.BROKEN.get(), false),
            "unbreakable tool took damage");
        System.out.println("MODIFIER_CHECK_PASSED: station, slot levels, upgraded stats, persistence and unbreakable");
    }

    private static ItemStack modify(ItemStack tool, ItemStack ingredient) {
        return ToolModifiers.assemble(CraftingInput.of(2, 1, List.of(tool, ingredient)));
    }

    private static void check(boolean condition, String message) {
        if(!condition) throw new AssertionError(message);
    }
}
