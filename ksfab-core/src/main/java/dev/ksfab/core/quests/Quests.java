package dev.ksfab.core.quests;

import dev.ksfab.core.statistics.EmployeeStatistics;
import com.google.gson.Gson;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import dev.ksfab.core.handbook.Handbooks;
import dev.ksfab.core.administration.Audit;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import dev.ksfab.core.progression.Geology;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.resources.FileToIdConverter;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class Quests {
    private static final Gson GSON = new Gson();
    private static final String RECORD = "ksfab_core:quests_v1";
    private static final int MAX_QUESTS = 320;
    private static final Map<ServerPlayer, Integer> INVENTORY_STATE = new WeakHashMap<>();
    private static volatile Map<String, Definition> definitions = Map.of();
    private static volatile String validationError;
    private static final FileToIdConverter QUEST_FILES = FileToIdConverter.json("employee_quests");
    private static final FileToIdConverter ADVANCEMENT_FILES = FileToIdConverter.json("advancement");

    private Quests() {}

    public static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(Quests::commands);
        bus.<AddReloadListenerEvent>addListener(event -> event.addListener(new Loader()));
        bus.<ServerStoppedEvent>addListener(event -> {
            definitions = Map.of();
            validationError = null;
            INVENTORY_STATE.clear();
        });
        bus.<PlayerEvent.ItemCraftedEvent>addListener(event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                ItemStack stack = event.getCrafting();
                recordProgress(player, "craft", BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount());
            }
        });
        bus.<LivingDropsEvent>addListener(event -> {
            if (event.getSource().getEntity() instanceof ServerPlayer player
                    && event.getEntity().getType().getCategory() == MobCategory.MONSTER) {
                EmployeeStatistics.increment(player, EmployeeStatistics.Counter.HOSTILES_KILLED);
                recordProgress(player, "kill", BuiltInRegistries.ENTITY_TYPE.getKey(event.getEntity().getType()).toString(), 1);
            }
        });
        bus.<PlayerTickEvent.Post>addListener(event -> {
            if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 0) {
                recordInventory(player);
            }
        });
    }

    private static void recordInventory(ServerPlayer player) {
        var inventory = player.getInventory();
        int changed = inventory.getTimesChanged();
        Integer last = INVENTORY_STATE.put(player, changed);
        if (last != null && last == changed) {
            return;
        }
        Map<String, Integer> amounts = new java.util.HashMap<>();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty()) {
                amounts.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount(), Integer::sum);
            }
        }
        for (var definition : definitions.values()) {
            if (definition.kind.equals("obtain")) {
                var progress = progress(player, definition.id);
                int count = Math.min(definition.count, amounts.getOrDefault(definition.target, 0));
                if (count > progress.getInt("count")) {
                    progress.putInt("count", count);
                }
            }
        }
    }

    private static void recordProgress(ServerPlayer player, String kind, String target, int amount) {
        for (var definition : definitions.values()) {
            if (definition.kind.equals(kind) && (definition.target.equals(target) || definition.target.equals("*"))) {
                var progress = progress(player, definition.id);
                progress.putInt("count", Math.min(definition.count, progress.getInt("count") + amount));
            }
        }
    }

    static List<Row> rows(ServerPlayer player) {
        recordInventory(player);
        List<Row> rows = new ArrayList<>();
        for (var quest : definitions.values()) {
            var progress = progress(player, quest.id);
            int count = count(player, quest, progress);
            String status = progress.getBoolean("claimed") ? "Claimed" : !unlocked(player, quest) ? "Locked"
                    : count >= quest.count ? "Ready to claim" : "Available";
            var reward = reward(quest, progress);
            rows.add(new Row(quest.id, quest.chapter, quest.title, quest.description,
                    quest.kind, quest.target, count, quest.count, status, reward.item, reward.count, quest.requires));
        }
        return rows;
    }

    static void act(ServerPlayer player, String id) {
        if (!player.isAlive() || player.isSpectator() || !Handbooks.hasAuthorized(player)) {
            return;
        }
        Definition quest = definitions.get(id);
        if (quest == null || !unlocked(player, quest)) {
            return;
        }
        var progress = progress(player, id);
        if (progress.getBoolean("claimed")) {
            return;
        }
        if (quest.kind.equals("acknowledge")) {
            progress.putInt("count", 1);
        }
        if (count(player, quest, progress) < quest.count) {
            return;
        }
        Reward reward = reward(quest, progress);
        if (reward.count > 0) {
            int slot = player.getInventory().getFreeSlot();
            if (slot < 0) {
                player.sendSystemMessage(Component.literal("Free an inventory slot for your quest reward."));
                return;
            }
            var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(reward.item));
            player.getInventory().setItem(slot, new ItemStack(item, reward.count));
            player.getInventory().setChanged();
        }
        // Reward and claim marker live in the same player's save.
        progress.putBoolean("claimed", true);
        EmployeeStatistics.increment(player, EmployeeStatistics.Counter.QUESTS_CLAIMED);
    }

    private static Reward reward(Definition definition, CompoundTag progress) {
        if (progress.contains("reward_override", Tag.TAG_COMPOUND)) {
            var override = progress.getCompound("reward_override");
            var id = ResourceLocation.tryParse(override.getString("item"));
            int count = override.getInt("count");
            if (id != null && validReward(id, count)) {
                return new Reward(id.toString(), count);
            }
        }
        return new Reward(definition.reward, definition.rewardCount);
    }

    private static boolean validReward(ResourceLocation id, int count) {
        return BuiltInRegistries.ITEM.getOptional(id).filter(item -> item != net.minecraft.world.item.Items.AIR
                && item != Handbooks.HANDBOOK.get() && count > 0 && count <= item.getDefaultMaxStackSize()).isPresent();
    }

    private static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("ksfab").requires(source -> source.hasPermission(2))
                .then(Commands.literal("quests").then(Commands.literal("validate").executes(context -> {
                    if (validationError != null) {
                        context.getSource().sendFailure(Component.literal("Quest reload rejected: " + validationError));
                        return 0;
                    }
                    int quests = definitions.size();
                    long chapters = definitions.values().stream().map(Definition::chapter).distinct().count();
                    context.getSource().sendSuccess(() -> Component.literal("Validated " + quests
                            + " active quests in " + chapters + " chapters."), false);
                    return quests;
                }))));
        var root = Commands.literal("reward");
        for (String action : List.of("inspect", "override", "reset")) {
            var quest = Commands.argument("quest", StringArgumentType.word());
            if (action.equals("override")) {
                quest.then(Commands.argument("item", ResourceLocationArgument.id())
                        .then(Commands.argument("count", IntegerArgumentType.integer(1, 64)).executes(ctx ->
                                rewardCommand(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"),
                                        StringArgumentType.getString(ctx, "quest"), "override",
                                        ResourceLocationArgument.getId(ctx, "item"), IntegerArgumentType.getInteger(ctx, "count")))));
            } else {
                quest.executes(ctx -> rewardCommand(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"),
                        StringArgumentType.getString(ctx, "quest"), action, null, 0));
            }
            root.then(Commands.literal(action).then(Commands.argument("player", EntityArgument.player()).then(quest)));
        }
        event.getDispatcher().register(Commands.literal("ksfab").requires(source -> source.hasPermission(2))
                .then(Commands.literal("quest").then(root)));
    }

    private static int rewardCommand(net.minecraft.commands.CommandSourceStack source, ServerPlayer player,
                                     String id, String action, ResourceLocation item, int amount) {
        var definition = definitions.get(id);
        if (definition == null) {
            source.sendFailure(Component.literal("Unknown quest ID."));
            return 0;
        }
        var state = progress(player, id);
        Reward previous = reward(definition, state);
        if (action.equals("override")) {
            if (!validReward(item, amount)) {
                source.sendFailure(Component.literal("Invalid item or stack count."));
                return 0;
            }
            CompoundTag override = new CompoundTag();
            override.putString("item", item.toString());
            override.putInt("count", amount);
            state.put("reward_override", override);
        } else if (action.equals("reset")) {
            state.remove("reward_override");
        }
        Reward effective = reward(definition, state);
        if (!action.equals("inspect")) {
            Audit.log(source, player.getUUID(), "quest.reward." + id,
                    previous.count + " " + previous.item, effective.count + " " + effective.item);
        }
        source.sendSuccess(() -> Component.literal(id + " reward · " + effective.count + " "
                + (effective.item == null ? "items" : effective.item)), false);
        return 1;
    }

    private record Reward(String item, int count) {}

    private static int count(ServerPlayer player, Definition quest, CompoundTag state) {
        if (quest.kind.equals("milestone")) {
            return Geology.hasRenewableStone(player) ? 1 : 0;
        }
        if (quest.kind.equals("advancement")) {
            var advancement = player.serverLevel().getServer().getAdvancements().get(ResourceLocation.parse(quest.target));
            if (advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone()) {
                return 1;
            }
        }
        return state.getInt("count");
    }

    public static int availableCount() {
        return definitions.size();
    }

    public static int claimedCount(ServerPlayer player) {
        var saved = player.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG)
                .getCompound(RECORD);
        int count = 0;
        for (String id : saved.getAllKeys()) {
            if (definitions.containsKey(id) && saved.getCompound(id).getBoolean("claimed")) {
                count++;
            }
        }
        return count;
    }

    public static boolean hasClaimed(ServerPlayer player, String id) {
        return player.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG)
                .getCompound(RECORD).getCompound(id).getBoolean("claimed");
    }

    private static boolean unlocked(ServerPlayer player, Definition quest) {
        return quest.requires.stream().allMatch(id -> progress(player, id).getBoolean("claimed"));
    }

    private static CompoundTag progress(ServerPlayer player, String id) {
        var persistent = Handbooks.persistent(player);
        if (!persistent.contains(RECORD, Tag.TAG_COMPOUND)) {
            persistent.put(RECORD, new CompoundTag());
        }
        var quests = persistent.getCompound(RECORD);
        if (!quests.contains(id, Tag.TAG_COMPOUND)) {
            quests.put(id, new CompoundTag());
        }
        return quests.getCompound(id);
    }

    private static void validate(Definition q, ResourceManager resources) {
        if (q.id == null || !q.id.matches("[a-z0-9_]{1,48}") || q.chapter == null || q.chapter.isBlank() || q.chapter.length() > 64
                || q.title == null || q.title.isBlank() || q.title.length() > 96 || q.description == null || q.description.length() > 512
                || q.kind == null || q.target == null || q.requires == null || q.requires.size() > 32
                || new HashSet<>(q.requires).size() != q.requires.size() || q.count < 1 || q.count > 10_000 || q.rewardCount < 0 || q.rewardCount > 64) {
            throw new IllegalArgumentException("Invalid quest fields: " + q.id);
        }
        boolean valid = switch (q.kind) {
            case "obtain", "craft" -> BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(q.target));
            case "kill" -> "*".equals(q.target) || BuiltInRegistries.ENTITY_TYPE.containsKey(ResourceLocation.parse(q.target));
            case "acknowledge" -> q.count == 1;
            case "advancement" -> q.count == 1
                    && resources.getResource(ADVANCEMENT_FILES.idToFile(ResourceLocation.parse(q.target))).isPresent();
            case "milestone" -> q.count == 1 && "renewable_stone".equals(q.target);
            default -> false;
        };
        if (!valid) {
            throw new IllegalArgumentException("Invalid objective for " + q.id);
        }
        if (q.rewardCount > 0) {
            var reward = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(q.reward)).orElseThrow();
            if (reward == net.minecraft.world.item.Items.AIR || q.rewardCount > reward.getDefaultMaxStackSize()
                    || reward == Handbooks.HANDBOOK.get()) {
                throw new IllegalArgumentException("Invalid reward for " + q.id);
            }
        }
    }

    private static void visit(String id, Map<String, Definition> definitions, Set<String> active, Set<String> done) {
        if (done.contains(id)) {
            return;
        }
        Definition quest = definitions.get(id);
        if (quest == null || !active.add(id)) {
            throw new IllegalArgumentException("Missing or cyclic prerequisite: " + id);
        }
        for (String prerequisite : quest.requires) {
            visit(prerequisite, definitions, active, done);
        }
        active.remove(id);
        done.add(id);
    }

    private record ReloadResult(Map<String, Definition> catalog, String error) {}

    private static final class Loader extends SimplePreparableReloadListener<ReloadResult> {
        @Override
        protected ReloadResult prepare(ResourceManager resources, ProfilerFiller profiler) {
            Map<String, Definition> loaded = new LinkedHashMap<>();
            for (var entry : QUEST_FILES.listMatchingResources(resources).entrySet().stream()
                    .sorted(Map.Entry.comparingByKey()).toList()) {
                try (var reader = entry.getValue().openAsReader()) {
                    for (var element : JsonParser.parseReader(reader).getAsJsonArray()) {
                        Definition definition = GSON.fromJson(element, Definition.class);
                        if (definition.mod != null && !net.neoforged.fml.ModList.get().isLoaded(definition.mod)) {
                            continue;
                        }
                        validate(definition, resources);
                        if (loaded.putIfAbsent(definition.id, definition) != null || loaded.size() > MAX_QUESTS) {
                            throw new IllegalArgumentException("Duplicate quest ID or too many quests: " + definition.id);
                        }
                    }
                } catch (java.io.IOException | RuntimeException exception) {
                    return new ReloadResult(Map.of(), entry.getKey() + " · " + exception.getMessage());
                }
            }
            try {
                if (loaded.isEmpty()) {
                    throw new IllegalArgumentException("No active quests found");
                }
                Set<String> done = new HashSet<>();
                for (String id : loaded.keySet()) {
                    visit(id, loaded, new HashSet<>(), done);
                }
                return new ReloadResult(java.util.Collections.unmodifiableMap(loaded), null);
            } catch (RuntimeException exception) {
                return new ReloadResult(Map.of(), exception.getMessage());
            }
        }

        @Override
        protected void apply(ReloadResult result, ResourceManager resources, ProfilerFiller profiler) {
            validationError = result.error;
            if (result.error != null) {
                LogUtils.getLogger().error("Keeping previous KSFAB quest definitions because validation failed: {}", result.error);
                return;
            }
            definitions = result.catalog;
            INVENTORY_STATE.clear();
            LogUtils.getLogger().info("Loaded {} validated KSFAB quests", definitions.size());
        }
    }

    private record Definition(String id, String chapter, String title, String description, String kind, String target,
                              int count, List<String> requires, String reward, int rewardCount, String mod) {}

    public record Row(String id, String chapter, String title, String description, String kind, String target,
                      int progress, int count, String status, String reward, int rewardCount, List<String> requires) {}
}
