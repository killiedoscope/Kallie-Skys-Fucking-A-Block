package dev.ksfab.core.configuration;

import dev.ksfab.core.difficulty.Tier;
import java.util.EnumMap;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class MutationConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue DEMOLITION_COOLDOWN;
    private static final Map<Tier, ModConfigSpec.DoubleValue> DEMOLITION = new EnumMap<>(Tier.class);
    private static final Map<Tier, ModConfigSpec.DoubleValue> AVIATION = new EnumMap<>(Tier.class);

    static {
        var builder = new ModConfigSpec.Builder();
        builder.comment("Probability per naturally spawned zombie").push("aeronauticalEngineer");
        for (Tier tier : Tier.values()) {
            AVIATION.put(tier, builder.defineInRange(tier.id, tier.aviationChance, 0, 1));
        }
        builder.pop();
        builder.push("demolitionist");
        for (Tier tier : Tier.values()) {
            DEMOLITION.put(tier, builder.defineInRange(tier.id, tier.demolitionChance, 0, 1));
        }
        DEMOLITION_COOLDOWN = builder.defineInRange("cooldownTicks", 100, 20, 1200);
        builder.pop();
        SPEC = builder.build();
    }

    public static double demolitionChance(Tier tier) {
        return DEMOLITION.get(tier).get();
    }

    private MutationConfig() {}

    public static double aviationChance(Tier tier) {
        return AVIATION.get(tier).get();
    }
}
