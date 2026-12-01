package community.masterforge.tool;

import community.masterforge.MasterForge;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public enum ArmorVisionPayload implements CustomPacketPayload {
    TOGGLE;

    private static final Type<ArmorVisionPayload> TYPE =
        new Type<>(Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "armor_vision"));
    private static final StreamCodec<FriendlyByteBuf, ArmorVisionPayload> CODEC = StreamCodec.unit(TOGGLE);

    @Override public Type<ArmorVisionPayload> type() { return TYPE; }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, (payload, context) -> {
            if (context.player() instanceof net.minecraft.server.level.ServerPlayer player) {
                ModularArmor.toggleNightVision(player);
            }
        });
    }
}
