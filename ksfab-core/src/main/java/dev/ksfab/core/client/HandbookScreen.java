package dev.ksfab.core.client;

import dev.ksfab.core.KSFABCore;
import dev.ksfab.core.mail.MailNetwork;
import dev.ksfab.core.mail.ManagementMail.Letter;
import dev.ksfab.core.quests.QuestNetwork;
import dev.ksfab.core.quests.QuestNetwork.EmployeeProfile;
import java.time.Instant;
import java.util.ArrayList;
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
    private EmployeeProfile profile;
    private ProfilePage profilePage;
    private int profileOffset;
    private List<Letter> inbox;
    private int letterIndex;
    private int chapter;
    private int offset;
    private int detailOffset;
    private int detailMaxOffset;
    private String selected;
    private int left;
    private int top;
    private int panelWidth;
    private int listWidth;
    private int visibleRows;
    private boolean graph = true;
    private double panX;
    private double panY;
    private float graphScale;
    private boolean dragging;
    private Map<String, Node> nodes = Map.of();
    private static final int NODE_WIDTH = 104;
    private static final int NODE_HEIGHT = 26;
    private static final int COLUMN_STEP = 122;
    private static final int ROW_STEP = 38;
    private static final int GRAPH_PADDING = 6;
    private static final int TARGET_MAP_ROWS = 5;

    private HandbookScreen(Screen parent, List<Row> rows, EmployeeProfile profile) {
        super(Component.translatable("item.ksfab_core.employee_handbook"));
        this.parent = parent;
        this.rows = rows;
        this.profile = profile;
    }

    @Override
    protected void init() {
        int margin = Math.clamp(width / 40, 6, 24);
        panelWidth = width - 2 * margin;
        left = (width - panelWidth) / 2;
        top = 6;
        visibleRows = Math.max(1, (height - 104) / 23);
        rebuild();
    }

    private void rebuild() {
        clearWidgets();
        int detailsWidth = Math.clamp(panelWidth / 3, Math.min(132, panelWidth / 2), 300);
        listWidth = graph ? panelWidth - detailsWidth : Math.min(300, panelWidth * 45 / 100);
        int targetHeight = 2 * GRAPH_PADDING + (TARGET_MAP_ROWS - 1) * ROW_STEP + NODE_HEIGHT;
        graphScale = Math.clamp((float) graphHeight() / targetHeight, 0.65f, 1.0f);
        if (profile != null) {
            addRenderableWidget(Button.builder(Component.literal(profilePage == null ? "Profile" : "Quests"), button -> {
                profilePage = profilePage == null ? ProfilePage.OVERVIEW : null;
                profileOffset = 0;
                rebuild();
            }).bounds(left + 7, top + 6, 46, 18).build());
        }
        if (profilePage != null) {
            int tabs = ProfilePage.values().length - (inbox == null ? 1 : 0);
            int tabWidth = (panelWidth - 14) / tabs;
            for (ProfilePage page : ProfilePage.values()) {
                if (page == ProfilePage.MAIL && inbox == null) {
                    continue;
                }
                var tab = Button.builder(Component.literal(page.title), button -> {
                    profilePage = page;
                    profileOffset = 0;
                    if (page == ProfilePage.MAIL) {
                        PacketDistributor.sendToServer(new MailNetwork.Request(""));
                    }
                    rebuild();
                }).bounds(left + 7 + page.ordinal() * tabWidth, top + 28, tabWidth - 2, 18).build();
                tab.active = profilePage != page;
                addRenderableWidget(tab);
            }
            if (profilePage == ProfilePage.MAIL) {
                addMailControls();
            }
            return;
        }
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
                        detailOffset = 0;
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
                    detailOffset = 0;
                    rebuild();
                }).bounds(left + 9 + half, height - 31, half, 20).build());
    }

    public String currentChapter() {
        if (profilePage != null) {
            return "";
        }
        return rows.stream().map(Row::chapter).distinct().skip(chapter).findFirst().orElse("");
    }

    private void navigate(int step, int size) {
        chapter = Math.floorMod(chapter + step, size);
        offset = 0;
        panX = 0;
        panY = 0;
        selected = null;
        detailOffset = 0;
        rebuild();
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (profilePage != null) {
            if (vertical != 0) {
                profileOffset = Math.clamp(profileOffset + (vertical > 0 ? -1 : 1),
                        0, Math.max(0, profileLines().size() - visibleProfileLines()));
            }
            return true;
        }
        if (x >= left + listWidth + 13 && x < left + panelWidth && y >= top + 52 && y < height - 37) {
            detailOffset = Math.clamp(detailOffset - (int) Math.signum(vertical) * 20, 0, detailMaxOffset);
            return true;
        }
        if (graph && inGraph(x, y)) {
            panX -= (horizontal * 30 + (hasShiftDown() ? vertical * 40 : 0)) / graphScale;
            panY -= hasShiftDown() ? 0 : vertical * 30 / graphScale;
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

    private int graphLeft() {
        return left + 6;
    }

    private int graphTop() {
        return top + 52;
    }

    private int graphBottom() {
        return height - 36;
    }

    private int graphHeight() {
        return graphBottom() - graphTop();
    }

    private boolean inGraph(double x, double y) {
        return x >= graphLeft() && x < graphLeft() + listWidth && y >= graphTop() && y < graphBottom();
    }

    private void clampPan() {
        int endX = 0;
        int endY = 0;
        for (Node node : nodes.values()) {
            endX = Math.max(endX, node.x + NODE_WIDTH);
            endY = Math.max(endY, node.y + NODE_HEIGHT);
        }
        panX = Math.clamp(panX, 0, Math.max(0, endX + 2 * GRAPH_PADDING - listWidth / graphScale));
        panY = Math.clamp(panY, 0, Math.max(0, endY + 2 * GRAPH_PADDING - graphHeight() / graphScale));
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (profilePage == null && graph && inGraph(x, y) && (button == 0 || button == 2)) {
            dragging = true;
            if (button == 0) {
                double mapX = (x - graphLeft()) / graphScale + panX - GRAPH_PADDING;
                double mapY = (y - graphTop()) / graphScale + panY - GRAPH_PADDING;
                for (Node node : nodes.values()) {
                    if (mapX >= node.x && mapX < node.x + NODE_WIDTH
                            && mapY >= node.y && mapY < node.y + NODE_HEIGHT) {
                        selected = node.row.id();
                        detailOffset = 0;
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
            panX -= dx / graphScale;
            panY -= dy / graphScale;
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
        g.enableScissor(graphLeft(), graphTop(), graphLeft() + listWidth, graphBottom());
        g.fill(graphLeft(), graphTop(), graphLeft() + listWidth, graphBottom(), 0xff181b1c);
        g.pose().pushPose();
        g.pose().translate(graphLeft(), graphTop(), 0);
        g.pose().scale(graphScale, graphScale, 1);
        g.pose().translate(GRAPH_PADDING - panX, GRAPH_PADDING - panY, 0);
        for (Node node : nodes.values()) {
            for (String requirement : requirements(node.row)) {
                Node parent = nodes.get(requirement);
                if (parent == null) {
                    continue;
                }
                int fromX = parent.x + NODE_WIDTH;
                int fromY = parent.y + NODE_HEIGHT / 2;
                int toX = node.x;
                int toY = node.y + NODE_HEIGHT / 2;
                int bend = fromX + 8;
                int colour = parent.row.status().equals("Claimed") ? 0xff72ab8a : 0xff596064;
                g.fill(fromX, fromY, bend + 1, fromY + 1, colour);
                g.fill(bend, Math.min(fromY, toY), bend + 1, Math.max(fromY, toY) + 1, colour);
                g.fill(bend, toY, toX, toY + 1, colour);
            }
        }
        for (Node node : nodes.values()) {
            int x = node.x;
            int y = node.y;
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
        g.pose().popPose();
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
        if (profilePage != null) {
            var lines = profileLines();
            profileOffset = Math.min(profileOffset, Math.max(0, lines.size() - visibleProfileLines()));
            int y = top + 54;
            for (int i = profileOffset; i < lines.size() && i < profileOffset + visibleProfileLines(); i++) {
                graphics.drawString(font, lines.get(i),
                        left + 10, y, 0xffffff, false);
                y += 13;
            }
            for (var renderable : renderables) {
                renderable.render(graphics, mouseX, mouseY, partialTick);
            }
            return;
        }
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
            int contentTop = top + 54;
            int y = contentTop - detailOffset;
            int space = panelWidth - listWidth - 22;
            graphics.enableScissor(x, contentTop, left + panelWidth - 5, height - 37);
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
            detailMaxOffset = Math.max(0, y + detailOffset + (row.rewardCount() > 0 ? 36 : 17) - (height - 37));
            detailOffset = Math.min(detailOffset, detailMaxOffset);
            graphics.disableScissor();
        });
        for (var renderable : renderables) {
            renderable.render(graphics, mouseX, mouseY, partialTick);
        }
    }

    private void addMailControls() {
        if (inbox.isEmpty()) {
            return;
        }
        letterIndex = Math.clamp(letterIndex, 0, inbox.size() - 1);
        int y = height - 31;
        var previous = Button.builder(Component.literal("<"), button -> selectLetter(-1)).bounds(left + 7, y, 20, 20).build();
        var next = Button.builder(Component.literal(">"), button -> selectLetter(1)).bounds(left + 30, y, 20, 20).build();
        previous.active = letterIndex > 0;
        next.active = letterIndex + 1 < inbox.size();
        addRenderableWidget(previous);
        addRenderableWidget(next);
        Letter letter = inbox.get(letterIndex);
        if (!letter.read()) {
            addRenderableWidget(Button.builder(Component.literal("Mark as read"), button ->
                            PacketDistributor.sendToServer(new MailNetwork.Request(letter.id().toString())))
                    .bounds(left + 55, y, 86, 20).build());
        }
    }

    private void selectLetter(int step) {
        letterIndex += step;
        profileOffset = 0;
        rebuild();
    }

    private void updateInbox(List<Letter> letters) {
        if (letters == null) {
            return;
        }
        if (inbox != null && letterIndex < inbox.size()) {
            var selectedId = inbox.get(letterIndex).id();
            for (int i = 0; i < letters.size(); i++) {
                if (letters.get(i).id().equals(selectedId)) {
                    letterIndex = i;
                    break;
                }
            }
        }
        inbox = letters;
    }

    private int visibleProfileLines() {
        int footer = profilePage == ProfilePage.MAIL ? 89 : 65;
        return Math.max(1, (height - top - footer) / 13);
    }

    private List<String> profileContent() {
        List<String> lines = new ArrayList<>();
        switch (profilePage) {
            case OVERVIEW -> {
                lines.add("Employee · " + profile.name());
                lines.add("Rank · " + profile.rank());
                lines.add("Difficulty · " + profile.difficulty());
                lines.add("Handbook copy · " + profile.issue());
                lines.add("Quests claimed · " + profile.claimed() + " / " + profile.quests());
            }
            case STATISTICS -> {
                profile.statistics().forEach((label, count) -> lines.add(label + " · " + count));
                if (lines.isEmpty()) {
                    lines.add("No employee statistics measured yet.");
                }
            }
            case MAIL -> {
                if (inbox.isEmpty()) {
                    lines.add("No management correspondence.");
                } else {
                    Letter letter = inbox.get(letterIndex);
                    lines.add("Message " + (letterIndex + 1) + " / " + inbox.size()
                            + (letter.read() ? " · Read" : " · Unread"));
                    lines.add(letter.sender() + " · " + Instant.ofEpochSecond(letter.timestamp()));
                    lines.add(letter.subject());
                    lines.add("");
                    lines.add(letter.body());
                }
            }
            case INCIDENTS -> {
                for (var incident : profile.incidents()) {
                    lines.add("Void report #" + incident.number() + " · " + Instant.ofEpochSecond(incident.timestamp()));
                    lines.add(incident.difficulty() + " · " + incident.retained() + " returned · "
                            + incident.destroyed() + " permanently lost");
                    lines.add("");
                }
                if (lines.isEmpty()) {
                    lines.add("No void reports on file.");
                }
            }
        }
        return lines;
    }

    private List<net.minecraft.util.FormattedCharSequence> profileLines() {
        return profileContent().stream().flatMap(line ->
                font.split(Component.literal(line), panelWidth - 20).stream()).toList();
    }

    private enum ProfilePage {
        OVERVIEW("Overview"), STATISTICS("Statistics"), INCIDENTS("Void reports"), MAIL("Mail");

        private final String title;

        ProfilePage(String title) {
            this.title = title;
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
            if (payload == null && !(minecraft.screen instanceof HandbookScreen)) {
                return;
            }
            var mail = MailNetwork.take(connection.getConnection());
            List<Letter> letters = mail == null ? null
                    : Arrays.asList(QuestNetwork.JSON.fromJson(mail.json(), Letter[].class));
            var profilePayload = QuestNetwork.takeProfile(connection.getConnection());
            EmployeeProfile profile = profilePayload == null ? null
                    : QuestNetwork.JSON.fromJson(profilePayload.json(), EmployeeProfile.class);
            if (payload == null) {
                if ((profile != null || letters != null) && minecraft.screen instanceof HandbookScreen screen) {
                    if (profile != null) {
                        screen.profile = profile;
                    }
                    screen.updateInbox(letters);
                    screen.rebuild();
                }
                return;
            }
            List<Row> rows = Arrays.asList(QuestNetwork.JSON.fromJson(payload.rows(), Row[].class));
            if (minecraft.screen instanceof HandbookScreen screen) {
                screen.rows = rows;
                screen.updateInbox(letters);
                if (profile != null) {
                    screen.profile = profile;
                }
                screen.rebuild();
            } else if (payload.open()) {
                var screen = new HandbookScreen(minecraft.screen, rows, profile);
                screen.updateInbox(letters);
                minecraft.setScreen(screen);
            }
        }
    }
}
