package dev.ksfab.core.administration;

import dev.ksfab.core.difficulty.DifficultyState;
import dev.ksfab.core.islands.IslandOwnership;
import dev.ksfab.core.progression.Geology;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public final class Diagnostics {
    private Diagnostics() {}

    public static void register(RegisterCommandsEvent event) {
        var debug = Commands.literal("debug")
                .then(Commands.literal("player").then(Commands.argument("player", EntityArgument.player()).executes(ctx -> {
                    var player = EntityArgument.getPlayer(ctx, "player");
                    var source = ctx.getSource();
                    var state = DifficultyState.get(source.getServer());
                    source.sendSuccess(() -> Component.literal("%s %s · world %s · personal %s · renewable stone %s"
                            .formatted(player.getGameProfile().getName(), player.getUUID(), state.global().title,
                                    state.effective(player.getUUID()).title, Geology.hasRenewableStone(player))), false);
                    return 1;
                })))
                .then(Commands.literal("island").then(Commands.argument("player", EntityArgument.player()).executes(ctx -> {
                    var player = EntityArgument.getPlayer(ctx, "player");
                    var owner = IslandOwnership.ownerAt(player.serverLevel(), player.blockPosition());
                    var tier = IslandOwnership.tierAt(player.serverLevel(), player.blockPosition());
                    ctx.getSource().sendSuccess(() -> Component.literal("Island at %s · owner %s · %s".formatted(
                            player.blockPosition().toShortString(), owner == null ? "unassigned" : owner, tier.title)), false);
                    return 1;
                })));
        event.getDispatcher().register(Commands.literal("ksfab").requires(source -> source.hasPermission(2)).then(debug));
    }
}
