package community.masterforge.gadget;

import community.masterforge.MasterForge;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class FancyFrame extends ItemFrame {
    public enum Style implements StringRepresentable {
        JEWEL, COBALT, ARDITE, MANYULLYN, GOLD, CLEAR, ALUBRASS;

        public static final StringRepresentable.EnumCodec<Style> CODEC = StringRepresentable.fromEnum(Style::values);
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    private static final EntityDataAccessor<String> STYLE = SynchedEntityData.defineId(FancyFrame.class, EntityDataSerializers.STRING);

    public FancyFrame(EntityType<FancyFrame> type, Level level) {
        super(type, level);
    }

    private FancyFrame(ServerLevel level, BlockPos pos, net.minecraft.core.Direction face, Style style) {
        super(MasterForge.FANCY_FRAME_ENTITY.get(), level, pos, face);
        setStyle(style);
    }

    public Style style() { return Style.CODEC.byName(entityData.get(STYLE), Style.JEWEL); }

    private void setStyle(Style style) {
        entityData.set(STYLE, style.getSerializedName());
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STYLE, Style.JEWEL.getSerializedName());
    }

    @Override protected void addAdditionalSaveData(ValueOutput data) {
        super.addAdditionalSaveData(data);
        data.store("style", Style.CODEC, style());
    }

    @Override protected void readAdditionalSaveData(ValueInput data) {
        super.readAdditionalSaveData(data);
        setStyle(data.read("style", Style.CODEC).orElse(Style.JEWEL));
    }

    @Override protected ItemStack getFrameItemStack() {
        return MasterForge.frameItem(style()).getDefaultInstance();
    }

    public static final class FrameItem extends Item {
        private final Style style;

        public FrameItem(Properties properties, Style style) {
            super(properties);
            this.style = style;
        }

        @Override public InteractionResult useOn(UseOnContext context) {
            var face = context.getClickedFace();
            var target = context.getClickedPos().relative(face);
            var player = context.getPlayer();
            var held = context.getItemInHand();
            if(face.getAxis().isVertical() || player != null && !player.mayUseItemAt(target, face, held)) return InteractionResult.FAIL;
            if(!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
            if(player != null && !level.mayInteract(player, target)) return InteractionResult.FAIL;
            var frame = new FancyFrame(level, target, face, style);
            EntityType.<FancyFrame>createDefaultStackConfig(level, held, player).apply(frame);
            frame.setStyle(style);
            if(!frame.survives() || !level.addFreshEntity(frame)) return InteractionResult.FAIL;
            frame.playPlacementSound();
            level.gameEvent(player, GameEvent.ENTITY_PLACE, frame.position());
            held.consume(1, player);
            return InteractionResult.SUCCESS;
        }
    }
}
