package dev.ksfab.core.mail;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.ksfab.core.administration.Audit;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public final class ManagementMail extends SavedData {
    static final int MAX_SUBJECT = 72;
    static final int MAX_BODY = 600;
    private static final Factory<ManagementMail> FACTORY =
            new Factory<>(ManagementMail::new, ManagementMail::load, null);
    private static final ModConfigSpec.IntValue RETENTION;
    public static final ModConfigSpec SPEC;
    static {
        var builder = new ModConfigSpec.Builder();
        RETENTION = builder.comment("Maximum retained active and archived messages per employee.")
                .defineInRange("messagesPerEmployee", 24, 1, 32);
        SPEC = builder.build();
    }

    private final Map<UUID, List<Letter>> boxes = new HashMap<>();

    public static ManagementMail get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "ksfab_management_mail");
    }

    public List<Letter> inbox(UUID recipient) {
        return boxes.getOrDefault(recipient, List.of()).stream().filter(letter -> !letter.archived()).toList();
    }

    public void markRead(UUID recipient, UUID id) {
        List<Letter> letters = boxes.getOrDefault(recipient, List.of());
        for (int i = 0; i < letters.size(); i++) {
            Letter letter = letters.get(i);
            if (letter.id().equals(id) && !letter.archived() && !letter.read()) {
                letters.set(i, letter.withStatus(true, false));
                setDirty();
                return;
            }
        }
    }

    private Letter deliver(UUID recipient, String sender, String subject, String body) {
        List<Letter> letters = boxes.computeIfAbsent(recipient, ignored -> new ArrayList<>());
        Letter letter = new Letter(UUID.randomUUID(), sender, subject, body, Instant.now().getEpochSecond(), false, false);
        letters.addFirst(letter);
        while (letters.size() > RETENTION.get()) {
            letters.removeLast();
        }
        setDirty();
        return letter;
    }

    public static void congratulate(ServerPlayer player, String rank) {
        get(player.serverLevel().getServer()).deliver(player.getUUID(), "Management", "Notice of promotion",
                "Your employee title is now " + rank + ". Your existing access and responsibilities continue.");
    }

    public static void commands(RegisterCommandsEvent event) {
        var root = Commands.literal("mail");
        root.then(sendCommand("send", null));
        root.then(sendCommand("review", "Performance review"));
        root.then(subjectAndBody(Commands.literal("broadcast"), (source, subject, body) -> {
            var online = source.getServer().getPlayerList().getPlayers();
            for (ServerPlayer player : online) {
                deliverCommand(source, player.getGameProfile(), subject, body);
            }
            return online.size();
        }));
        root.then(Commands.literal("list").then(Commands.argument("recipient", GameProfileArgument.gameProfile())
                .executes(ctx -> {
                    GameProfile target = recipient(ctx);
                    var letters = get(ctx.getSource().getServer()).boxes.getOrDefault(target.getId(), List.of());
                    for (Letter letter : letters) {
                        ctx.getSource().sendSuccess(() -> Component.literal(letter.id() + " · " + letter.subject()
                                + (letter.archived() ? " · archived" : letter.read() ? " · read" : " · unread")), false);
                    }
                    ctx.getSource().sendSuccess(() -> Component.literal(letters.size() + " retained messages"), false);
                    return letters.size();
                })));
        for (String action : List.of("inspect", "archive")) {
            root.then(Commands.literal(action).then(Commands.argument("recipient", GameProfileArgument.gameProfile())
                    .then(Commands.argument("id", net.minecraft.commands.arguments.UuidArgument.uuid()).executes(ctx ->
                            get(ctx.getSource().getServer()).inspect(ctx.getSource(), recipient(ctx),
                                    net.minecraft.commands.arguments.UuidArgument.getUuid(ctx, "id"), action.equals("archive"))))));
        }
        event.getDispatcher().register(Commands.literal("ksfab").requires(source -> source.hasPermission(2)).then(root));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> sendCommand(String command, String fixedSubject) {
        var target = Commands.argument("recipient", GameProfileArgument.gameProfile());
        if (fixedSubject == null) {
            target.then(Commands.argument("subject", StringArgumentType.string())
                    .then(Commands.argument("body", StringArgumentType.greedyString()).executes(ctx ->
                            deliverCommand(ctx.getSource(), recipient(ctx), StringArgumentType.getString(ctx, "subject"),
                                    StringArgumentType.getString(ctx, "body")))));
        } else {
            target.then(Commands.argument("body", StringArgumentType.greedyString()).executes(ctx ->
                    deliverCommand(ctx.getSource(), recipient(ctx), fixedSubject, StringArgumentType.getString(ctx, "body"))));
        }
        return Commands.literal(command).then(target);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> subjectAndBody(
            LiteralArgumentBuilder<CommandSourceStack> root, Broadcast broadcast) {
        return root.then(Commands.argument("subject", StringArgumentType.string())
                .then(Commands.argument("body", StringArgumentType.greedyString()).executes(ctx -> {
                    String subject = StringArgumentType.getString(ctx, "subject");
                    String body = StringArgumentType.getString(ctx, "body");
                    if (!validMessage(ctx.getSource(), subject, body)) {
                        return 0;
                    }
                    int delivered = broadcast.send(ctx.getSource(), subject, body);
                    ctx.getSource().sendSuccess(() -> Component.literal("Sent to " + delivered + " online employees."), false);
                    return delivered;
                })));
    }

    @FunctionalInterface
    private interface Broadcast {
        int send(CommandSourceStack source, String subject, String body);
    }

    private static GameProfile recipient(com.mojang.brigadier.context.CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        var profiles = GameProfileArgument.getGameProfiles(ctx, "recipient");
        if (profiles.size() != 1) {
            throw new com.mojang.brigadier.exceptions.SimpleCommandExceptionType(
                    Component.literal("Select exactly one employee.")).create();
        }
        return profiles.iterator().next();
    }

    private static boolean validMessage(CommandSourceStack source, String subject, String body) {
        if (subject.isBlank() || subject.length() > MAX_SUBJECT || body.isBlank() || body.length() > MAX_BODY) {
            source.sendFailure(Component.literal("Subject and body are required, up to " + MAX_SUBJECT
                    + " and " + MAX_BODY + " characters respectively."));
            return false;
        }
        return true;
    }

    private static int deliverCommand(CommandSourceStack source, GameProfile recipient, String subject, String body) {
        if (!validMessage(source, subject, body)) {
            return 0;
        }
        Letter letter = get(source.getServer()).deliver(recipient.getId(), source.getTextName(), subject, body);
        Audit.log(source, recipient.getId(), "employee.mail.send", "", letter.id().toString());
        source.sendSuccess(() -> Component.literal("Stored mail for " + recipient.getName() + " · " + letter.id()), false);
        ServerPlayer online = source.getServer().getPlayerList().getPlayer(recipient.getId());
        if (online != null) {
            online.sendSystemMessage(Component.literal("New management correspondence in your Employee Handbook."));
        }
        return 1;
    }

    private int inspect(CommandSourceStack source, GameProfile recipient, UUID id, boolean archive) {
        var letters = boxes.getOrDefault(recipient.getId(), List.of());
        for (int i = 0; i < letters.size(); i++) {
            var letter = letters.get(i);
            if (!letter.id().equals(id)) {
                continue;
            }
            if (archive && !letter.archived()) {
                letters.set(i, letter.withStatus(letter.read(), true));
                setDirty();
                Audit.log(source, recipient.getId(), "employee.mail.archive", id.toString(), "archived");
            }
            source.sendSuccess(() -> Component.literal(letter.subject() + " · " + letter.sender()
                    + " · " + Instant.ofEpochSecond(letter.timestamp()) + " · "
                    + (archive || letter.archived() ? "archived" : letter.read() ? "read" : "unread")), false);
            if (!archive) {
                source.sendSuccess(() -> Component.literal(letter.body()), false);
            }
            return 1;
        }
        source.sendFailure(Component.literal("No retained message with that ID for this employee."));
        return 0;
    }

    private static ManagementMail load(CompoundTag data, HolderLookup.Provider registries) {
        ManagementMail result = new ManagementMail();
        for (Tag value : data.getList("messages", Tag.TAG_COMPOUND)) {
            if (value instanceof CompoundTag tag && tag.hasUUID("recipient") && tag.hasUUID("id")) {
                result.boxes.computeIfAbsent(tag.getUUID("recipient"), ignored -> new ArrayList<>()).add(
                        new Letter(tag.getUUID("id"), tag.getString("sender"), tag.getString("subject"),
                                tag.getString("body"), tag.getLong("timestamp"), tag.getBoolean("read"),
                                tag.getBoolean("archived")));
            }
        }
        return result;
    }

    @Override
    public CompoundTag save(CompoundTag data, HolderLookup.Provider registries) {
        var records = new ListTag();
        boxes.forEach((recipient, letters) -> letters.forEach(letter -> {
            var tag = new CompoundTag();
            tag.putUUID("recipient", recipient);
            tag.putUUID("id", letter.id());
            tag.putString("sender", letter.sender());
            tag.putString("subject", letter.subject());
            tag.putString("body", letter.body());
            tag.putLong("timestamp", letter.timestamp());
            tag.putBoolean("read", letter.read());
            tag.putBoolean("archived", letter.archived());
            records.add(tag);
        }));
        data.putInt("version", 1);
        data.put("messages", records);
        return data;
    }

    public record Letter(UUID id, String sender, String subject, String body, long timestamp,
                         boolean read, boolean archived) {
        private Letter withStatus(boolean read, boolean archived) {
            return new Letter(id, sender, subject, body, timestamp, read, archived);
        }
    }
}
