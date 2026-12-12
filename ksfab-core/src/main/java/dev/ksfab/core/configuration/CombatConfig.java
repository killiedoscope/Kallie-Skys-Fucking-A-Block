package dev.ksfab.core.configuration;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class CombatConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> ALLOW;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> DENY;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("hostileScaling");
        ENABLED = builder.define("enabled", true);
        ALLOW = builder.comment("An empty list allows every monster outside the deny list.")
                .defineListAllowEmpty("allow", List.of(), () -> "minecraft:zombie", CombatConfig::validId);
        DENY = builder.comment("These entity IDs take priority over the allow list.")
                .defineListAllowEmpty("deny", List.of("minecraft:wither", "minecraft:ender_dragon"),
                        () -> "minecraft:zombie", CombatConfig::validId);
        builder.pop();
        SPEC = builder.build();
    }

    private CombatConfig() {}

    private static boolean validId(Object value) {
        return value instanceof String id && id.contains(":") && ResourceLocation.tryParse(id) != null;
    }
}
