package dev.ksfab.core.quests;

import com.google.gson.Gson;
import dev.ksfab.core.KSFABCore;
import dev.ksfab.core.handbook.Handbooks;
import dev.ksfab.core.death.VoidRecovery;
import dev.ksfab.core.difficulty.DifficultyState;
import dev.ksfab.core.statistics.EmployeeRanks;
import dev.ksfab.core.statistics.EmployeeStatistics;
import java.util.List;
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

public final class QuestNetwork {
    public static final Gson JSON = new Gson();
    private static final int MAX_SNAPSHOT = 512 * 1024;
    private static final Map<Connection, Snapshot> INCOMING = new WeakHashMap<>();
    private static final Map<Connection, Profile> INCOMING_PROFILES = new WeakHashMap<>();
    private static final Map<ServerPlayer, Long> LAST_REQUEST = new WeakHashMap<>();

    private QuestNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1").optional();
        registrar.playToClient(Snapshot.TYPE, Snapshot.CODEC,
                (payload, context) -> INCOMING.put(context.connection(), payload));
        registrar.playToClient(Profile.TYPE, Profile.CODEC,
                (payload, context) -> INCOMING_PROFILES.put(context.connection(), payload));
        registrar.playToServer(Request.TYPE, Request.CODEC, (request, context) -> {
            if (!(context.player() instanceof ServerPlayer player) || !player.isAlive() || !Handbooks.hasAuthorized(player)) {
                return;
            }
            long now = player.serverLevel().getGameTime();
            Long last = LAST_REQUEST.get(player);
            if (last != null && now - last < 4) {
                return;
            }
            LAST_REQUEST.put(player, now);
            if (!request.quest.isEmpty()) {
                Quests.act(player, request.quest);
            }
            send(player, false);
        });
    }

    public static void open(ServerPlayer player) {
        dev.ksfab.core.mail.MailNetwork.send(player);
        send(player, true);
    }

    public static Snapshot take(Connection connection) {
        return INCOMING.remove(connection);
    }

    public static Profile takeProfile(Connection connection) {
        return INCOMING_PROFILES.remove(connection);
    }

    private static void send(ServerPlayer player, boolean open) {
        if (!NetworkRegistry.hasChannel(player.connection, Snapshot.TYPE.id())) {
            return;
        }
        var rows = Quests.rows(player);
        if (NetworkRegistry.hasChannel(player.connection, Profile.TYPE.id())) {
            EmployeeRanks.refresh(player);
            var profile = new EmployeeProfile(player.getScoreboardName(), EmployeeRanks.label(player),
                    DifficultyState.get(player.serverLevel().getServer()).effective(player.getUUID()).title,
                    Handbooks.issueNumber(player), (int) rows.stream().filter(row -> row.status().equals("Claimed")).count(),
                    rows.size(), EmployeeStatistics.labelledSnapshot(player), VoidRecovery.archive(player));
            PacketDistributor.sendToPlayer(player, new Profile(JSON.toJson(profile)));
        }
        PacketDistributor.sendToPlayer(player, new Snapshot(JSON.toJson(rows), open));
    }

    public record EmployeeProfile(String name, String rank, String difficulty, int issue, int claimed, int quests,
                                  Map<String, Long> statistics, List<VoidRecovery.Incident> incidents) {}

    public record Profile(String json) implements CustomPacketPayload {
        public static final Type<Profile> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(KSFABCore.ID, "handbook_profile"));
        public static final StreamCodec<ByteBuf, Profile> CODEC =
                ByteBufCodecs.stringUtf8(16 * 1024).map(Profile::new, Profile::json);

        @Override
        public Type<Profile> type() {
            return TYPE;
        }
    }

    public record Snapshot(String rows, boolean open) implements CustomPacketPayload {
        public static final Type<Snapshot> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(KSFABCore.ID, "quest_snapshot"));
        public static final StreamCodec<ByteBuf, Snapshot> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(MAX_SNAPSHOT), Snapshot::rows, ByteBufCodecs.BOOL, Snapshot::open, Snapshot::new);

        @Override
        public Type<Snapshot> type() {
            return TYPE;
        }
    }

    public record Request(String quest) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(KSFABCore.ID, "quest_request"));
        public static final StreamCodec<ByteBuf, Request> CODEC =
                ByteBufCodecs.stringUtf8(48).map(Request::new, Request::quest);

        @Override
        public Type<Request> type() {
            return TYPE;
        }
    }
}
