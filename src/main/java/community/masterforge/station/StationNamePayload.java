package community.masterforge.station;

import community.masterforge.MasterForge;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public record StationNamePayload(int menu, String name) implements CustomPacketPayload {
    public static final Type<StationNamePayload> TYPE =
        new Type<>(Identifier.fromNamespaceAndPath(MasterForge.MOD_ID, "station_name"));
    public static final StreamCodec<FriendlyByteBuf, StationNamePayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, StationNamePayload::menu, ByteBufCodecs.stringUtf8(50), StationNamePayload::name,
        StationNamePayload::new);

    @Override public Type<StationNamePayload> type() { return TYPE; }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, (message, context) -> {
            var player = context.player();
            if(player.containerMenu instanceof ToolStationMenu station && station.containerId == message.menu()
                && station.stillValid(player)) station.setToolName(message.name());
        });
    }
}
