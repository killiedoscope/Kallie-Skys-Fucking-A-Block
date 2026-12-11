package dev.ksfab.core.difficulty;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import dev.ksfab.core.networking.DifficultyNetwork;
import dev.ksfab.core.administration.Audit;
import java.util.Collection;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class DifficultyCommands {
    private static final SimpleCommandExceptionType LOCKED =
            new SimpleCommandExceptionType(Component.literal("World difficulty is locked."));

    private DifficultyCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("difficulty")
                .requires(source -> source.hasPermission(2))
                .executes(context -> reportGlobal(context.getSource()));

        for (Tier tier : Tier.values()) {
            root.then(Commands.literal(tier.id)
                    .executes(context -> setGlobal(context.getSource(), tier))
                    .then(Commands.argument("players", EntityArgument.players())
                            .executes(context -> updatePlayers(context.getSource(),
                                    EntityArgument.getPlayers(context, "players"), tier))));
        }
        root.then(Commands.literal("reset")
                .then(Commands.argument("players", EntityArgument.players())
                        .executes(context -> updatePlayers(context.getSource(),
                                EntityArgument.getPlayers(context, "players"), null))));
        root.then(Commands.literal("inspect")
                .then(Commands.argument("players", EntityArgument.players())
                        .executes(context -> inspect(context.getSource(),
                                EntityArgument.getPlayers(context, "players")))));
        dispatcher.register(root);
    }

    private static int reportGlobal(CommandSourceStack source) {
        Tier tier = DifficultyState.get(source.getServer()).global();
        source.sendSuccess(() -> Component.literal("KSFAB world difficulty is " + tier.title), false);
        return tier.ordinal() + 1;
    }

    private static int setGlobal(CommandSourceStack source, Tier tier) throws CommandSyntaxException {
        if (DifficultyState.get(source.getServer()).isLocked(source.getServer())) {
            throw LOCKED.create();
        }

        var state = DifficultyState.get(source.getServer());
        Tier previous = state.global();
        state.setGlobal(tier);
        Audit.log(source, null, "difficulty.global", previous.id, tier.id);
        DifficultyNetwork.broadcast(source.getServer());
        source.sendSuccess(() -> Component.literal("KSFAB world difficulty set to " + tier.title), true);
        return 1;
    }

    private static int updatePlayers(CommandSourceStack source, Collection<ServerPlayer> players, Tier tier) {
        DifficultyState state = DifficultyState.get(source.getServer());
        for (ServerPlayer player : players) {
            String previous = state.hasOverride(player.getUUID()) ? state.effective(player.getUUID()).id : "inherit";
            if (tier == null) {
                state.reset(player.getUUID());
            } else {
                state.setOverride(player.getUUID(), tier);
            }
            player.sendSystemMessage(Component.literal("Your working conditions have been revised by management. "
                    + "An appeal process has not been implemented."));
            Audit.log(source, player.getUUID(), "difficulty.personal", previous, tier == null ? "inherit" : tier.id);
            DifficultyNetwork.send(player);
            player.sendSystemMessage(Component.literal("Effective difficulty: " + state.effective(player.getUUID()).title));
        }
        source.sendSuccess(() -> Component.literal("Updated difficulty for " + players.size() + " player(s)."), true);
        return players.size();
    }

    private static int inspect(CommandSourceStack source, Collection<ServerPlayer> players) {
        DifficultyState state = DifficultyState.get(source.getServer());
        for (ServerPlayer player : players) {
            boolean overridden = state.hasOverride(player.getUUID());
            source.sendSuccess(() -> Component.literal(player.getGameProfile().getName() + ": "
                    + state.effective(player.getUUID()).title + (overridden ? " (personal override)" : " (world)")), false);
        }
        return players.size();
    }
}
