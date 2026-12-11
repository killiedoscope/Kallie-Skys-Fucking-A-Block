package dev.ksfab.core.client;

import dev.ksfab.core.KSFABCore;
import dev.ksfab.core.quests.QuestNetwork;
import dev.ksfab.core.quests.Quests.Row;
import java.util.Arrays;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class HandbookScreen extends Screen {
    private final Screen parent;
    private List<Row> rows;
    private int chapter;
    private int offset;
    private String selected;
    private int left;
    private int top;
    private int panelWidth;
    private int listWidth;
    private int visibleRows;
    private boolean graph = true;
    private int panX;
    private int panY;
    private boolean dragging;
    private Map<String, Node> nodes = Map.of();
    private static final int NODE_WIDTH = 104;
    private static final int NODE_HEIGHT = 26;
    private static final int COLUMN_STEP = 122;
    private static final int ROW_STEP = 38;

    private HandbookScreen(Screen parent, List<Row> rows) {
        super(Component.translatable("item.ksfab_core.employee_handbook"));
        this.parent = parent;
        this.rows = rows;
    }

    @Override
    protected void init() {
        panelWidth = Math.min(440, width - 12);
        left = (width - panelWidth) / 2;
        top = 6;
        listWidth = panelWidth * 45 / 100;
        visibleRows = Math.max(1, (height - 104) / 23);
        rebuild();
    }

    private void rebuild() {
        clearWidgets();
        var chapters = rows.stream().map(Row::chapter).distinct().toList();
        if (chapters.isEmpty()) {
            return;
        }
        chapter = Math.clamp(chapter, 0, chapters.size() - 1);
        addRenderableWidget(Button.builder(Component.literal("<"), button -> navigate(-1, chapters.size()))
                .bounds(left + 7, top + 26, 20, 20).build());
        addRenderableWidget(Button.builder(Component.literal(">"), button -> navigate(1, chapters.size()))
                .bounds(left + panelWidth - 27, top + 26, 20, 20).build());
        var chapterRows = rows.stream().filter(row -> row.chapter().equals(chapters.get(chapter))).toList();
        offset = Math.clamp(offset, 0, Math.max(0, chapterRows.size() - visibleRows));
        if (chapterRows.stream().noneMatch(row -> row.id().equals(selected))) {
            selected = chapterRows.getFirst().id();
        }
        nodes = layout(chapterRows);
        clampPan();
        for (int i = offset; !graph && i < chapterRows.size() && i < offset + visibleRows; i++) {
            Row row = chapterRows.get(i);
            String text = font.plainSubstrByWidth(row.title(), listWidth - 17);
            addRenderableWidget(Button.builder(Component.literal(text), button -> {
                        selected = row.id();
                        rebuild();
                    }).bounds(left + 6, top + 52 + 23 * (i - offset), listWidth, 20)
                    .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(row.title() + " · " + row.status())))
                    .build());
        }
        detail().ifPresent(row -> {
            boolean ready = row.status().equals("Ready to claim");
            boolean acknowledge = row.status().equals("Available") && row.kind().equals("acknowledge");
            if (ready || acknowledge) {
                addRenderableWidget(Button.builder(Component.literal(ready ? "Claim reward" : "Acknowledge"),
                                button -> PacketDistributor.sendToServer(new QuestNetwork.Request(row.id())))
                        .bounds(left + listWidth + 17, height - 31, panelWidth - listWidth - 23, 20).build());
            }
        });
        int half = (listWidth - 3) / 2;
        addRenderableWidget(Button.builder(Component.literal("Refresh"), button ->
                        PacketDistributor.sendToServer(new QuestNetwork.Request("")))
                .bounds(left + 6, height - 31, half, 20).build());
        addRenderableWidget(Button.builder(Component.literal(graph ? "List" : "Map"), button -> {
                    graph = !graph;
                    rebuild();
                }).bounds(left + 9 + half, height - 31, half, 20).build());
    }

    private void navigate(int step, int size) {
        chapter = Math.floorMod(chapter + step, size);
        offset = 0;
        panX = 0;
        panY = 0;
        selected = null;
        rebuild();
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (graph && inGraph(x, y)) {
            panX -= (int) (horizontal * 30 + (hasShiftDown() ? vertical * 40 : 0));
            panY -= hasShiftDown() ? 0 : (int) (vertical * 30);
            clampPan();
            return true;
        }
        if (graph || vertical == 0) {
            return super.mouseScrolled(x, y, horizontal, vertical);
        }
        offset += vertical > 0 ? -1 : 1;
        rebuild();
        return true;
    }

    private static Map<String, Node> layout(List<Row> rows) {
        Map<String, Row> byId = new HashMap<>();
        rows.forEach(row -> byId.put(row.id(), row));
        Map<String, Integer> depths = new HashMap<>();
        Map<Integer, Integer> lanes = new HashMap<>();
        Map<String, Node> result = new LinkedHashMap<>();
        for (Row row : rows) {
            int depth = depth(row, byId, depths);
            int lane = lanes.merge(depth, 1, Integer::sum) - 1;
            result.put(row.id(), new Node(row, depth * COLUMN_STEP, lane * ROW_STEP));
        }
        return result;
    }

    private static int depth(Row row, Map<String, Row> rows, Map<String, Integer> depths) {
        Integer known = depths.get(row.id());
        if (known != null) {
            return known;
        }
        int depth = 0;
        for (String requirement : requirements(row)) {
            Row parent = rows.get(requirement);
            if (parent != null) {
                depth = Math.max(depth, 1 + depth(parent, rows, depths));
            }
        }
        depths.put(row.id(), depth);
        return depth;
    }

    private static List<String> requirements(Row row) {
        return row.requires() == null ? List.of() : row.requires();
    }

    private boolean inGraph(double x, double y) {
        return x >= left + 6 && x < left + 6 + listWidth && y >= top + 52 && y < height - 36;
    }

    private void clampPan() {
        int endX = 0;
        int endY = 0;
        for (Node node : nodes.values()) {
            endX = Math.max(endX, node.x + NODE_WIDTH);
            endY = Math.max(endY, node.y + NODE_HEIGHT);
        }
        panX = Math.clamp(panX, 0, Math.max(0, endX + 12 - listWidth));
        panY = Math.clamp(panY, 0, Math.max(0, endY + 12 - (height - top - 88)));
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (graph && inGraph(x, y) && (button == 0 || button == 2)) {
            dragging = true;
            if (button == 0) {
                for (Node node : nodes.values()) {
                    int nx = left + 12 + node.x - panX;
                    int ny = top + 58 + node.y - panY;
                    if (x >= nx && x < nx + NODE_WIDTH && y >= ny && y < ny + NODE_HEIGHT) {
                        selected = node.row.id();
                        rebuild();
                        break;
                    }
                }
            }
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (dragging) {
            panX -= (int) dx;
            panY -= (int) dy;
            clampPan();
            return true;
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (dragging) {
            dragging = false;
            return true;
        }
        return super.mouseReleased(x, y, button);
    }

    private void renderGraph(GuiGraphics g) {
        int originX = left + 12 - panX;
        int originY = top + 58 - panY;
        g.enableScissor(left + 6, top + 52, left + 6 + listWidth, height - 36);
        g.fill(left + 6, top + 52, left + 6 + listWidth, height - 36, 0xff181b1c);
        for (Node node : nodes.values()) {
            for (String requirement : requirements(node.row)) {
                Node parent = nodes.get(requirement);
                if (parent == null) {
                    continue;
                }
                int fromX = originX + parent.x + NODE_WIDTH;
                int fromY = originY + parent.y + NODE_HEIGHT / 2;
                int toX = originX + node.x;
                int toY = originY + node.y + NODE_HEIGHT / 2;
                int bend = fromX + 8;
                int colour = parent.row.status().equals("Claimed") ? 0xff72ab8a : 0xff596064;
                g.fill(fromX, fromY, bend + 1, fromY + 1, colour);
                g.fill(bend, Math.min(fromY, toY), bend + 1, Math.max(fromY, toY) + 1, colour);
                g.fill(bend, toY, toX, toY + 1, colour);
            }
        }
        for (Node node : nodes.values()) {
            int x = originX + node.x;
            int y = originY + node.y;
            int colour = switch (node.row.status()) {
                case "Claimed" -> 0xff72ab8a;
                case "Ready to claim" -> 0xffefbd6e;
                case "Available" -> 0xff8fb2c1;
                default -> 0xff81888d;
            };
            g.fill(x, y, x + NODE_WIDTH, y + NODE_HEIGHT, 0xff31383b);
            g.renderOutline(x, y, NODE_WIDTH, NODE_HEIGHT, node.row.id().equals(selected) ? 0xfff9ddb1 : colour);
            g.drawString(font, font.plainSubstrByWidth(node.row.title(), NODE_WIDTH - 10), x + 5, y + 4, 0xfff3eee1, false);
            g.drawString(font, node.row.status(), x + 5, y + 15, colour, false);
        }
        g.disableScissor();
    }

    private record Node(Row row, int x, int y) {}

    private java.util.Optional<Row> detail() {
        return rows.stream().filter(row -> row.id().equals(selected)).findFirst();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left, top, left + panelWidth, height - 6, 0xf0232627);
        graphics.fill(left, top, left + panelWidth, top + 3, 0xffd49030);
        graphics.drawCenteredString(font, title, width / 2, top + 10, 0xf9ddb1);
        var chapters = rows.stream().map(Row::chapter).distinct().toList();
        if (chapters.isEmpty()) {
            graphics.drawCenteredString(font, "No quest chapters loaded.", width / 2, top + 35, 0xffffff);
        } else {
            graphics.drawCenteredString(font, font.plainSubstrByWidth(chapters.get(chapter), panelWidth - 62),
                    width / 2, top + 32, 0xf9ddb1);
        }
        if (graph) {
            renderGraph(graphics);
        }
        detail().ifPresent(row -> {
            int x = left + listWidth + 17;
            int y = top + 54;
            int space = panelWidth - listWidth - 22;
            graphics.enableScissor(x, y, left + panelWidth - 5, height - 37);
            for (var line : font.split(Component.literal(row.title()), space)) {
                graphics.drawString(font, line, x, y, 0xf9ddb1, false);
                y += 10;
            }
            graphics.drawString(font, row.status(), x, y + 4, 0xdfaf64, false);
            y += 19;
            for (var line : font.split(Component.literal(row.description()), space)) {
                graphics.drawString(font, line, x, y, 0xffffff, false);
                y += 10;
            }
            if (row.status().equals("Locked")) {
                var missing = rows.stream().filter(candidate -> requirements(row).contains(candidate.id())
                        && !candidate.status().equals("Claimed")).map(Row::title).toList();
                for (var line : font.split(Component.literal("Requires " + String.join(", ", missing)), space)) {
                    graphics.drawString(font, line, x, y + 4, 0xdfaf64, false);
                    y += 10;
                }
            }
            graphics.drawString(font, "Progress " + row.progress() + " / " + row.count(), x, y + 6, 0xd5d9d9, false);
            if (row.rewardCount() > 0) {
                ResourceLocation id = ResourceLocation.tryParse(row.reward());
                if (id != null) {
                    var item = BuiltInRegistries.ITEM.get(id);
                    var stack = new ItemStack(item, row.rewardCount());
                    graphics.renderItem(stack, x, y + 18);
                    graphics.renderItemDecorations(font, stack, x, y + 18);
                    graphics.drawString(font, stack.getHoverName(), x + 19, y + 22, 0xd5d9d9, false);
                }
            }
            graphics.disableScissor();
        });
        for (var renderable : renderables) {
            renderable.render(graphics, mouseX, mouseY, partialTick);
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @EventBusSubscriber(modid = KSFABCore.ID, value = Dist.CLIENT)
    public static final class ClientEvents {
        private ClientEvents() {}

        @SubscribeEvent
        public static void tick(ClientTickEvent.Post event) {
            var minecraft = Minecraft.getInstance();
            var connection = minecraft.getConnection();
            if (connection == null) {
                return;
            }
            var payload = QuestNetwork.take(connection.getConnection());
            if (payload == null) {
                return;
            }
            List<Row> rows = Arrays.asList(QuestNetwork.JSON.fromJson(payload.rows(), Row[].class));
            if (minecraft.screen instanceof HandbookScreen screen) {
                screen.rows = rows;
                screen.rebuild();
            } else if (payload.open()) {
                minecraft.setScreen(new HandbookScreen(minecraft.screen, rows));
            }
        }
    }
}
