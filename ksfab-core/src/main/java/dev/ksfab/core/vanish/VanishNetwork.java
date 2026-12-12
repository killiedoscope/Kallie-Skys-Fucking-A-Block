package dev.ksfab.core.vanish;

import dev.ksfab.core.KSFABCore;
import io.netty.buffer.ByteBuf;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.Connection;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

public final class VanishNetwork {
    private static final Map<ServerPlayer, State> SENT = new WeakHashMap<>();
    private static final Map<Connection, State> CLIENT = new WeakHashMap<>();

    private VanishNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(State.TYPE, State.CODEC,
                (state, context) -> CLIENT.put(context.connection(), state));
    }

    public static State clientState(Connection connection) {
        return CLIENT.get(connection);
    }

    public static void sync(ServerPlayer player) {
        if (player.connection == null || !NetworkRegistry.hasChannel(player.connection, State.TYPE.id())) {
            return;
        }
        String status = Vanish.isHidden(player) ? player.gameMode.getGameModeForPlayer().getName()
                + " | " + Vanish.profile(player).id() : "";
        var state = new State(status);
        if (!state.equals(SENT.put(player, state))) {
            PacketDistributor.sendToPlayer(player, state);
        }
    }

    public record State(String status) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(KSFABCore.ID, "private_vanish_state"));
        public static final StreamCodec<ByteBuf, State> CODEC = ByteBufCodecs.stringUtf8(48).map(State::new, State::status);
        @Override public Type<State> type() { return TYPE; }
    }
}
