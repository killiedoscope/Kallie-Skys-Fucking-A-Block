package dev.ksfab.core.networking;

import dev.ksfab.core.KSFABCore;
import dev.ksfab.core.quests.Quests;
import dev.ksfab.core.statistics.EmployeeRanks;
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

public record PresenceProfile(String rank, int claimed, int total) implements CustomPacketPayload {
    private static final Type<PresenceProfile> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(KSFABCore.ID, "presence_progress"));
    private static final StreamCodec<ByteBuf, PresenceProfile> CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(64), PresenceProfile::rank, ByteBufCodecs.VAR_INT, PresenceProfile::claimed,
            ByteBufCodecs.VAR_INT, PresenceProfile::total, PresenceProfile::new);
    private static final Map<ServerPlayer, PresenceProfile> SENT = new WeakHashMap<>();
    private static final Map<Connection, PresenceProfile> CLIENT = new WeakHashMap<>();

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(TYPE, CODEC,
                (payload, context) -> CLIENT.put(context.connection(), payload));
    }

    public static PresenceProfile clientState(Connection connection) {
        return CLIENT.get(connection);
    }

    public static void sync(ServerPlayer player) {
        if (player.connection == null || !NetworkRegistry.hasChannel(player.connection, TYPE.id())) {
            return;
        }
        var state = new PresenceProfile(EmployeeRanks.label(player), Quests.claimedCount(player), Quests.availableCount());
        if (!state.equals(SENT.put(player, state))) {
            PacketDistributor.sendToPlayer(player, state);
        }
    }

    @Override public Type<PresenceProfile> type() { return TYPE; }
}
