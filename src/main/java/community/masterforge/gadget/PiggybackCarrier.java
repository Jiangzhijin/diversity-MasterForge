package community.masterforge.gadget;

import community.masterforge.MasterForge;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = MasterForge.MOD_ID)
public final class PiggybackCarrier extends Entity {
    private static final int MAX_RIDERS = 3;
    private static final Identifier WEIGHT = Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "piggyback_weight");
    private static final EntityDataAccessor<Integer> OWNER_ID =
        SynchedEntityData.defineId(PiggybackCarrier.class, EntityDataSerializers.INT);
    private UUID ownerId;

    public PiggybackCarrier(EntityType<PiggybackCarrier> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) { builder.define(OWNER_ID, -1); }

    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }

    @Override public Vec3 getPassengerRidingPosition(Entity passenger) {
        int index = Math.max(0, getPassengers().indexOf(passenger));
        return position().add(0D, .17D + index * .55D, 0D);
    }

    @Override public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        var owner = level().getEntity(entityData.get(OWNER_ID));
        return owner == null ? position().add(0D, -1.1D, 0D) : owner.position();
    }

    @Override public void tick() {
        super.tick();
        if(level() instanceof ServerLevel server) {
            var entity = ownerId == null ? null : server.getEntity(ownerId);
            if(!(entity instanceof ServerPlayer owner)) {
                release(null);
                return;
            }
            if(!owner.isAlive() || owner.isSpectator()) {
                release(owner);
                return;
            }
            var equipped = owner.getItemBySlot(EquipmentSlot.CHEST);
            int allowance = equipped.is(MasterForge.PIGGYBACK_PACK.get()) ? Math.min(MAX_RIDERS, equipped.getCount()) : 0;
            var riders = getPassengers();
            for(int i = riders.size() - 1; i >= allowance; i--) riders.get(i).stopRiding();
            if(!isVehicle()) {
                release(owner);
                return;
            }
            var linked = find(owner);
            if(linked != null && linked != this) {
                release(null);
                return;
            }
            owner.setData(MasterForge.PIGGYBACK_LINK.get(), Optional.of(getUUID()));
            entityData.set(OWNER_ID, owner.getId());
            follow(owner);
            var speed = owner.getAttribute(Attributes.MOVEMENT_SPEED);
            if(speed != null) speed.addOrUpdateTransientModifier(new AttributeModifier(WEIGHT, -.05D * getPassengers().size(),
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        } else if(level().getEntity(entityData.get(OWNER_ID)) instanceof Player owner) {
            follow(owner);
        }
    }

    private void follow(Player owner) {
        float angle = owner.yBodyRot * Mth.DEG_TO_RAD;
        setPos(owner.getX() + .25D * Mth.sin(angle), owner.getY() + owner.getBbHeight() * .68D,
            owner.getZ() - .25D * Mth.cos(angle));
        setYRot(owner.getYRot());
    }

    private void release(ServerPlayer owner) {
        if(owner != null) clearLink(owner);
        ejectPassengers();
        discard();
    }

    private static void clearLink(ServerPlayer owner) {
        owner.removeData(MasterForge.PIGGYBACK_LINK.get());
        var speed = owner.getAttribute(Attributes.MOVEMENT_SPEED);
        if(speed != null) speed.removeModifier(WEIGHT);
    }

    private static PiggybackCarrier find(ServerPlayer owner) {
        return owner.getData(MasterForge.PIGGYBACK_LINK.get()).map(owner.level()::getEntity)
            .filter(entity -> entity instanceof PiggybackCarrier carrier && owner.getUUID().equals(carrier.ownerId))
            .map(entity -> (PiggybackCarrier)entity).orElse(null);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void interact(PlayerInteractEvent.EntityInteract event) {
        var held = event.getItemStack();
        var player = event.getEntity();
        if(!held.is(MasterForge.PIGGYBACK_PACK.get()) || !(event.getTarget() instanceof LivingEntity target)
            || target == player || !target.isAlive() || target.isPassenger() || target.isVehicle()
            || !(target instanceof Mob || target instanceof Player)
            || target.getType() == net.minecraft.world.entity.EntityTypes.ENDER_DRAGON
            || target.getType() == net.minecraft.world.entity.EntityTypes.WITHER
            || player.isSpectator() || target.isSpectator()) return;
        if(community.masterforge.CommunityConfig.LIMIT_PIGGYBACK_PACK.get() && target instanceof Mob mob && !mob.canBeLeashed()) return;
        if(player instanceof ServerPlayer owner) {
            if(!carry(owner, target, event.getHand(), held)) return;
        }
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    private static boolean carry(ServerPlayer owner, LivingEntity target, InteractionHand hand, ItemStack held) {
        if(owner.getVehicle() instanceof PiggybackCarrier || target instanceof ServerPlayer other && find(other) != null) return false;
        var carrier = find(owner);
        int count = carrier == null ? 0 : carrier.getPassengers().size();
        if(count >= MAX_RIDERS || target instanceof Player && carrier != null
            && carrier.getPassengers().stream().anyMatch(Player.class::isInstance)) return false;

        var chest = owner.getItemBySlot(EquipmentSlot.CHEST);
        boolean equipped = chest.is(MasterForge.PIGGYBACK_PACK.get());
        if(!equipped && !chest.isEmpty() && owner.getInventory().getFreeSlot() < 0) return false;

        if(carrier == null) {
            carrier = new PiggybackCarrier(MasterForge.PIGGYBACK_CARRIER.get(), owner.level());
            carrier.ownerId = owner.getUUID();
            carrier.entityData.set(OWNER_ID, owner.getId());
            carrier.follow(owner);
            if(!owner.level().addFreshEntity(carrier)) return false;
        }
        if(!target.startRiding(carrier, true, true)) {
            if(!carrier.isVehicle()) carrier.discard();
            return false;
        }
        owner.setData(MasterForge.PIGGYBACK_LINK.get(), Optional.of(carrier.getUUID()));
        if(!equipped || chest.getCount() <= count) {
            if(!equipped) {
                if(!chest.isEmpty()) owner.getInventory().add(chest.copy());
                owner.setItemSlot(EquipmentSlot.CHEST, held.copyWithCount(1));
            } else {
                var stacked = chest.copyWithCount(chest.getCount() + 1);
                owner.setItemSlot(EquipmentSlot.CHEST, stacked);
            }
            held.consume(1, owner);
            if(held.isEmpty()) owner.setItemInHand(hand, ItemStack.EMPTY);
        }
        return true;
    }

    @SubscribeEvent
    public static void leave(PlayerEvent.PlayerLoggedOutEvent event) {
        if(event.getEntity() instanceof ServerPlayer owner) {
            var carrier = find(owner);
            if(carrier != null) carrier.release(owner);
        }
    }

    @SubscribeEvent
    public static void changeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if(event.getEntity() instanceof ServerPlayer owner) {
            var oldLevel = owner.level().getServer().getLevel(event.getFrom());
            var oldCarrier = oldLevel == null ? null : owner.getData(MasterForge.PIGGYBACK_LINK.get()).map(oldLevel::getEntity).orElse(null);
            if(oldCarrier instanceof PiggybackCarrier carrier) carrier.release(owner);
            else clearLink(owner);
        }
    }

    @Override protected void readAdditionalSaveData(ValueInput data) {
        ownerId = data.read("owner", UUIDUtil.CODEC).orElse(null);
    }

    @Override protected void addAdditionalSaveData(ValueOutput data) {
        if(ownerId != null) data.store("owner", UUIDUtil.CODEC, ownerId);
    }

    public static final class PackItem extends Item {
        public PackItem(Properties properties) {
            super(properties.stacksTo(16).component(DataComponents.EQUIPPABLE,
                Equippable.builder(EquipmentSlot.CHEST)
                    .setAsset(net.minecraft.resources.ResourceKey.create(net.minecraft.world.item.equipment.EquipmentAssets.ROOT_ID,
                        Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "piggyback_pack")))
                    .setDamageOnHurt(false).setEquipOnInteract(false).build()));
        }
    }
}
