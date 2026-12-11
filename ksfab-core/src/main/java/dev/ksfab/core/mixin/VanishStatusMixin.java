package dev.ksfab.core.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ksfab.core.vanish.Vanish;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MinecraftServer.class)
abstract class VanishStatusMixin {
    @WrapOperation(method = "buildPlayerStatus", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/players/PlayerList;getPlayers()Ljava/util/List;"))
    private List<ServerPlayer> ksfab$hideFromServerPing(PlayerList list, Operation<List<ServerPlayer>> original) {
        return original.call(list).stream().filter(player -> !Vanish.isHidden(player)).toList();
    }
}
