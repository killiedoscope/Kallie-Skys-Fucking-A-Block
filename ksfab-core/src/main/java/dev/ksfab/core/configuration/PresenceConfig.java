package dev.ksfab.core.configuration;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class PresenceConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.ConfigValue<String> APPLICATION_ID;

    static {
        var builder = new ModConfigSpec.Builder();
        ENABLED = builder.define("enabled", true);
        APPLICATION_ID = builder.comment("Public Application ID for the Rich Presence application. Leave blank to disable.")
                .define("applicationId", "1578540725400903735", value -> value instanceof String id
                        && (id.isEmpty() || id.matches("[0-9]{17,20}")));
        SPEC = builder.build();
    }

    private PresenceConfig() {}
}
