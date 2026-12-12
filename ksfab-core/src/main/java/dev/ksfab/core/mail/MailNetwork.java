package dev.ksfab.core.mail;

import dev.ksfab.core.KSFABCore;
import dev.ksfab.core.handbook.Handbooks;
import dev.ksfab.core.quests.QuestNetwork;
import io.netty.buffer.ByteBuf;
import java.util.Map;
import java.util.UUID;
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

public final class MailNetwork {
    private static final Map<Connection, Inbox> INCOMING = new WeakHashMap<>();
    private static final Map<ServerPlayer, Long> LAST_REQUEST = new WeakHashMap<>();

    private MailNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1").optional();
        registrar.playToClient(Inbox.TYPE, Inbox.CODEC, (payload, context) -> INCOMING.put(context.connection(), payload));
        registrar.playToServer(Request.TYPE, Request.CODEC, (request, context) -> {
            if (!(context.player() instanceof ServerPlayer player) || !player.isAlive()
                    || !Handbooks.hasAuthorized(player)) {
                return;
            }
            long now = player.serverLevel().getGameTime();
            Long previous = LAST_REQUEST.get(player);
            if (previous != null && now - previous < 4) {
                return;
            }
            LAST_REQUEST.put(player, now);
            if (!request.readId().isEmpty()) {
                try {
                    ManagementMail.get(player.serverLevel().getServer()).markRead(player.getUUID(),
                            UUID.fromString(request.readId()));
                } catch (IllegalArgumentException ignored) {
                    return;
                }
            }
            send(player);
        });
    }

    public static Inbox take(Connection connection) {
        return INCOMING.remove(connection);
    }

    public static void send(ServerPlayer player) {
        if (NetworkRegistry.hasChannel(player.connection, Inbox.TYPE.id())) {
            var inbox = ManagementMail.get(player.serverLevel().getServer()).inbox(player.getUUID());
            PacketDistributor.sendToPlayer(player, new Inbox(QuestNetwork.JSON.toJson(inbox)));
        }
    }

    public record Inbox(String json) implements CustomPacketPayload {
        public static final Type<Inbox> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(KSFABCore.ID, "mail_inbox"));
        public static final StreamCodec<ByteBuf, Inbox> CODEC = ByteBufCodecs.stringUtf8(256 * 1024).map(Inbox::new, Inbox::json);
        @Override public Type<Inbox> type() { return TYPE; }
    }

    public record Request(String readId) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(KSFABCore.ID, "mail_request"));
        public static final StreamCodec<ByteBuf, Request> CODEC = ByteBufCodecs.stringUtf8(36).map(Request::new, Request::readId);
        @Override public Type<Request> type() { return TYPE; }
    }
}
