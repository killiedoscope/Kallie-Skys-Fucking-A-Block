package dev.ksfab.core.configuration;

import java.net.URI;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class PresenceConfig {
    public enum Timer { MINECRAFT, WORLD, MULTIPLAYER, ACTIVITY }
    public enum Scene {
        STARTUP("Preparing for geological unemployment"), MENU("Considering the terms of employment"),
        CREATE("Preparing a geological inconvenience"), LOAD("Removing unnecessary geography"),
        CONNECT("Awaiting administrative approval"), PLAY("Shaking rocks for a living"),
        HANDBOOK("Reviewing mandatory documentation"), INVENTORY("Taking stock of questionable decisions"),
        INDUSTRIAL("Operating machinery without adequate supervision"), DIGITAL("Digitally misplacing net worth"),
        DEATH("Experiencing an occupational incident"), PAUSE("Taking an unauthorised break");

        public final String fallback;
        Scene(String fallback) { this.fallback = fallback; }
        String key() { return name().toLowerCase(Locale.ROOT); }
    }

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue ENABLED, SHOW_RANK, SHOW_DIFFICULTY, SHOW_QUESTS, SHOW_CHAPTER,
            SHOW_ACTIVITY, SHOW_MULTIPLAYER, SHOW_WORLD, SHOW_TIMER, HUMOUR, GENERIC_WHILE_HIDDEN, HUD, DEBUG;
    public static final ModConfigSpec.ConfigValue<String> APPLICATION_ID, LOGO, PACK_URL, COMMUNITY_URL;
    public static final ModConfigSpec.EnumValue<Timer> TIMER;
    public static final ModConfigSpec.IntValue INTERVAL;
    public static final EnumMap<Scene, ModConfigSpec.ConfigValue<List<? extends String>>> MESSAGES = new EnumMap<>(Scene.class);
    public static final EnumMap<Scene, ModConfigSpec.ConfigValue<String>> ART = new EnumMap<>(Scene.class);
    public static final EnumMap<dev.ksfab.core.difficulty.Tier, ModConfigSpec.ConfigValue<String>> DIFFICULTY_ART =
            new EnumMap<>(dev.ksfab.core.difficulty.Tier.class);

    static {
        var builder = new ModConfigSpec.Builder();
        ENABLED = builder.define("enabled", true);
        APPLICATION_ID = builder.define("applicationId", "1578540725400903735", value -> value instanceof String id
                && (id.isEmpty() || id.matches("[0-9]{17,20}")));
        SHOW_RANK = builder.define("showRank", false);
        SHOW_DIFFICULTY = builder.define("showDifficulty", false);
        SHOW_QUESTS = builder.define("showQuestCounts", false);
        SHOW_CHAPTER = builder.define("showChapter", false);
        SHOW_ACTIVITY = builder.define("showActivity", true);
        SHOW_MULTIPLAYER = builder.define("showMultiplayerStatus", false);
        SHOW_WORLD = builder.define("showSingleplayerWorldName", false);
        SHOW_TIMER = builder.define("showTimer", true);
        HUMOUR = builder.define("humorousMessages", true);
        GENERIC_WHILE_HIDDEN = builder.comment("Use a generic activity while vanished instead of clearing presence.")
                .define("genericWhileVanished", false);
        HUD = builder.define("showPrivateVanishHud", true);
        DEBUG = builder.define("debug", false);
        TIMER = builder.defineEnum("timerMode", Timer.WORLD);
        INTERVAL = builder.defineInRange("updateIntervalSeconds", 5, 4, 60);
        LOGO = builder.define("fallbackArtwork", "ksfab_k");
        PACK_URL = builder.define("modpackUrl", "");
        COMMUNITY_URL = builder.define("communityUrl", "");
        builder.push("messages");
        for (Scene scene : Scene.values()) {
            MESSAGES.put(scene, builder.defineListAllowEmpty(scene.key(), defaults(scene), () -> scene.fallback,
                    value -> value instanceof String text && !text.isBlank() && text.length() <= 120));
        }
        builder.pop().push("artwork");
        for (Scene scene : Scene.values()) {
            ART.put(scene, builder.define(scene.key(), ""));
        }
        for (var tier : dev.ksfab.core.difficulty.Tier.values()) {
            DIFFICULTY_ART.put(tier, builder.define("difficulty_" + tier.id, ""));
        }
        builder.pop();
        SPEC = builder.build();
    }

    private static List<String> defaults(Scene scene) {
        return switch (scene) {
            case MENU -> List.of(scene.fallback, "Awaiting administrative approval");
            case LOAD -> List.of(scene.fallback, "Establishing a hostile workplace");
            case PLAY -> List.of(scene.fallback, "Negotiating with gravity");
            case INDUSTRIAL -> List.of(scene.fallback, "Creating tomorrow's maintenance problems");
            case DIGITAL -> List.of(scene.fallback, "Engaging in premeditated hoarding");
            case HANDBOOK -> List.of(scene.fallback, "Pretending to read company policy");
            case DEATH -> List.of(scene.fallback, "Undergoing involuntary asset liquidation");
            case PAUSE -> List.of(scene.fallback, "Productivity temporarily suspended");
            default -> List.of(scene.fallback);
        };
    }

    public static String publicUrl(String value) {
        if (value.length() > 512) {
            return "";
        }
        try {
            URI url = URI.create(value);
            String host = url.getHost();
            if ("https".equalsIgnoreCase(url.getScheme()) && url.getUserInfo() == null && host != null
                    && host.matches("(?i)[a-z0-9.-]+[.][a-z]{2,63}")
                    && !host.toLowerCase(Locale.ROOT).matches(".*[.](local|internal|localhost|test|invalid|lan|home|corp)")) {
                return value;
            }
        } catch (IllegalArgumentException ignored) {
            // Invalid links are omitted.
        }
        return "";
    }

    private PresenceConfig() {}
}
