package dev.ksfab.core.difficulty;

/** Carries the world-creation selection until the integrated server opens its saved data. */
public interface InitialDifficulty {
    Tier ksfab$initialTier();

    void ksfab$initialTier(Tier tier);
}
