package dev.ksfab.core.mixin;

import dev.ksfab.core.vanish.Vanish;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
abstract class VanishInteractionMixin {
    @Inject(method = "push(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void ksfab$skipHiddenCollision(Entity other, CallbackInfo callback) {
        if (Vanish.skipsCollision((Entity) (Object) this) || Vanish.skipsCollision(other)) {
            callback.cancel();
        }
    }

    @Inject(method = "isIgnoringBlockTriggers", at = @At("HEAD"), cancellable = true)
    private void ksfab$skipHiddenBlockTriggers(CallbackInfoReturnable<Boolean> callback) {
        if (Vanish.skipsTriggers((Entity) (Object) this)) {
            callback.setReturnValue(true);
        }
    }
}
