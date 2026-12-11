package dev.ksfab.core.vanish;

import dev.ksfab.core.administration.Audit;
import dev.ksfab.core.handbook.Handbooks;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

public final class Vanish {
    private static final ThreadLocal<ServerPlayer> RESTORING = new ThreadLocal<>();
    private static final String PREVIOUS_MODE = "ksfab_core:vanish_previous_mode_v1";

    private Vanish() {}

    public static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(Vanish::commands);
        bus.<PlayerEvent.PlayerLoggedInEvent>addListener(event -> {
            if (event.getEntity() instanceof ServerPlayer player && isHidden(player)) {
                if (player.hasPermissions(2)) {
                    if (!player.isSpectator()) {
                        player.setGameMode(GameType.SPECTATOR);
                    }
                } else {
                    restore(player);
                }
            }
        });
        bus.<ServerChatEvent>addListener(event -> {
            if (isHidden(event.getPlayer())) {
                event.setCanceled(true);
                event.getPlayer().sendSystemMessage(Component.literal("Public chat is disabled while vanished."));
            }
        });
    }

    public static boolean isHidden(ServerPlayer player) {
        return player.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG)
                .contains(PREVIOUS_MODE, Tag.TAG_STRING);
    }

    public static boolean blockModeChange(ServerPlayer player) {
        return isHidden(player) && RESTORING.get() != player;
    }

    private static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("vanish")
                .requires(source -> source.hasPermission(2) && source.getEntity() instanceof ServerPlayer)
                .executes(context -> apply(context.getSource(), !isHidden(context.getSource().getPlayerOrException())))
                .then(Commands.literal("on").executes(context -> apply(context.getSource(), true)))
                .then(Commands.literal("off").executes(context -> apply(context.getSource(), false)))
                .then(Commands.literal("status").executes(context -> {
                    boolean hidden = isHidden(context.getSource().getPlayerOrException());
                    context.getSource().sendSuccess(() -> Component.literal(hidden ? "Vanish is on." : "Vanish is off."), false);
                    return hidden ? 1 : 0;
                })));
    }

    private static int apply(CommandSourceStack source, boolean desired) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (desired == isHidden(player)) {
            source.sendSuccess(() -> Component.literal(desired ? "Vanish is already on." : "Vanish is already off."), false);
            return 0;
        }
        if (desired) {
            var data = Handbooks.persistent(player);
            data.putString(PREVIOUS_MODE, player.gameMode.getGameModeForPlayer().getName());
            if (!player.isSpectator() && !player.setGameMode(GameType.SPECTATOR)) {
                data.remove(PREVIOUS_MODE);
                source.sendFailure(Component.literal("Could not enter spectator movement."));
                return 0;
            }
            player.serverLevel().getChunkSource().move(player);
            var remove = new ClientboundPlayerInfoRemovePacket(List.of(player.getUUID()));
            player.serverLevel().getServer().getPlayerList().getPlayers().stream().filter(viewer -> viewer != player)
                    .forEach(viewer -> viewer.connection.send(remove));
            source.sendSuccess(() -> Component.literal("Management has elected to observe proceedings without participating in them."), false);
        } else {
            if (!restore(player)) {
                source.sendFailure(Component.literal("Could not restore the previous game mode."));
                return 0;
            }
            source.sendSuccess(() -> Component.literal("Vanish is off."), false);
        }
        Audit.log(source, player.getUUID(), "vanish", Boolean.toString(!desired), Boolean.toString(desired));
        return 1;
    }

    private static boolean restore(ServerPlayer player) {
        var data = Handbooks.persistent(player);
        GameType previous = GameType.byName(data.getString(PREVIOUS_MODE), GameType.SURVIVAL);
        RESTORING.set(player);
        try {
            if (player.gameMode.getGameModeForPlayer() != previous && !player.setGameMode(previous)) {
                return false;
            }
        } finally {
            RESTORING.remove();
        }
        data.remove(PREVIOUS_MODE);
        // The client must know the restored profile before receiving its entity spawn.
        var add = ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(player));
        player.serverLevel().getServer().getPlayerList().getPlayers().stream().filter(viewer -> viewer != player)
                .forEach(viewer -> viewer.connection.send(add));
        player.serverLevel().getChunkSource().move(player);
        return true;
    }
}
