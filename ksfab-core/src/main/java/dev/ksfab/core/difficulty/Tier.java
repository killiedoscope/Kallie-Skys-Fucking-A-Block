package dev.ksfab.core.difficulty;

import java.util.Arrays;
import java.util.Optional;

public enum Tier {
    TOO_YOUNG_TO_DIE("too_young_to_die", "I'm Too Young to Die", 2, 2, 12, 15, 0.01, 0.10),
    NOT_TOO_ROUGH("not_too_rough", "Hey, Not Too Rough", 4, 2.5, 12, 7, 0.02, 0.15),
    HURT_ME_PLENTY("hurt_me_plenty", "Hurt Me Plenty", 8, 4, 14, 7, 0.05, 0.35),
    ULTRA_VIOLENCE("ultra_violence", "Ultra-Violence", 16, 8, 14, 3, 0.10, 0.60),
    NIGHTMARE("nightmare", "Nightmare!", 16, 8, 14, 3, 0.10, 0.60);

    public final String id;
    public final String title;
    public final double health;
    public final double damage;
    public final int blockLight;
    public final int spawnDistance;
    public final double aviationChance;
    public final double demolitionChance;

    Tier(String id, String title, double health, double damage, int blockLight, int spawnDistance,
         double aviationChance, double demolitionChance) {
        this.id = id;
        this.title = title;
        this.health = health;
        this.damage = damage;
        this.blockLight = blockLight;
        this.spawnDistance = spawnDistance;
        this.aviationChance = aviationChance;
        this.demolitionChance = demolitionChance;
    }

    public static Optional<Tier> parse(String id) {
        return Arrays.stream(values()).filter(tier -> tier.id.equals(id)).findFirst();
    }
}
