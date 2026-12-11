package dev.ksfab.core.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ksfab.core.vanish.Vanish;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.commands.ListPlayersCommand;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ListPlayersCommand.class)
abstract class VanishListMixin {
    @WrapOperation(method = "format", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/players/PlayerList;getPlayers()Ljava/util/List;"))
    private static List<ServerPlayer> ksfab$hideFromList(PlayerList list, Operation<List<ServerPlayer>> original,
                                                        @Local(argsOnly = true) CommandSourceStack source) {
        var players = original.call(list);
        return source.hasPermission(2) ? players : players.stream().filter(player -> !Vanish.isHidden(player)).toList();
    }
}
