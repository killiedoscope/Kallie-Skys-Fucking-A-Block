package dev.ksfab.core.statistics;

import dev.ksfab.core.handbook.Handbooks;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;

public final class EmployeeStatistics {
    private static final String DATA = "ksfab_core:employee_statistics_v1";

    private EmployeeStatistics() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EmployeeStatistics::commands);
        NeoForge.EVENT_BUS.<AdvancementEvent.AdvancementEarnEvent>addListener(event -> {
            if (event.getEntity() instanceof ServerPlayer player
                    && event.getAdvancement().value().display().isPresent()) {
                increment(player, Counter.ADVANCEMENTS_EARNED);
            }
        });
    }

    public static void increment(ServerPlayer player, Counter counter) {
        add(player, counter, 1);
    }

    public static void add(ServerPlayer player, Counter counter, long amount) {
        if (amount <= 0) {
            return;
        }
        CompoundTag persistent = Handbooks.persistent(player);
        if (!persistent.contains(DATA, Tag.TAG_COMPOUND)) {
            persistent.put(DATA, new CompoundTag());
        }
        CompoundTag counters = persistent.getCompound(DATA);
        counters.putLong(counter.id, accumulate(counters.getLong(counter.id), amount));
    }

    static long accumulate(long existing, long amount) {
        long current = Math.max(0, existing);
        return amount >= Long.MAX_VALUE - current ? Long.MAX_VALUE : current + amount;
    }

    public static Map<String, Long> snapshot(ServerPlayer player) {
        CompoundTag counters = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(DATA);
        var measured = new LinkedHashMap<String, Long>();
        for (Counter counter : Counter.values()) {
            if (counters.contains(counter.id, Tag.TAG_LONG)) {
                measured.put(counter.id, counters.getLong(counter.id));
            }
        }
        return measured;
    }

    public static Map<String, Long> labelledSnapshot(ServerPlayer player) {
        var raw = snapshot(player);
        var labelled = new LinkedHashMap<String, Long>();
        for (Counter counter : Counter.values()) {
            Long amount = raw.get(counter.id);
            if (amount != null) {
                labelled.put(counter.label, amount);
            }
        }
        return labelled;
    }

    private static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("employee-stats")
                .requires(source -> source.getEntity() instanceof ServerPlayer)
                .executes(ctx -> report(ctx.getSource(), ctx.getSource().getPlayerOrException())));
        event.getDispatcher().register(Commands.literal("ksfab").requires(source -> source.hasPermission(2))
                .then(Commands.literal("stats").then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> report(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"))))));
    }

    private static int report(CommandSourceStack source, ServerPlayer target) {
        var counts = snapshot(target);
        source.sendSuccess(() -> Component.literal("Employee record · " + target.getGameProfile().getName()
                + " · " + EmployeeRanks.label(target)), false);
        if (counts.isEmpty()) {
            source.sendSuccess(() -> Component.literal("No statistics recorded since measurement began."), false);
        } else {
            for (Counter counter : Counter.values()) {
                Long amount = counts.get(counter.id);
                if (amount != null) {
                    source.sendSuccess(() -> Component.literal(counter.label + " · " + amount), false);
                }
            }
        }
        return counts.size();
    }

    public enum Counter {
        DEATHS("deaths", "Deaths"),
        VOID_DEATHS("void_deaths", "Penalised void deaths"),
        VOID_ITEMS_DESTROYED("void_items_destroyed", "Item units permanently lost to the void"),
        REPORTS_ISSUED("reports_issued", "Void incident reports issued"),
        HANDBOOK_REPLACEMENTS("handbook_replacements", "Handbook replacements"),
        HOSTILES_KILLED("hostiles_killed", "Attributed hostile kills"),
        COFFEES_CONSUMED("coffees_consumed", "Fresh Pots consumed"),
        QUESTS_CLAIMED("quests_claimed", "Quests claimed"),
        ADVANCEMENTS_EARNED("advancements_earned", "Displayed advancements earned"),
        NIGHTMARE_EVENTS_STARTED("nightmare_events_started", "Nightmare events started");

        private final String id;
        private final String label;

        Counter(String id, String label) {
            this.id = id;
            this.label = label;
        }
    }
}
