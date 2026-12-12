package dev.ksfab.core.statistics;

import dev.ksfab.core.administration.Audit;
import dev.ksfab.core.handbook.Handbooks;
import dev.ksfab.core.mail.ManagementMail;
import dev.ksfab.core.progression.Geology;
import dev.ksfab.core.quests.Quests;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ChatType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class EmployeeRanks {
    private static final String DATA = "ksfab_core:employee_rank_v1";
    private static final int HISTORY_LIMIT = 24;
    private static final EnumMap<Rank, ModConfigSpec.ConfigValue<List<? extends String>>> REQUIRED =
            new EnumMap<>(Rank.class);
    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue SHOW_IN_CHAT;
    private static final ModConfigSpec.EnumValue<ChatFormatting> CHAT_COLOR;

    static {
        var builder = new ModConfigSpec.Builder();
        SHOW_IN_CHAT = builder.define("showInChat", true);
        CHAT_COLOR = builder.defineEnum("chatRankColor", ChatFormatting.GOLD,
                java.util.Arrays.stream(ChatFormatting.values()).filter(ChatFormatting::isColor).toArray(ChatFormatting[]::new));
        builder.comment("Quest IDs that must be claimed together. Empty lists disable automatic qualification.")
                .push("requiredQuests");
        requirement(builder, Rank.LABOURER, "independence", "labour", "iron");
        requirement(builder, Rank.OPERATOR, "ie_coke", "automation_processor");
        requirement(builder, Rank.TECHNICIAN, "ie_crusher", "ie_pressed");
        requirement(builder, Rank.ENGINEER, "pressure_program", "power_crystal", "digital_cpu");
        requirement(builder, Rank.NUCLEAR);
        requirement(builder, Rank.ARCHITECT, "digital_controller", "digital_provider", "digital_cpu", "digital_p2p");
        requirement(builder, Rank.EXECUTIVE);
        builder.pop();
        SPEC = builder.build();
    }

    private EmployeeRanks() {}

    private static void requirement(ModConfigSpec.Builder builder, Rank rank, String... defaults) {
        REQUIRED.put(rank, builder.defineListAllowEmpty(rank.id(), List.of(defaults), () -> "quest_id",
                value -> value instanceof String id && id.matches("[a-z0-9_]{1,48}")));
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EmployeeRanks::commands);
        NeoForge.EVENT_BUS.<PlayerEvent.PlayerLoggedInEvent>addListener(event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                refresh(player);
                dev.ksfab.core.networking.PresenceProfile.sync(player);
            }
        });
        NeoForge.EVENT_BUS.<PlayerTickEvent.Post>addListener(event -> {
            if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 100 == 0) {
                refresh(player);
                dev.ksfab.core.networking.PresenceProfile.sync(player);
            }
        });
    }

    public static String label(ServerPlayer player) {
        var data = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(DATA);
        String override = data.getString("override");
        return Rank.read(override.isEmpty() ? data.getString("earned") : override).label;
    }

    public static ChatType.Bound decorateChat(ServerPlayer player, ChatType.Bound chat) {
        if (!SHOW_IN_CHAT.get()) {
            return chat;
        }
        var name = Component.empty()
                .append(Component.literal("[" + label(player) + "] ").withStyle(CHAT_COLOR.get()))
                .append(chat.name());
        return new ChatType.Bound(chat.chatType(), name, chat.targetName());
    }

    public static void refresh(ServerPlayer player) {
        CompoundTag persistent = Handbooks.persistent(player);
        CompoundTag data = persistent.getCompound(DATA);
        Rank previous = Rank.read(data.getString("earned"));
        Rank next = previous == Rank.MANAGEMENT ? Rank.INTERN : previous;
        if (next == Rank.INTERN && Geology.hasRenewableStone(player)) {
            next = Rank.PROBATIONARY;
        }
        for (var qualification : REQUIRED.entrySet()) {
            Rank candidate = qualification.getKey();
            List<? extends String> quests = qualification.getValue().get();
            if (candidate.ordinal() > next.ordinal() && !quests.isEmpty()
                    && quests.stream().allMatch(id -> Quests.hasClaimed(player, id))) {
                next = candidate;
            }
        }
        if (!data.contains("earned", Tag.TAG_STRING) || next != previous) {
            data.putString("earned", next.id());
            if (next.ordinal() > previous.ordinal()) {
                ManagementMail.congratulate(player, next.label);
            }
            appendHistory(data, player, next.label, "Progression");
            persistent.put(DATA, data);
        }
    }

    private static void appendHistory(CompoundTag data, ServerPlayer player, String label, String source) {
        ListTag history = data.getList("history", Tag.TAG_COMPOUND);
        CompoundTag entry = new CompoundTag();
        entry.putString("rank", label);
        entry.putString("source", source);
        entry.putLong("gameTime", player.serverLevel().getGameTime());
        history.add(entry);
        while (history.size() > HISTORY_LIMIT) {
            history.removeFirst();
        }
        data.put("history", history);
    }

    private static void commands(RegisterCommandsEvent event) {
        var inspect = Commands.literal("inspect").then(Commands.argument("player", EntityArgument.player())
                .executes(context -> inspect(context.getSource(), EntityArgument.getPlayer(context, "player"))));
        var assign = Commands.argument("player", EntityArgument.player());
        for (Rank rank : Rank.values()) {
            assign.then(Commands.literal(rank.id()).executes(context ->
                    override(context.getSource(), EntityArgument.getPlayer(context, "player"), rank)));
        }
        assign.then(Commands.literal("automatic").executes(context ->
                override(context.getSource(), EntityArgument.getPlayer(context, "player"), null)));
        event.getDispatcher().register(Commands.literal("ksfab").requires(source -> source.hasPermission(2))
                .then(Commands.literal("rank").then(inspect).then(Commands.literal("assign").then(assign))));
    }

    private static int inspect(CommandSourceStack source, ServerPlayer target) {
        refresh(target);
        source.sendSuccess(() -> Component.literal(target.getScoreboardName() + " · " + label(target)), false);
        for (Tag entry : Handbooks.persistent(target).getCompound(DATA).getList("history", Tag.TAG_COMPOUND)) {
            if (entry instanceof CompoundTag record) {
                source.sendSuccess(() -> Component.literal(record.getString("rank") + " · "
                        + record.getString("source") + " · game tick " + record.getLong("gameTime")), false);
            }
        }
        return 1;
    }

    private static int override(CommandSourceStack source, ServerPlayer target, Rank rank) {
        refresh(target);
        String previous = label(target);
        CompoundTag data = Handbooks.persistent(target).getCompound(DATA);
        if (rank == null) {
            data.remove("override");
        } else {
            data.putString("override", rank.id());
        }
        String current = label(target);
        appendHistory(data, target, current, source.getTextName());
        Audit.log(source, target.getUUID(), "employee.rank", previous, current);
        source.sendSuccess(() -> Component.literal(target.getScoreboardName() + " · " + current), false);
        return 1;
    }

    private enum Rank {
        INTERN("Unpaid Intern"), PROBATIONARY("Probationary Employee"), LABOURER("Manual Labourer"),
        OPERATOR("Machine Operator"), TECHNICIAN("Industrial Technician"), ENGINEER("Systems Engineer"),
        NUCLEAR("Nuclear Liability"), ARCHITECT("Senior Systems Architect"),
        EXECUTIVE("Executive Liability"), MANAGEMENT("Management");

        private final String label;

        Rank(String label) {
            this.label = label;
        }

        String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        static Rank read(String id) {
            for (Rank rank : values()) {
                if (rank.id().equals(id)) {
                    return rank;
                }
            }
            return INTERN;
        }
    }
}
