package dev.ksfab.core.mixin;

import dev.ksfab.core.difficulty.InitialDifficulty;
import dev.ksfab.core.difficulty.Tier;
import net.minecraft.world.level.storage.PrimaryLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(PrimaryLevelData.class)
abstract class InitialDifficultyMixin implements InitialDifficulty {
    @Unique private Tier ksfab$tier;

    @Override
    public Tier ksfab$initialTier() {
        return ksfab$tier;
    }

    @Override
    public void ksfab$initialTier(Tier tier) {
        ksfab$tier = tier;
    }
}
