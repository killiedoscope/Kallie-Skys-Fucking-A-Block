package dev.ksfab.core.networking;

import dev.ksfab.core.KSFABCore;
import dev.ksfab.core.advancements.CompanyAdvancements;
import dev.ksfab.core.administration.Audit;
import dev.ksfab.core.difficulty.DifficultyState;
import dev.ksfab.core.difficulty.Tier;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.Connection;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

public final class DifficultyNetwork {
    // Accessed only on the client game thread and scoped to the active connection.
    private static final Map<Connection, Snapshot> CLIENT_STATES = new WeakHashMap<>();

    private DifficultyNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1").optional();
        registrar.playToClient(Snapshot.TYPE, Snapshot.CODEC,
                (snapshot, context) -> CLIENT_STATES.put(context.connection(), snapshot));
        registrar.playToServer(Change.TYPE, Change.CODEC, DifficultyNetwork::handleChange);
    }

    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            send(player);
        }
    }

    public static Snapshot clientState(Connection connection) {
        return CLIENT_STATES.get(connection);
    }

    public static void broadcast(MinecraftServer server) {
        server.getPlayerList().getPlayers().forEach(DifficultyNetwork::send);
    }

    public static void send(ServerPlayer player) {
        CompanyAdvancements.checkNightmare(player);
        if (!NetworkRegistry.hasChannel(player.connection, Snapshot.TYPE.id())) {
            return;
        }
        MinecraftServer server = player.serverLevel().getServer();
        DifficultyState state = DifficultyState.get(server);
        PacketDistributor.sendToPlayer(player, new Snapshot(state.global().id,
                state.effective(player.getUUID()).id, state.isLocked(server), canChange(player, state)));
    }

    private static boolean canChange(ServerPlayer player, DifficultyState state) {
        MinecraftServer server = player.serverLevel().getServer();
        return !state.isLocked(server) && (player.hasPermissions(2)
                || (server.isSingleplayerOwner(player.getGameProfile()) && state.global() != Tier.NIGHTMARE));
    }

    private static void handleChange(Change request, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        MinecraftServer server = player.serverLevel().getServer();
        DifficultyState state = DifficultyState.get(server);
        if (canChange(player, state)) {
            if (request.lock()) {
                // The tier in the confirmation must still match the server's current tier.
                if (state.global().id.equals(request.tier())) {
                    server.setDifficultyLocked(true);
                    Audit.log(player, null, "difficulty.lock", "false", "true");
                    return;
                }
            } else {
                Tier tier = Tier.parse(request.tier()).orElse(null);
                if (tier != null && tier != state.global()) {
                    Tier previous = state.global();
                    state.setGlobal(tier);
                    Audit.log(player, null, "difficulty.global", previous.id, tier.id);
                    broadcast(server);
                    return;
                }
            }
        }
        send(player);
    }

    public record Snapshot(String global, String personal, boolean locked, boolean editable)
            implements CustomPacketPayload {
        public static final Type<Snapshot> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(KSFABCore.ID, "difficulty_state"));
        public static final StreamCodec<io.netty.buffer.ByteBuf, Snapshot> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(32), Snapshot::global,
                ByteBufCodecs.stringUtf8(32), Snapshot::personal,
                ByteBufCodecs.BOOL, Snapshot::locked,
                ByteBufCodecs.BOOL, Snapshot::editable, Snapshot::new);

        @Override
        public Type<Snapshot> type() {
            return TYPE;
        }
    }

    public record Change(String tier, boolean lock) implements CustomPacketPayload {
        public static final Type<Change> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(KSFABCore.ID, "difficulty_change"));
        public static final StreamCodec<io.netty.buffer.ByteBuf, Change> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(32), Change::tier, ByteBufCodecs.BOOL, Change::lock, Change::new);

        @Override
        public Type<Change> type() {
            return TYPE;
        }
    }
}
