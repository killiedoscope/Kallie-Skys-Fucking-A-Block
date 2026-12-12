package dev.ksfab.core.mixin;

import dev.ksfab.core.networking.DifficultyNetwork;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Difficulty;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
abstract class ServerDifficultyMixin {
    @ModifyVariable(method = "setDifficulty", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private Difficulty ksfab$useVanillaHard(Difficulty requested) {
        return Difficulty.HARD;
    }

    @Inject(method = "setDifficultyLocked", at = @At("TAIL"))
    private void ksfab$broadcastLock(boolean locked, CallbackInfo callback) {
        DifficultyNetwork.broadcast((MinecraftServer) (Object) this);
    }
}
