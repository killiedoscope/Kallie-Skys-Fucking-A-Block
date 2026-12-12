package dev.ksfab.core.mixin;

import dev.ksfab.core.vanish.Vanish;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
abstract class VanishTrackingMixin {
    @Inject(method = "broadcastToPlayer", at = @At("HEAD"), cancellable = true)
    private void ksfab$hideEntity(ServerPlayer viewer, CallbackInfoReturnable<Boolean> callback) {
        if (Vanish.isHidden((ServerPlayer) (Object) this)) {
            callback.setReturnValue(false);
        }
    }

    @WrapOperation(method = "die", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/players/PlayerList;broadcastSystemMessage(Lnet/minecraft/network/chat/Component;Z)V"))
    private void ksfab$hideDeath(PlayerList list, Component text, boolean overlay, Operation<Void> original) {
        if (!Vanish.isHidden((ServerPlayer) (Object) this)) {
            original.call(list, text, overlay);
        }
    }

    @WrapOperation(method = "die", at = {@At(value = "INVOKE",
            target = "Lnet/minecraft/server/players/PlayerList;broadcastSystemToTeam(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/network/chat/Component;)V"),
            @At(value = "INVOKE",
            target = "Lnet/minecraft/server/players/PlayerList;broadcastSystemToAllExceptTeam(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/network/chat/Component;)V")})
    private void ksfab$hideTeamDeath(PlayerList list, Player player, Component text, Operation<Void> original) {
        if (!Vanish.hiddenEntity(player)) {
            original.call(list, player, text);
        }
    }
}
