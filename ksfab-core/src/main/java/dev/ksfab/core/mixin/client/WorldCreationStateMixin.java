package dev.ksfab.core.mixin.client;

import dev.ksfab.core.difficulty.InitialDifficulty;
import dev.ksfab.core.difficulty.Tier;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(WorldCreationUiState.class)
abstract class WorldCreationStateMixin implements InitialDifficulty {
    @Unique private Tier ksfab$tier = Tier.TOO_YOUNG_TO_DIE;

    @Override
    public Tier ksfab$initialTier() {
        return ksfab$tier;
    }

    @Override
    public void ksfab$initialTier(Tier tier) {
        ksfab$tier = tier;
    }
}
