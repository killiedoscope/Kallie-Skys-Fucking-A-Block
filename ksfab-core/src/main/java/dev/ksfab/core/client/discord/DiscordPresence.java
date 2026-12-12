package dev.ksfab.core.client.discord;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.ksfab.core.KSFABCore;
import dev.ksfab.core.configuration.PresenceConfig;
import dev.ksfab.core.configuration.PresenceConfig.Scene;
import dev.ksfab.core.client.CoffeeScreen;
import dev.ksfab.core.client.HandbookScreen;
import dev.ksfab.core.difficulty.Tier;
import dev.ksfab.core.networking.DifficultyNetwork;
import dev.ksfab.core.networking.PresenceProfile;
import dev.ksfab.core.vanish.VanishNetwork;
import com.google.gson.JsonArray;
import com.google.gson.JsonNull;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.ScheduledExecutorService;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.event.GameShuttingDownEvent;
import java.io.EOFException;
import java.io.IOException;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.SocketChannel;
import java.nio.channels.ByteChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = KSFABCore.ID, value = Dist.CLIENT)
public final class DiscordPresence {
    private static final int HANDSHAKE = 0;
    private static final int FRAME = 1;
    private static final int CLOSE = 2;
    private static final int PING = 3;
    private static final int PONG = 4;
    private static final int MAX_FRAME = 64 * 1024;
    private static final long TIMEOUT = TimeUnit.SECONDS.toNanos(2);

    private static volatile Activity desired;
    private static ScheduledExecutorService executor;
    private static final long STARTED = Instant.now().getEpochSecond();
    private static long playingSince;
    private static long sceneSince = STARTED;
    private static Object session;
    private static Scene lastScene;
    private static String selectedText;
    private static boolean manuallyCleared;
    private static boolean debugOverride;
    private static volatile boolean debug;
    private static volatile boolean resetRequested;
    private static volatile boolean connected;
    private static volatile int interval = 5;
    private static long lastPublishedAt;
    private static int failures;
    private static boolean skipArtwork;
    // These fields are owned by the IPC worker.
    private static ByteChannel socket;
    private static Activity published;
    private static long reconnectAt;

    private DiscordPresence() {}

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var minecraft = Minecraft.getInstance();
        boolean playing = minecraft.level != null;
        var listener = minecraft.getConnection();
        var connection = listener == null ? null : listener.getConnection();
        boolean online = playing && !minecraft.hasSingleplayerServer();
        Object current = playing ? connection : null;
        long now = Instant.now().getEpochSecond();
        if (current != session) {
            session = current;
            playingSince = current == null ? 0 : now;
        }
        String id = System.getProperty("ksfab.discord.applicationId", PresenceConfig.APPLICATION_ID.get());
        debug = debugOverride || PresenceConfig.DEBUG.get();
        interval = PresenceConfig.INTERVAL.get();
        if (manuallyCleared || !PresenceConfig.ENABLED.get() || !id.matches("[0-9]{17,20}")) {
            desired = null;
            return;
        }
        var vanish = connection == null ? null : VanishNetwork.clientState(connection);
        if (vanish != null && !vanish.status().isEmpty()) {
            desired = PresenceConfig.GENERIC_WHILE_HIDDEN.get()
                    ? new Activity(id, "Playing KSFAB", "", 0, "", "", "", "", true) : null;
        } else {
            Scene scene = scene(minecraft, playing);
            if (scene != lastScene) {
                lastScene = scene;
                sceneSince = now;
                var choices = PresenceConfig.MESSAGES.get(scene).get();
                selectedText = choices.isEmpty() ? scene.fallback : choices.get(ThreadLocalRandom.current().nextInt(choices.size()));
            }
            var profile = connection == null ? null : PresenceProfile.clientState(connection);
            var difficulty = connection == null ? null : DifficultyNetwork.clientState(connection);
            Tier tier = difficulty == null ? null : Tier.parse(difficulty.personal()).orElse(null);
            String details = PresenceConfig.SHOW_ACTIVITY.get() && PresenceConfig.HUMOUR.get() ? selectedText : "Playing KSFAB";
            if (scene == Scene.PLAY && profile != null && PresenceConfig.SHOW_RANK.get()) {
                details = profile.rank();
            }
            var state = new ArrayList<String>();
            if (scene == Scene.HANDBOOK && PresenceConfig.SHOW_CHAPTER.get()
                    && minecraft.screen instanceof HandbookScreen handbook) {
                String chapter = handbook.currentChapter();
                if (!chapter.isEmpty()) state.add(chapter);
            } else if (playing) {
                if (tier != null && PresenceConfig.SHOW_DIFFICULTY.get()) state.add(tier.title);
                if (profile != null && PresenceConfig.SHOW_QUESTS.get()) state.add(profile.claimed() + "/" + profile.total() + " quests");
                if (PresenceConfig.SHOW_MULTIPLAYER.get()) state.add(online ? "Multiplayer" : "Singleplayer");
                var integratedServer = minecraft.getSingleplayerServer();
                if (PresenceConfig.SHOW_WORLD.get() && integratedServer != null) {
                    state.add(integratedServer.getWorldData().getLevelName());
                }
            }
            long timer = !PresenceConfig.SHOW_TIMER.get() ? 0 : switch (PresenceConfig.TIMER.get()) {
                case MINECRAFT -> STARTED;
                case WORLD -> playingSince;
                case MULTIPLAYER -> online ? playingSince : 0;
                case ACTIVITY -> sceneSince;
            };
            String art = PresenceConfig.SHOW_ACTIVITY.get() ? artwork(PresenceConfig.ART.get(scene).get()) : "";
            String fallback = artwork(PresenceConfig.LOGO.get());
            String difficultyArt = tier != null && PresenceConfig.SHOW_DIFFICULTY.get()
                    ? artwork(PresenceConfig.DIFFICULTY_ART.get(tier).get()) : "";
            desired = new Activity(id, truncate(details), truncate(String.join(" | ", state)), timer,
                    art.isEmpty() ? fallback : art, difficultyArt, PresenceConfig.publicUrl(PresenceConfig.PACK_URL.get()),
                    PresenceConfig.publicUrl(PresenceConfig.COMMUNITY_URL.get()), false);
        }
        if (executor == null && desired != null) {
            executor = Executors.newSingleThreadScheduledExecutor(task -> {
                var thread = new Thread(task, "KSFAB Discord Presence");
                thread.setDaemon(true);
                return thread;
            });
            executor.scheduleWithFixedDelay(DiscordPresence::update, 0, 500, TimeUnit.MILLISECONDS);
        }
    }

    private static String artwork(String key) {
        return key.matches("[a-z0-9_-]{1,64}") ? key : "";
    }

    private static String truncate(String value) {
        int length = value.codePointCount(0, value.length());
        return length <= 120 ? value : value.substring(0, value.offsetByCodePoints(0, 120));
    }

    private static Scene scene(Minecraft minecraft, boolean playing) {
        var screen = minecraft.screen;
        if (screen instanceof DeathScreen) return Scene.DEATH;
        if (screen instanceof HandbookScreen) return Scene.HANDBOOK;
        if (screen instanceof PauseScreen) return Scene.PAUSE;
        if (screen instanceof CreateWorldScreen) return Scene.CREATE;
        if (screen instanceof ConnectScreen) return Scene.CONNECT;
        if (screen instanceof ReceivingLevelScreen || screen instanceof LevelLoadingScreen || screen instanceof ProgressScreen) return Scene.LOAD;
        if (screen instanceof CoffeeScreen) return Scene.INDUSTRIAL;
        if (screen instanceof AbstractContainerScreen<?>) {
            String type = screen.getClass().getName();
            if (type.startsWith("appeng.") || type.contains(".extendedae.")) return Scene.DIGITAL;
            if (type.startsWith("mekanism.") || type.startsWith("com.buuz135.")
                    || type.startsWith("me.desht.pneumaticcraft.") || type.startsWith("blusunrize.")) return Scene.INDUSTRIAL;
            return Scene.INVENTORY;
        }
        if (playing) return Scene.PLAY;
        return screen == null ? Scene.STARTUP : Scene.MENU;
    }

    @SubscribeEvent
    public static void hud(RenderGuiEvent.Post event) {
        var minecraft = Minecraft.getInstance();
        var listener = minecraft.getConnection();
        if (!PresenceConfig.HUD.get() || minecraft.options.hideGui || listener == null) {
            return;
        }
        var state = VanishNetwork.clientState(listener.getConnection());
        if (state != null && !state.status().isEmpty()) {
            event.getGuiGraphics().drawString(minecraft.font,
                    ("VANISHED | " + state.status()).toUpperCase(Locale.ROOT), 7, 7, 0xffe8b569, true);
        }
    }

    @SubscribeEvent
    public static void commands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("ksfab-presence")
                .then(Commands.literal("status").executes(ctx -> {
                    Activity activity = desired;
                    ctx.getSource().sendSuccess(() -> Component.literal("Discord · "
                            + (connected ? "connected" : "disconnected") + (activity == null ? " · cleared"
                            : " · " + activity.details() + " · " + activity.state())), false);
                    return 1;
                }))
                .then(Commands.literal("clear").executes(ctx -> {
                    manuallyCleared = true;
                    desired = null;
                    return 1;
                }))
                .then(Commands.literal("reconnect").executes(ctx -> {
                    manuallyCleared = false;
                    resetRequested = true;
                    return 1;
                }))
                .then(Commands.literal("debug").executes(ctx -> {
                    debugOverride = !debugOverride;
                    ctx.getSource().sendSuccess(() -> Component.literal("Presence debug · " + debugOverride), false);
                    return 1;
                })));
    }

    @SubscribeEvent
    public static void shutdown(GameShuttingDownEvent event) {
        desired = null;
        if (executor != null) {
            executor.execute(DiscordPresence::update);
            executor.shutdown();
        }
    }

    private static void update() {
        Activity target = desired;
        if (resetRequested) {
            resetRequested = false;
            reconnectAt = 0;
            failures = 0;
            skipArtwork = false;
            disconnect();
        }
        if (target == null) {
            if (socket != null) {
                try {
                    writeActivity(JsonNull.INSTANCE);
                } catch (IOException ignored) {
                    // Closing the connection also clears its activity.
                }
            }
            disconnect();
            return;
        }
        try {
            if (published != null && !published.applicationId().equals(target.applicationId())) {
                disconnect();
            }
            if (socket == null) {
                if (System.nanoTime() < reconnectAt) {
                    return;
                }
                socket = connect();
                var hello = new JsonObject();
                hello.addProperty("v", 1);
                hello.addProperty("client_id", target.applicationId());
                write(HANDSHAKE, hello.toString().getBytes(StandardCharsets.UTF_8));
                JsonObject ready = receive(false);
                if (ready == null || !ready.has("evt") || !"READY".equals(ready.get("evt").getAsString())) {
                    throw new IOException("Discord rejected the handshake");
                }
                connected = true;
            }
            for (int i = 0; i < 8 && receive(true) != null; i++) {
                // Drain any queued replies and answer Discord pings.
            }
            long now = System.nanoTime();
            if (!target.equals(published) && (target.generic() || published == null
                    || now - lastPublishedAt >= TimeUnit.SECONDS.toNanos(interval))) {
                publish(target);
                published = target;
                lastPublishedAt = now;
            }
        } catch (IOException | RuntimeException | LinkageError error) {
            if (debug) LogUtils.getLogger().debug("Discord presence unavailable: {}", error.getMessage());
            disconnect();
            reconnectAt = System.nanoTime() + TimeUnit.SECONDS.toNanos(Math.min(60, 2L << Math.min(failures++, 5)));
        }
    }

    private static ByteChannel connect() throws IOException {
        if (System.getProperty("os.name", "").startsWith("Windows")) {
            return WindowsDiscordPipe.connect();
        }
        var directories = new LinkedHashSet<Path>();
        for (String key : new String[]{"XDG_RUNTIME_DIR", "TMPDIR", "TMP", "TEMP"}) {
            String value = System.getenv(key);
            if (value != null && !value.isBlank()) {
                directories.add(Path.of(value));
            }
        }
        String runtime = System.getenv("XDG_RUNTIME_DIR");
        if (runtime != null) directories.add(Path.of(runtime, "app", "com.discordapp.Discord"));
        directories.add(Path.of("/tmp"));
        for (Path directory : directories) {
            for (int i = 0; i < 10; i++) {
                SocketChannel channel = SocketChannel.open(StandardProtocolFamily.UNIX);
                try {
                    channel.configureBlocking(false);
                    channel.connect(UnixDomainSocketAddress.of(directory.resolve("discord-ipc-" + i)));
                    long deadline = System.nanoTime() + TIMEOUT;
                    while (!channel.finishConnect()) {
                        pause(deadline);
                    }
                    return channel;
                } catch (IOException | IllegalArgumentException failedEndpoint) {
                    channel.close();
                }
            }
        }
        throw new IOException("Discord desktop IPC unavailable");
    }

    private static void publish(Activity target) throws IOException {
        var activity = new JsonObject();
        activity.addProperty("details", target.details());
        if (!target.state().isEmpty()) activity.addProperty("state", target.state());
        if (target.since() != 0) {
            var timestamps = new JsonObject();
            timestamps.addProperty("start", target.since());
            activity.add("timestamps", timestamps);
        }
        if (!skipArtwork && (!target.largeImage().isEmpty() || !target.smallImage().isEmpty())) {
            var art = new JsonObject();
            if (!target.largeImage().isEmpty()) {
                art.addProperty("large_image", target.largeImage());
                art.addProperty("large_text", "KSFAB — An industrial response to a geological inconvenience.");
            }
            if (!target.smallImage().isEmpty()) {
                art.addProperty("small_image", target.smallImage());
                art.addProperty("small_text", "Management accepts no responsibility for your difficulty selection.");
            }
            activity.add("assets", art);
        }
        var buttons = new JsonArray();
        addButton(buttons, "View Modpack", target.pack());
        addButton(buttons, "Join the Community", target.community());
        if (!buttons.isEmpty()) activity.add("buttons", buttons);
        writeActivity(activity);
    }

    private static void addButton(JsonArray buttons, String label, String url) {
        if (url.isEmpty()) return;
        var button = new JsonObject();
        button.addProperty("label", label);
        button.addProperty("url", url);
        buttons.add(button);
    }

    private static void writeActivity(com.google.gson.JsonElement activity) throws IOException {
        var args = new JsonObject();
        args.addProperty("pid", ProcessHandle.current().pid());
        args.add("activity", activity);
        var command = new JsonObject();
        command.addProperty("cmd", "SET_ACTIVITY");
        command.addProperty("nonce", UUID.randomUUID().toString());
        command.add("args", args);
        write(FRAME, command.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static void write(int opcode, byte[] payload) throws IOException {
        ByteBuffer frame = ByteBuffer.allocate(8 + payload.length).order(ByteOrder.LITTLE_ENDIAN);
        frame.putInt(opcode).putInt(payload.length).put(payload).flip();
        long deadline = System.nanoTime() + TIMEOUT;
        while (frame.hasRemaining()) {
            if (socket.write(frame) == 0) {
                pause(deadline);
            }
        }
    }

    private static JsonObject receive(boolean allowIdle) throws IOException {
        long deadline = System.nanoTime() + TIMEOUT;
        ByteBuffer header = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN);
        if (!read(header, deadline, allowIdle)) {
            return null;
        }
        int opcode = header.getInt(0);
        int length = header.getInt(4);
        if (length < 0 || length > MAX_FRAME || opcode == CLOSE) {
            throw new IOException("Discord closed IPC or returned an invalid frame");
        }
        ByteBuffer data = ByteBuffer.allocate(length);
        read(data, deadline, false);
        if (opcode == PING) {
            write(PONG, data.array());
            return new JsonObject();
        }
        if (opcode != FRAME) {
            return new JsonObject();
        }
        try {
            JsonObject payload = JsonParser.parseString(new String(data.array(), StandardCharsets.UTF_8)).getAsJsonObject();
            var event = payload.get("evt");
            if (event != null && event.isJsonPrimitive() && "ERROR".equals(event.getAsString())) {
                if (published != null && !skipArtwork
                        && (!published.largeImage().isEmpty() || !published.smallImage().isEmpty())) {
                    skipArtwork = true;
                    published = null;
                    return payload;
                }
                throw new IOException("Discord rejected an activity");
            }
            if ("SET_ACTIVITY".equals(payload.has("cmd") && payload.get("cmd").isJsonPrimitive()
                    ? payload.get("cmd").getAsString() : "")) failures = 0;
            return payload;
        } catch (com.google.gson.JsonParseException error) {
            throw new IOException("Invalid Discord IPC JSON", error);
        }
    }

    private static boolean read(ByteBuffer buffer, long deadline, boolean allowIdle) throws IOException {
        while (buffer.hasRemaining()) {
            int count = socket.read(buffer);
            if (count < 0) {
                throw new EOFException();
            }
            if (count == 0) {
                if (allowIdle && buffer.position() == 0) {
                    return false;
                }
                pause(deadline);
            }
        }
        return true;
    }

    private static void pause(long deadline) throws IOException {
        if (System.nanoTime() >= deadline) {
            throw new IOException("Discord IPC timeout");
        }
        try {
            Thread.sleep(10);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IOException(interrupted);
        }
    }

    private static void disconnect() {
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException ignored) {
                // The next update opens a fresh connection.
            }
            socket = null;
        }
        published = null;
        connected = false;
    }

    private record Activity(String applicationId, String details, String state, long since, String largeImage,
                            String smallImage, String pack, String community, boolean generic) {}
}
