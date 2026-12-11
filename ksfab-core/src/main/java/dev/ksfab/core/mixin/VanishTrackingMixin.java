package dev.ksfab.core.mixin;

import dev.ksfab.core.vanish.Vanish;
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

    @Inject(method = "setGameMode", at = @At("HEAD"), cancellable = true)
    private void ksfab$holdSpectator(net.minecraft.world.level.GameType mode, CallbackInfoReturnable<Boolean> callback) {
        // External gamemode changes must go through /vanish off first.
        if (mode != net.minecraft.world.level.GameType.SPECTATOR && Vanish.blockModeChange((ServerPlayer) (Object) this)) {
            callback.setReturnValue(false);
        }
    }
}
