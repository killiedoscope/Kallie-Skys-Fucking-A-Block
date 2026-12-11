package dev.ksfab.core.mixin;

import com.mojang.brigadier.CommandDispatcher;
import dev.ksfab.core.difficulty.DifficultyCommands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.commands.DifficultyCommand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DifficultyCommand.class)
abstract class DifficultyCommandMixin {
    @Inject(method = "register", at = @At("HEAD"), cancellable = true)
    private static void ksfab$register(CommandDispatcher<CommandSourceStack> dispatcher, CallbackInfo callback) {
        DifficultyCommands.register(dispatcher);
        callback.cancel();
    }
}
