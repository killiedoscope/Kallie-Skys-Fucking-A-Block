package dev.ksfab.core.discord;

import dev.ksfab.core.statistics.EmployeeRanks;
import dev.ksfab.core.statistics.EmployeeStatistics;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import dev.ksfab.core.death.VoidRecovery;
import dev.ksfab.core.difficulty.DifficultyState;
import dev.ksfab.core.difficulty.Tier;
import dev.ksfab.core.handbook.Handbooks;
import dev.ksfab.core.networking.DifficultyNetwork;
import dev.ksfab.core.progression.Geology;
import dev.ksfab.core.vanish.Vanish;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

public final class DiscordBridge {
    private static final String PATH = "/v1/admin";
    private static final int MAX_BODY = 2048;
    private static final int WINDOW_SECONDS = 30;
    private static final int REQUESTS_PER_MINUTE = 60;
    private static final Gson JSON = new Gson();
    private static final Set<String> ACTIONS = Set.of("server.status", "employee.inspect", "employee.difficulty",
            "employee.incidents", "handbook.issue");
    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue ENABLED;
    private static final ModConfigSpec.IntValue PORT;
    private static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> ACTORS;
    private static DiscordBridge active;

    static {
        var builder = new ModConfigSpec.Builder();
        ENABLED = builder.define("enabled", false);
        PORT = builder.defineInRange("port", 27631, 1024, 65535);
        ACTORS = builder.comment("Discord user IDs authorised to use the local bridge.")
                .defineListAllowEmpty("allowedDiscordUserIds", java.util.List.of(), () -> "123456789012345678",
                        value -> value instanceof String id && id.matches("[0-9]{16,20}"));
        SPEC = builder.build();
    }

    private final MinecraftServer game;
    private final HttpServer http;
    private final ThreadPoolExecutor workers;
    private final ScheduledThreadPoolExecutor deadlines;
    private final byte[] secret;
    private final Set<String> actors;
    private final Map<String, Long> nonces = new HashMap<>();
    private long rateWindow = System.nanoTime();
    private int used;
    private volatile boolean closing;

    private DiscordBridge(MinecraftServer game, byte[] secret, Set<String> actors) throws IOException {
        this.game = game;
        this.secret = secret.clone();
        this.actors = actors;
        http = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), PORT.get()), 8);
        workers = new ThreadPoolExecutor(2, 2, 0L, TimeUnit.SECONDS, new ArrayBlockingQueue<>(8),
                Thread.ofPlatform().daemon().name("ksfab-discord-http-", 0).factory());
        deadlines = new ScheduledThreadPoolExecutor(1, Thread.ofPlatform().daemon().name("ksfab-discord-deadline").factory());
        deadlines.setRemoveOnCancelPolicy(true);
        http.setExecutor(workers);
        http.createContext(PATH, this::handle);
        http.start();
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(DiscordBridge::start);
        NeoForge.EVENT_BUS.addListener(DiscordBridge::stop);
    }

    private static void start(ServerStartedEvent event) {
        if (!(event.getServer() instanceof DedicatedServer) || !ENABLED.get()) {
            return;
        }
        try {
            String configured = System.getenv("KSFAB_DISCORD_BRIDGE_SECRET");
            Set<String> actors = Set.copyOf(ACTORS.get());
            byte[] secret = configured == null ? new byte[0] : Base64.getUrlDecoder().decode(configured);
            if (secret.length < 32 || actors.isEmpty()) {
                LogUtils.getLogger().warn("KSFAB Discord bridge needs a 32-byte secret and at least one allowed Discord user ID.");
                return;
            }
            active = new DiscordBridge(event.getServer(), secret, actors);
            LogUtils.getLogger().info("KSFAB Discord bridge listening on 127.0.0.1:{}", PORT.get());
        } catch (IOException | IllegalArgumentException | LinkageError error) {
            LogUtils.getLogger().warn("KSFAB Discord bridge could not start ({})", error.getClass().getSimpleName());
        }
    }

    private static void stop(ServerStoppingEvent event) {
        if (active != null && active.game == event.getServer()) {
            active.closing = true;
            active.http.stop(0);
            active.workers.shutdownNow();
            active.deadlines.shutdownNow();
            active = null;
        }
    }

    private void handle(HttpExchange exchange) throws IOException {
        var deadline = deadlines.schedule(exchange::close, 5, TimeUnit.SECONDS);
        try (exchange) {
            if (closing || !exchange.getRequestMethod().equals("POST") || !exchange.getRequestURI().toString().equals(PATH)) {
                reply(exchange, 404, Map.of("error", "unknown_endpoint"));
                return;
            }
            if (!takeRateSlot()) {
                reply(exchange, 429, Map.of("error", "rate_limit"));
                return;
            }
            byte[] bytes = exchange.getRequestBody().readNBytes(MAX_BODY + 1);
            if (bytes.length > MAX_BODY) {
                reply(exchange, 413, Map.of("error", "request_too_large"));
                return;
            }
            String time = exchange.getRequestHeaders().getFirst("X-KSFAB-Time");
            String nonce = exchange.getRequestHeaders().getFirst("X-KSFAB-Nonce");
            String signature = exchange.getRequestHeaders().getFirst("X-KSFAB-Signature");
            long now = Instant.now().getEpochSecond();
            if (time == null || !time.matches("[0-9]{1,12}") || nonce == null || !nonce.matches("[0-9a-f]{32}")
                    || signature == null || !signature.matches("[0-9a-f]{64}")
                    || Math.abs(now - Long.parseLong(time)) > WINDOW_SECONDS
                    || !authenticate(bytes, time, nonce, signature)) {
                reply(exchange, 401, Map.of("error", "authentication_failed"));
                return;
            }

            Request request;
            try {
                request = Request.parse(bytes);
            } catch (RuntimeException invalid) {
                reply(exchange, 400, Map.of("error", "invalid_request"));
                return;
            }
            if (!actors.contains(request.actor)) {
                reply(exchange, 403, Map.of("error", "actor_not_allowed"));
                return;
            }
            if (!reserveNonce(nonce, now)) {
                reply(exchange, 409, Map.of("error", "replayed_request"));
                return;
            }

            var result = new CompletableFuture<Response>();
            game.execute(() -> {
                if (result.isCancelled() || closing) {
                    return;
                }
                try {
                    result.complete(execute(request));
                } catch (RuntimeException error) {
                    result.complete(new Response(500, Map.of("error", "operation_failed")));
                }
            });
            try {
                Response response = result.get(3, TimeUnit.SECONDS);
                reply(exchange, response.code, response.content);
            } catch (TimeoutException timeout) {
                result.cancel(false);
                reply(exchange, 504, Map.of("error", "server_timeout"));
            } catch (InterruptedException interrupted) {
                result.cancel(false);
                Thread.currentThread().interrupt();
            } catch (ExecutionException unavailable) {
                reply(exchange, 503, Map.of("error", "server_unavailable"));
            }
        } finally {
            deadline.cancel(false);
        }
    }

    private boolean authenticate(byte[] body, String time, String nonce, String signature) {
        try {
            Mac hmac = Mac.getInstance("HmacSHA256");
            hmac.init(new SecretKeySpec(secret, "HmacSHA256"));
            hmac.update(("POST\n" + PATH + "\n" + time + "\n" + nonce + "\n").getBytes(StandardCharsets.US_ASCII));
            return MessageDigest.isEqual(hmac.doFinal(body), HexFormat.of().parseHex(signature));
        } catch (GeneralSecurityException failure) {
            return false;
        }
    }

    private synchronized boolean takeRateSlot() {
        long now = System.nanoTime();
        if (now - rateWindow >= TimeUnit.MINUTES.toNanos(1)) {
            rateWindow = now;
            used = 0;
        }
        if (used >= REQUESTS_PER_MINUTE) {
            return false;
        }
        used++;
        return true;
    }

    private synchronized boolean reserveNonce(String nonce, long now) {
        nonces.values().removeIf(expiry -> expiry <= now);
        return nonces.putIfAbsent(nonce, now + 2L * WINDOW_SECONDS + 1) == null;
    }

    private Response execute(Request request) {
        var state = DifficultyState.get(game);
        if (request.action.equals("server.status")) {
            long visible = game.getPlayerList().getPlayers().stream().filter(player -> !Vanish.isHidden(player)).count();
            return ok(Map.of("online", visible, "capacity", game.getMaxPlayers(), "difficulty", state.global().id));
        }
        var target = game.getPlayerList().getPlayer(request.target);
        if (target == null) {
            return new Response(404, Map.of("error", "player_offline"));
        }
        Map<String, ?> body = switch (request.action) {
            case "employee.inspect" -> Map.of("uuid", target.getUUID().toString(), "difficulty", state.effective(target.getUUID()).id,
                    "personalOverride", state.hasOverride(target.getUUID()), "renewableStone", Geology.hasRenewableStone(target),
                    "statistics", EmployeeStatistics.snapshot(target), "rank", EmployeeRanks.label(target), "vanished", dev.ksfab.core.vanish.Vanish.isHidden(target));
            case "employee.incidents" -> VoidRecovery.incidentSummary(target);
            case "handbook.issue" -> {
                int copy = Handbooks.issueReplacement(target);
                audit(request, "copy=" + copy);
                yield Map.of("copy", copy);
            }
            case "employee.difficulty" -> {
                Tier tier = request.tier;
                String previous = state.hasOverride(request.target) ? state.effective(request.target).id : "inherit";
                if (tier == null) {
                    state.reset(request.target);
                } else {
                    state.setOverride(request.target, tier);
                }
                target.sendSystemMessage(Component.literal("Your working conditions have been revised by management."));
                DifficultyNetwork.send(target);
                audit(request, "previous=" + previous + " next=" + (tier == null ? "inherit" : tier.id));
                yield Map.of("difficulty", state.effective(request.target).id);
            }
            default -> throw new IllegalStateException("Invalid bridge action");
        };
        return ok(body);
    }

    private static void audit(Request request, String details) {
        LogUtils.getLogger().info("KSFAB audit origin=discord actor={} target={} action={} {} outcome=success",
                request.actor, request.target, request.action, details);
    }

    private static Response ok(Map<String, ?> content) {
        return new Response(200, content);
    }

    private static void reply(HttpExchange exchange, int status, Map<String, ?> content) throws IOException {
        byte[] bytes = JSON.toJson(content).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }

    private record Response(int code, Map<String, ?> content) {}
    private record Request(String actor, String action, UUID target, Tier tier) {
        static Request parse(byte[] bytes) {
            var fields = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
            String actor = string(fields, "actor");
            String action = string(fields, "action");
            if (!actor.matches("[0-9]{16,20}") || !ACTIONS.contains(action)) {
                throw new IllegalArgumentException();
            }
            boolean status = action.equals("server.status");
            boolean difficulty = action.equals("employee.difficulty");
            if (fields.size() != (status ? 2 : difficulty ? 4 : 3)) {
                throw new IllegalArgumentException();
            }
            UUID target = status ? null : UUID.fromString(string(fields, "target"));
            if (target != null && !target.toString().equals(string(fields, "target"))) {
                throw new IllegalArgumentException();
            }
            String value = difficulty ? string(fields, "tier") : "reset";
            Tier tier = value.equals("reset") ? null : Tier.parse(value).orElseThrow(IllegalArgumentException::new);
            return new Request(actor, action, target, tier);
        }

        private static String string(JsonObject fields, String key) {
            var value = fields.getAsJsonPrimitive(key);
            if (value == null || !value.isString()) {
                throw new IllegalArgumentException();
            }
            return value.getAsString();
        }
    }
}
