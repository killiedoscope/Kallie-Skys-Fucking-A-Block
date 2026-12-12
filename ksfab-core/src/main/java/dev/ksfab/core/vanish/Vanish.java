package dev.ksfab.core.vanish;

import dev.ksfab.core.administration.Audit;
import dev.ksfab.core.handbook.Handbooks;
import java.util.List;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

public final class Vanish {
    private static final String STATE = "ksfab_core:vanish_profile_v2";
    private static final String PREVIOUS_MODE = "ksfab_core:vanish_previous_mode_v1";

    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue NO_COLLISION, NO_TRIGGERS, NO_PICKUP, IGNORE_MOBS, IGNORE_SPAWNS;
    static {
        var builder = new ModConfigSpec.Builder();
        NO_COLLISION = builder.define("suppressCollision", true);
        NO_TRIGGERS = builder.define("ignoreBlockTriggers", true);
        NO_PICKUP = builder.define("suppressPickup", true);
        IGNORE_MOBS = builder.define("ignoreHostileTargeting", true);
        IGNORE_SPAWNS = builder.define("ignoreNaturalSpawnDistance", true);
        SPEC = builder.build();
    }

    private Vanish() {}

    public static boolean skipsCollision(net.minecraft.world.entity.Entity entity) {
        return hiddenEntity(entity) && NO_COLLISION.get();
    }

    public static boolean skipsTriggers(net.minecraft.world.entity.Entity entity) {
        return hiddenEntity(entity) && NO_TRIGGERS.get();
    }

    public static boolean skipsSpawnDistance(net.minecraft.world.entity.Entity entity) {
        return hiddenEntity(entity) && IGNORE_SPAWNS.get();
    }

    private static boolean skipsPickup(net.minecraft.world.entity.Entity entity) {
        return entity instanceof ServerPlayer player && isHidden(player)
                && (profile(player) == Profile.OBSERVATION || NO_PICKUP.get());
    }

    public static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(Vanish::commands);
        bus.<PlayerEvent.PlayerLoggedInEvent>addListener(event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                if (isHidden(player) && !player.hasPermissions(2)) {
                    change(player, null);
                } else if (isHidden(player)) {
                    Handbooks.persistent(player).putString(STATE, profile(player).name());
                    Handbooks.persistent(player).remove(PREVIOUS_MODE);
                }
                VanishNetwork.sync(player);
            }
        });
        bus.<PlayerEvent.PlayerRespawnEvent>addListener(event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                VanishNetwork.sync(player);
            }
        });
        bus.<PlayerEvent.PlayerChangedDimensionEvent>addListener(event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                VanishNetwork.sync(player);
            }
        });
        bus.<PlayerTickEvent.Post>addListener(event -> {
            if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 0 && isHidden(player)) {
                if (!player.hasPermissions(2)) {
                    change(player, null);
                    Audit.log(player, player.getUUID(), "vanish.permission_revoked", "hidden", "visible");
                } else {
                    VanishNetwork.sync(player);
                }
            }
        });
        bus.<ItemEntityPickupEvent.Pre>addListener(event -> {
            if (skipsPickup(event.getPlayer())) {
                event.setCanPickup(TriState.FALSE);
            }
        });
        bus.<net.neoforged.neoforge.event.entity.player.PlayerXpEvent.PickupXp>addListener(event -> {
            if (skipsPickup(event.getEntity())) {
                event.setCanceled(true);
            }
        });
        bus.<LivingChangeTargetEvent>addListener(event -> {
            if (event.getEntity() instanceof Enemy && event.getNewAboutToBeSetTarget() instanceof ServerPlayer player
                    && isHidden(player) && IGNORE_MOBS.get()) {
                event.setNewAboutToBeSetTarget(null);
            }
        });
        bus.<PlayerInteractEvent.LeftClickBlock>addListener(event -> {
            if (observing(event.getEntity())) event.setCanceled(true);
        });
        bus.<PlayerInteractEvent.RightClickBlock>addListener(event -> {
            if (observing(event.getEntity())) event.setCanceled(true);
        });
        bus.<PlayerInteractEvent.RightClickItem>addListener(event -> {
            if (observing(event.getEntity())) event.setCanceled(true);
        });
        bus.<PlayerInteractEvent.EntityInteractSpecific>addListener(event -> {
            if (observing(event.getEntity())) event.setCanceled(true);
        });
        bus.<PlayerInteractEvent.EntityInteract>addListener(event -> {
            if (observing(event.getEntity())) event.setCanceled(true);
        });
        bus.<net.neoforged.neoforge.event.entity.player.AttackEntityEvent>addListener(event -> {
            if (observing(event.getEntity())) event.setCanceled(true);
        });
        bus.<ServerChatEvent>addListener(event -> {
            if (isHidden(event.getPlayer())) {
                event.setCanceled(true);
                event.getPlayer().sendSystemMessage(Component.literal("Public chat is disabled while vanished."));
            }
        });
    }

    public static boolean isHidden(ServerPlayer player) {
        var data = player.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
        return data.contains(STATE, Tag.TAG_STRING) || data.contains(PREVIOUS_MODE, Tag.TAG_STRING);
    }

    public static boolean hiddenEntity(net.minecraft.world.entity.Entity entity) {
        return entity instanceof ServerPlayer player && isHidden(player);
    }

    private static boolean observing(net.minecraft.world.entity.Entity entity) {
        return entity instanceof ServerPlayer player && isHidden(player) && profile(player) == Profile.OBSERVATION;
    }

    public static Profile profile(ServerPlayer player) {
        return "OBSERVATION".equals(Handbooks.persistent(player).getString(STATE))
                ? Profile.OBSERVATION : Profile.ADMINISTRATIVE;
    }

    private static void commands(RegisterCommandsEvent event) {
        var root = Commands.literal("vanish").requires(source -> source.hasPermission(2));
        root.then(Commands.literal("list").executes(context -> {
            var source = context.getSource();
            var hidden = source.getServer().getPlayerList().getPlayers().stream().filter(Vanish::isHidden).toList();
            source.sendSuccess(() -> Component.literal("Vanished · " + String.join(", ",
                    hidden.stream().map(ServerPlayer::getScoreboardName).toList())), false);
            return hidden.size();
        }));
        root.executes(context -> apply(context.getSource(), !isHidden(context.getSource().getPlayerOrException())));
        root.then(Commands.literal("on").executes(context -> apply(context.getSource(), true)));
        root.then(Commands.literal("off").executes(context -> apply(context.getSource(), false)));
        root.then(Commands.literal("status").executes(context -> status(context.getSource())));
        var profiles = Commands.literal("profile");
        for (Profile profile : Profile.values()) {
            profiles.then(Commands.literal(profile.id()).executes(context -> {
                var source = context.getSource();
                var player = source.getPlayerOrException();
                String previous = isHidden(player) ? profile(player).id() : "visible";
                change(player, profile);
                audit(source, player, "vanish.profile", previous, profile.id());
                return status(source);
            }));
        }
        root.then(profiles);
        for (GameType mode : List.of(GameType.CREATIVE, GameType.SPECTATOR, GameType.SURVIVAL)) {
            root.then(Commands.literal(mode.getName()).requires(source -> source.hasPermission(2)).executes(context -> {
                var source = context.getSource();
                var player = source.getPlayerOrException();
                var previous = player.gameMode.getGameModeForPlayer();
                if (previous != mode && !player.setGameMode(mode)) {
                    source.sendFailure(Component.literal("The game mode change was rejected."));
                    return 0;
                }
                change(player, isHidden(player) ? profile(player) : Profile.ADMINISTRATIVE);
                audit(source, player, "vanish.gamemode", previous.getName(), mode.getName());
                return status(source);
            }));
        }
        event.getDispatcher().register(root);
    }

    private static int status(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var player = source.getPlayerOrException();
        boolean hidden = isHidden(player);
        source.sendSuccess(() -> Component.literal((hidden ? "Vanished · " + profile(player).id() : "Visible")
                + " · " + player.gameMode.getGameModeForPlayer().getName()), false);
        return hidden ? 1 : 0;
    }

    private static int apply(CommandSourceStack source, boolean desired) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (desired == isHidden(player)) {
            return status(source);
        }
        change(player, desired ? Profile.ADMINISTRATIVE : null);
        audit(source, player, "vanish", Boolean.toString(!desired), Boolean.toString(desired));
        status(source);
        return 1;
    }

    private static void change(ServerPlayer player, Profile profile) {
        boolean wasHidden = isHidden(player);
        var data = Handbooks.persistent(player);
        data.remove(PREVIOUS_MODE);
        if (profile == null) {
            data.remove(STATE);
        } else {
            data.putString(STATE, profile.name());
        }
        if (wasHidden != (profile != null)) {
            var viewers = player.serverLevel().getServer().getPlayerList().getPlayers();
            if (profile != null) {
                player.serverLevel().getChunkSource().move(player);
                var remove = new ClientboundPlayerInfoRemovePacket(List.of(player.getUUID()));
                viewers.stream().filter(viewer -> viewer != player).forEach(viewer -> viewer.connection.send(remove));
            } else {
                var add = ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(player));
                viewers.stream().filter(viewer -> viewer != player).forEach(viewer -> viewer.connection.send(add));
                player.serverLevel().getChunkSource().move(player);
            }
        }
        VanishNetwork.sync(player);
    }

    private static void audit(CommandSourceStack source, ServerPlayer player, String action, String previous, String next) {
        Audit.log(source, player.getUUID(), action + "@" + player.serverLevel().dimension().location(), previous, next);
    }

    public enum Profile {
        ADMINISTRATIVE, OBSERVATION;

        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }
}
