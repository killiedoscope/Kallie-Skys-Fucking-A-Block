package dev.ksfab.core.client.discord;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.ksfab.core.KSFABCore;
import dev.ksfab.core.configuration.PresenceConfig;
import java.io.EOFException;
import java.io.IOException;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.SocketChannel;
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
    private static boolean started;
    private static long playingSince;
    // These fields are owned by the IPC worker.
    private static SocketChannel socket;
    private static Activity published;
    private static long reconnectAt;

    private DiscordPresence() {}

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        String id = System.getProperty("ksfab.discord.applicationId", PresenceConfig.APPLICATION_ID.get());
        if (!PresenceConfig.ENABLED.get() || !id.matches("[0-9]{17,20}")) {
            desired = null;
            playingSince = 0;
            return;
        }
        var minecraft = Minecraft.getInstance();
        boolean playing = minecraft.level != null;
        if (!playing) {
            playingSince = 0;
        } else if (playingSince == 0) {
            playingSince = Instant.now().getEpochSecond();
        }
        String state = !playing ? "Main menu" : minecraft.hasSingleplayerServer() ? "Singleplayer" : "Multiplayer";
        desired = new Activity(id, state, playingSince);
        if (!started) {
            started = true;
            var executor = Executors.newSingleThreadScheduledExecutor(task -> {
                var thread = new Thread(task, "KSFAB Discord Presence");
                thread.setDaemon(true);
                return thread;
            });
            executor.scheduleWithFixedDelay(DiscordPresence::update, 0, 2, TimeUnit.SECONDS);
        }
    }

    private static void update() {
        Activity target = desired;
        if (target == null) {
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
            }
            for (int i = 0; i < 8 && receive(true) != null; i++) {
                // Drain any queued replies and answer Discord pings.
            }
            if (!target.equals(published)) {
                publish(target);
                published = target;
            }
        } catch (IOException | IllegalStateException | UnsupportedOperationException error) {
            disconnect();
            reconnectAt = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
        }
    }

    private static SocketChannel connect() throws IOException {
        var directories = new LinkedHashSet<Path>();
        for (String key : new String[]{"XDG_RUNTIME_DIR", "TMPDIR", "TMP", "TEMP"}) {
            String value = System.getenv(key);
            if (value != null && !value.isBlank()) {
                directories.add(Path.of(value));
            }
        }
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
        activity.addProperty("details", "Playing KSFAB");
        activity.addProperty("state", target.state());
        if (target.since() != 0) {
            var timestamps = new JsonObject();
            timestamps.addProperty("start", target.since());
            activity.add("timestamps", timestamps);
        }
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
                throw new IOException("Discord rejected an activity");
            }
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
    }

    private record Activity(String applicationId, String state, long since) {}
}
