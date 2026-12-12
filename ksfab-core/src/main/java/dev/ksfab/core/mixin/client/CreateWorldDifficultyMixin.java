package dev.ksfab.core.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ksfab.core.difficulty.InitialDifficulty;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.core.LayeredRegistryAccess;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.WorldData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CreateWorldScreen.class)
abstract class CreateWorldDifficultyMixin {
    @Shadow public abstract WorldCreationUiState getUiState();

    @WrapOperation(method = "createNewWorld", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/worldselection/WorldOpenFlows;createLevelFromExistingSettings("
                    + "Lnet/minecraft/world/level/storage/LevelStorageSource$LevelStorageAccess;"
                    + "Lnet/minecraft/server/ReloadableServerResources;Lnet/minecraft/core/LayeredRegistryAccess;"
                    + "Lnet/minecraft/world/level/storage/WorldData;)V"))
    private void ksfab$passCreationTier(WorldOpenFlows flows, LevelStorageSource.LevelStorageAccess storage,
                                         ReloadableServerResources resources, LayeredRegistryAccess<RegistryLayer> registries,
                                         WorldData worldData, Operation<Void> original) {
        if (!getUiState().isDebug()) {
            ((InitialDifficulty) worldData).ksfab$initialTier(((InitialDifficulty) getUiState()).ksfab$initialTier());
            worldData.setDifficulty(Difficulty.HARD);
        }
        original.call(flows, storage, resources, registries, worldData);
    }
}
