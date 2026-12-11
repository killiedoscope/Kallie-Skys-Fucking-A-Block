package dev.ksfab.core.events;

import dev.ksfab.core.statistics.EmployeeStatistics;
import dev.ksfab.core.administration.Audit;
import dev.ksfab.core.difficulty.DifficultyState;
import dev.ksfab.core.difficulty.Tier;
import dev.ksfab.core.islands.IslandOwnership;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public final class NightmareDirector {
    private static final int MAX_CONCURRENT = 2;
    private static final Map<Incident, ModConfigSpec.IntValue> WEIGHTS = new EnumMap<>(Incident.class);
    private static final Map<Incident, ModConfigSpec.IntValue> DURATIONS = new EnumMap<>(Incident.class);
    private static final ModConfigSpec.BooleanValue ENABLED;
    private static final ModConfigSpec.IntValue COOLDOWN;
    public static final ModConfigSpec SPEC;

    static {
        var builder = new ModConfigSpec.Builder();
        ENABLED = builder.define("enabled", true);
        COOLDOWN = builder.defineInRange("cooldownSeconds", 300, 20, 3600);
        for (Incident incident : Incident.values()) {
            builder.push(incident.id());
            WEIGHTS.put(incident, builder.defineInRange("weight", incident.weight, 0, 1000));
            DURATIONS.put(incident, builder.defineInRange("durationSeconds", 180, 10, 1800));
            builder.pop();
        }
        SPEC = builder.build();
    }

    private NightmareDirector() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(NightmareDirector::tick);
        NeoForge.EVENT_BUS.addListener(NightmareDirector::commands);
    }

    private static void tick(ServerTickEvent.Post event) {
        var server = event.getServer();
        if (!ENABLED.get() || server.getTickCount() % 100 != 0) {
            return;
        }
        long now = server.overworld().getGameTime();
        var difficulty = DifficultyState.get(server);
        var state = State.get(server);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (difficulty.effective(player.getUUID()) != Tier.NIGHTMARE || player.isSpectator()) {
                continue;
            }
            Timeline timeline = state.timeline(player.getUUID());
            if (now < timeline.next || activeCount(timeline, now) >= MAX_CONCURRENT) {
                continue;
            }
            timeline.next = now + 20L * (COOLDOWN.get() + player.getRandom().nextInt(61));
            state.setDirty();
            int weight = 0;
            for (Incident incident : Incident.values()) {
                if (!active(timeline, incident, now)) {
                    weight += WEIGHTS.get(incident).get();
                }
            }
            if (weight == 0) {
                continue;
            }
            int selection = player.getRandom().nextInt(weight);
            for (Incident incident : Incident.values()) {
                if (!active(timeline, incident, now)) {
                    selection -= WEIGHTS.get(incident).get();
                    if (selection < 0) {
                        start(state, timeline, incident, player, now);
                        break;
                    }
                }
            }
        }
    }

    private static void start(State state, Timeline timeline, Incident incident, ServerPlayer player, long now) {
        timeline.end.put(incident, now + 20L * DURATIONS.get(incident).get());
        state.setDirty();
        EmployeeStatistics.increment(player, EmployeeStatistics.Counter.NIGHTMARE_EVENTS_STARTED);
        player.sendSystemMessage(Component.literal("Management notice · " + incident.title));
    }

    private static int activeCount(Timeline timeline, long now) {
        return (int) timeline.end.values().stream().filter(end -> end > now).count();
    }

    private static boolean active(Timeline timeline, Incident incident, long now) {
        return timeline != null && timeline.end.getOrDefault(incident, 0L) > now;
    }

    private static boolean active(MinecraftServer server, UUID id, Incident incident) {
        return id != null && ENABLED.get() && DifficultyState.get(server).effective(id) == Tier.NIGHTMARE
                && active(State.get(server).timelines.get(id), incident, server.overworld().getGameTime());
    }

    public static double mutationMultiplier(ServerLevel level, BlockPos pos, boolean aviation) {
        UUID owner = IslandOwnership.ownerAt(level, pos);
        var server = level.getServer();
        return active(server, owner, Incident.NATURAL_SELECTION)
                || active(server, owner, aviation ? Incident.AERONAUTICAL_CONVENTION : Incident.STRUCTURAL_DISAGREEMENT) ? 2 : 1;
    }

    public static boolean reduceSpawns(ServerLevel level, BlockPos pos) {
        return active(level.getServer(), IslandOwnership.ownerAt(level, pos), Incident.SUSPICIOUS_TRANQUILLITY);
    }

    public static int pebbleYield(MinecraftServer server, UUID player, int count) {
        if (count > 0 && active(server, player, Incident.ECONOMIC_RECESSION)) {
            return Math.max(1, count / 2);
        }
        return count;
    }

    public static double lossMultiplier(ServerPlayer player) {
        var server = player.serverLevel().getServer();
        if (active(server, player.getUUID(), Incident.ADMINISTRATIVE_ERROR)) {
            return 0.5;
        }
        if (active(server, player.getUUID(), Incident.NATURAL_SELECTION)) {
            return 1.25;
        }
        return 1.0;
    }

    private static void commands(RegisterCommandsEvent event) {
        var events = Commands.literal("event");
        events.then(Commands.literal("inspect").then(Commands.argument("player", EntityArgument.player()).executes(ctx -> {
            ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
            var server = ctx.getSource().getServer();
            var timeline = State.get(server).timelines.get(player.getUUID());
            long now = server.overworld().getGameTime();
            var labels = java.util.Arrays.stream(Incident.values()).filter(value -> active(timeline, value, now))
                    .map(value -> value.title).toList();
            ctx.getSource().sendSuccess(() -> Component.literal(labels.isEmpty() ? "No active events" : String.join(", ", labels)), false);
            return labels.size();
        })));
        for (boolean starting : new boolean[]{true, false}) {
            var action = Commands.literal(starting ? "start" : "stop");
            for (Incident incident : Incident.values()) {
                action.then(Commands.literal(incident.id()).then(Commands.argument("player", EntityArgument.player()).executes(ctx -> {
                    ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
                    var server = ctx.getSource().getServer();
                    if (!ENABLED.get() || DifficultyState.get(server).effective(player.getUUID()) != Tier.NIGHTMARE) {
                        ctx.getSource().sendFailure(Component.literal("An enabled Nightmare event director and Nightmare player are required."));
                        return 0;
                    }
                    long now = server.overworld().getGameTime();
                    State state = State.get(server);
                    Timeline timeline = state.timeline(player.getUUID());
                    boolean previous = active(timeline, incident, now);
                    if (starting && !previous && activeCount(timeline, now) >= MAX_CONCURRENT) {
                        ctx.getSource().sendFailure(Component.literal("The player already has two active events."));
                        return 0;
                    }
                    if (starting) {
                        start(state, timeline, incident, player, now);
                    } else {
                        timeline.end.remove(incident);
                        state.setDirty();
                    }
                    Audit.log(ctx.getSource(), player.getUUID(), "event." + incident.id(),
                            Boolean.toString(previous), Boolean.toString(starting));
                    return 1;
                })));
            }
            events.then(action);
        }
        event.getDispatcher().register(Commands.literal("ksfab").requires(source -> source.hasPermission(2)).then(events));
    }

    private enum Incident {
        STRUCTURAL_DISAGREEMENT("Structural Disagreement", 20),
        AERONAUTICAL_CONVENTION("Aeronautical Convention", 15),
        ECONOMIC_RECESSION("Economic Recession", 15),
        SUSPICIOUS_TRANQUILLITY("Suspicious Tranquillity", 15),
        NATURAL_SELECTION("Natural Selection", 10),
        ADMINISTRATIVE_ERROR("Administrative Error", 10);

        final String title;
        final int weight;

        Incident(String title, int weight) {
            this.title = title;
            this.weight = weight;
        }

        String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private static final class Timeline {
        final Map<Incident, Long> end = new EnumMap<>(Incident.class);
        long next;
    }

    private static final class State extends SavedData {
        private static final Factory<State> FACTORY = new Factory<>(State::new, State::load, null);
        final Map<UUID, Timeline> timelines = new HashMap<>();

        static State get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "ksfab_nightmare");
        }

        Timeline timeline(UUID id) {
            return timelines.computeIfAbsent(id, ignored -> new Timeline());
        }

        private static State load(CompoundTag data, HolderLookup.Provider registries) {
            State state = new State();
            CompoundTag players = data.getCompound("players");
            for (String key : players.getAllKeys()) {
                UUID id;
                try {
                    id = UUID.fromString(key);
                } catch (IllegalArgumentException malformed) {
                    continue;
                }
                CompoundTag tag = players.getCompound(key);
                Timeline timeline = state.timeline(id);
                timeline.next = tag.getLong("next");
                for (Incident incident : Incident.values()) {
                    long end = tag.getLong(incident.id());
                    if (end > 0) {
                        timeline.end.put(incident, end);
                    }
                }
            }
            return state;
        }

        @Override
        public CompoundTag save(CompoundTag data, HolderLookup.Provider registries) {
            CompoundTag players = new CompoundTag();
            timelines.forEach((id, timeline) -> {
                CompoundTag tag = new CompoundTag();
                tag.putLong("next", timeline.next);
                timeline.end.forEach((incident, end) -> tag.putLong(incident.id(), end));
                players.put(id.toString(), tag);
            });
            data.putInt("version", 1);
            data.put("players", players);
            return data;
        }
    }
}
