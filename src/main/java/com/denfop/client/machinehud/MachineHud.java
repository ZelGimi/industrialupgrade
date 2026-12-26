package com.denfop.client.machinehud;

import com.denfop.IUItem;
import com.denfop.api.machinehud.MachineHudData;
import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.config.ModConfig;
import com.denfop.network.packet.PacketMachineHudRequest;
import com.denfop.recipes.ItemStackHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.lwjgl.glfw.GLFW;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

@EventBusSubscriber(modid = "industrialupgrade", value = Dist.CLIENT)
public final class MachineHud {
    private static final int CYAN = 0xFF85EEFF, MUTED = 0xFF90AEBE, WHITE = 0xFFE5FAFF;
    private static BlockPos target;
    private static Object world;
    private static CompoundTag snapshot;
    private static int serial = 0, page = 0;
    private static long nextQuery = 0, received = 0;
    private static boolean ctrlHeld, altHeld, analyzerHeld;

    private static CompoundTag cachedSample;
    private static Object cachedLanguage, cachedFont;
    private static final Map<String, String> translations = new HashMap<>();
    private static final Map<Double, String> numbers = new HashMap<>();
    private static final Map<CompoundTag, ItemStack> stacks = new IdentityHashMap<>();
    private static final Map<CompoundTag, String> counts = new IdentityHashMap<>();
    private static final Map<CompoundTag, String> amounts = new IdentityHashMap<>();
    private static final Map<String, Integer> widths = new HashMap<>();
    private static List<List<Row>> cachedPages;
    private static int cachedWidth, cachedRoom;
    private static boolean cachedAnalyzer;
    private static ItemStack bookIcon;
    private static BlockEntityBase iconBase;
    private static Object iconState;
    private static ItemStack compactIcon;
    private static long iconUntil;
    private static ItemStack namedIcon;
    private static String cachedName;

    private static void invalidateSample() {
        cachedPages = null;
        stacks.clear();
        counts.clear();
        amounts.clear();
        numbers.clear();
        widths.clear();
        namedIcon = null;
        cachedName = null;
    }

    private static void prepareCache(Minecraft mc, CompoundTag sample) {
        Object language = net.minecraft.locale.Language.getInstance();
        if (cachedLanguage != language || cachedFont != mc.font) {
            cachedLanguage = language;
            cachedFont = mc.font;
            translations.clear();
            bookIcon = null;
            invalidateSample();
        }
        if (cachedSample != sample) {
            cachedSample = sample;
            invalidateSample();
        }
    }

    private static int textWidth(Minecraft mc, String value) {
        Integer width = widths.get(value);
        if (width != null) return width;
        int result = mc.font.width(value);
        if (widths.size() < 1024) widths.put(value, result);
        return result;
    }

    private static final HudMesh FRAME = new HudMesh(),
            SCAN = new HudMesh(),
            STRUCTURE = new HudMesh(),
            GAUGES = new HudMesh();
    private static final List<List<Row>> EMPTY_PAGES = List.of(List.of());
    private static List<Row> geometryRows;
    private static int geometryX, geometryY, geometryWidth, geometryHeight;
    private static boolean geometryExpanded;
    private static List<Row> gaugeRows;
    private static CompoundTag gaugeData;
    private static int gaugeX, gaugeY, gaugeWidth;
    private static boolean gaugeExpanded, gaugePrimitive, flowMotion, quantumMotion, thermalMotion;
    private static long thermalUntil, gaugeStamp = Long.MIN_VALUE;
    private static final List<SlotCount> slotCounts = new ArrayList<>();

    private record SlotCount(String count, int x, int y) {}

    private static void releaseMeshes() {
        FRAME.close();
        SCAN.close();
        STRUCTURE.close();
        GAUGES.close();
        geometryRows = null;
        gaugeRows = null;
        gaugeData = null;
    }

    private MachineHud() {}

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut e) {
        clear();
        world = null;
        releaseMeshes();
    }

    @SubscribeEvent
    public static void overlay(RenderGuiEvent.Post event) {
        render(event.getGuiGraphics());
    }

    public static void accept(CompoundTag tag) {
        if (!ModConfig.machineHudEnabled()) return;
        Minecraft mc = Minecraft.getInstance();
        if (target != null
                && mc.level == world
                && mc.level != null
                && tag.getLongOr("pos", 0L) == target.asLong()
                && tag.getIntOr("serial", 0) == serial
                && mc.level
                        .dimension()
                        .identifier()
                        .toString()
                        .equals(tag.getStringOr("dimension", ""))) {
            received = System.nanoTime();
            updateThermals(tag, received);
            snapshot = tag;
        }
    }

    private static void clear() {
        target = null;
        snapshot = null;
        thermalViews.clear();
        nextQuery = 0;
        page = 0;
        serial++;
        cachedSample = null;
        invalidateSample();
        translations.clear();
        iconBase = null;
        iconState = null;
        compactIcon = null;
        bookIcon = null;
        geometryRows = null;
        gaugeRows = null;
        gaugeData = null;
    }

    private static String tr(String key) {
        String result = translations.get(key);
        if (result == null) {
            result = Component.translatable(key).getString();
            if (translations.size() < 512) translations.put(key, result);
        }
        return result;
    }

    private static boolean down(Minecraft mc, int a, int b) {
        long window = mc.getWindow().handle();
        return GLFW.glfwGetKey(window, a) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(window, b) == GLFW.GLFW_PRESS;
    }

    private static ItemStack stack(CompoundTag tag) {
        return stacks.computeIfAbsent(tag, MachineHud::decodeStack);
    }

    private static ItemStack decodeStack(CompoundTag tag) {
        Identifier name = Identifier.tryParse(tag.getStringOr("id", ""));
        return name == null
                ? ItemStack.EMPTY
                : new ItemStack(
                        net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(name),
                        Math.max(1, tag.getIntOr("count", 0)));
    }

    private static String number(double v) {
        return numbers.computeIfAbsent(v, MachineHud::formatNumber);
    }

    private static String formatNumber(double v) {
        if (v == Math.rint(v)) return String.format(Locale.ROOT, "%,.0f", v);
        return String.format(Locale.ROOT, "%,.1f", v);
    }

    private static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        boolean ctrl = down(mc, GLFW.GLFW_KEY_LEFT_CONTROL, GLFW.GLFW_KEY_RIGHT_CONTROL);
        boolean alt = down(mc, GLFW.GLFW_KEY_LEFT_ALT, GLFW.GLFW_KEY_RIGHT_ALT);
        boolean ctrlPress = ctrl && !ctrlHeld, altPress = alt && !altHeld;
        ctrlHeld = ctrl;
        altHeld = alt;
        if (mc.level != world) {
            clear();
            world = mc.level;
        }
        if (mc.player == null
                || mc.level == null
                || mc.screen != null
                || mc.options.hideGui
                || mc.player.isSpectator()
                || !ModConfig.machineHudEnabled()
                || !(mc.hitResult instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK) {
            if (target != null) clear();
            if (!ModConfig.machineHudEnabled()) releaseMeshes();
            return;
        }
        BlockEntityBase base = MachineHudData.resolve(mc.level, hit.getBlockPos());
        if (base == null) {
            if (target != null) clear();
            return;
        }
        if (!hit.getBlockPos().equals(target)) {
            clear();
            target = hit.getBlockPos().immutable();
        }
        boolean analyzer = com.denfop.api.machinehud.MachineHudSpecial.analyzer(base, mc.player);
        if (analyzer != analyzerHeld) {
            analyzerHeld = analyzer;
            snapshot = null;
            page = 0;
            serial++;
            nextQuery = 0;
            thermalViews.clear();
        }
        boolean expanded =
                analyzer || down(mc, GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_KEY_RIGHT_SHIFT);
        boolean primitive = MachineHudData.isPrimitive(base);
        long now = System.nanoTime();
        if (expanded || primitive) {
            if (now >= nextQuery) {
                nextQuery = now + 350_000_000L;
                new PacketMachineHudRequest(mc.player, target, serial, false);
            }
            if (expanded && ctrlPress) new PacketMachineHudRequest(mc.player, target, serial, true);
            if (!expanded) page = 0;
        } else {
            page = 0;
            snapshot = null;
            thermalViews.clear();
            nextQuery = 0;
        }
        CompoundTag data =
                (expanded || primitive) && now - received < 1_500_000_000L ? snapshot : null;
        prepareCache(mc, data);
        ItemStack icon;
        if (data != null) icon = stack(data.getCompoundOrEmpty("icon"));
        else {
            Object state = base.getBlockState();
            if (iconBase != base || iconState != state || now >= iconUntil || compactIcon == null) {
                iconBase = base;
                iconState = state;
                iconUntil = now + 350_000_000L;
                compactIcon = MachineHudData.icon(base);
            }
            icon = compactIcon;
        }
        if (namedIcon != icon || cachedName == null) {
            namedIcon = icon;
            cachedName =
                    icon.isEmpty()
                            ? base.getBlockState().getBlock().getName().getString()
                            : icon.getHoverName().getString();
        }
        String name = cachedName;
        int sw = mc.getWindow().getGuiScaledWidth(), sh = mc.getWindow().getGuiScaledHeight();
        if (sw < 160 || sh < 100) return;
        int w = Math.min(232, sw - 16);
        if (!expanded) w = Math.min(w, Math.max(144, textWidth(mc, name) + 35));

        int x = sw / 2 + 24;
        if (x + w > sw - 8) x = Math.max(8, (sw - w) / 2);
        int y = x > sw / 2 ? Math.max(8, sh / 2 - 48) : 10;

        final int bottom = sh - 64;
        int maxHeight = bottom - y;
        if (expanded && maxHeight < 90) {
            y = 8;
            maxHeight = bottom - y;
        }
        int room = Math.max(0, maxHeight - 53);
        List<List<Row>> pages = expanded ? layout(mc, data, w, room, analyzer) : EMPTY_PAGES;
        if (altPress && expanded) page = (page + 1) % pages.size();
        page = Math.min(page, pages.size() - 1);
        List<Row> visible = pages.get(page);
        int h = expanded ? 43 : primitive ? 54 : 34;
        if (expanded) {
            for (Row r : visible) h += r.height();
            if (pages.size() > 1) h += 10;
        }
        if (h > bottom - 4) return;
        y = Math.max(4, Math.min(y, bottom - h));

        renderGeometry(g, x, y, w, h, expanded, primitive, visible, data, now);
        slotCounts.clear();
        g.item(icon, x + 7, y + 5);
        draw(g, mc, name, x + 27, y + 7, w - (expanded ? 62 : 32), WHITE);
        if (!expanded) {
            draw(g, mc, tr("iu.hud.shift"), x + 27, y + 19, w - 32, MUTED);
            if (primitive) {
                if (data == null) draw(g, mc, tr("iu.hud.loading"), x + 9, y + 34, w - 18, MUTED);
                else if (data.getBooleanOr("private", false))
                    draw(g, mc, tr("iu.hud.private"), x + 9, y + 34, w - 18, MUTED);
                else if (data.contains("primitive_progress"))
                    drawBar(
                            g,
                            mc,
                            data.getCompoundOrEmpty("primitive_progress"),
                            x + 9,
                            y + 32,
                            w - 18,
                            now);
            }
            return;
        }
        if (bookIcon == null) bookIcon = ItemStackHelper.fromData(IUItem.book);
        ItemStack book = bookIcon;
        g.item(book, x + w - 25, y + 4);
        g.text(mc.font, "?", x + w - 9, y + 3, CYAN, true);
        draw(g, mc, tr("iu.hud.ctrl"), x + 8, y + 24, w - 16, CYAN);

        int yy = y + 40;
        for (Row row : visible) {
            if (row.pipe != null) {
                drawPipeLine(g, mc, row.pipe, x + 9, yy, w - 18);
            } else if (row.bar != null) {
                drawBar(g, mc, row.bar, x + 9, yy, w - 18, now);
            } else if (row.recipe != null) {
                drawRecipe(g, mc, row.recipe, x + 8, yy, w - 16);
            } else if (row.items != null) {
                if (row.text != null) draw(g, mc, row.text, x + 9, yy, w - 18, MUTED);
                int iy = yy + (row.text != null ? 10 : 0);
                for (int i = 0; i < row.items.size(); i++)
                    drawSlot(g, mc, row.items.get(i), x + 8 + i * SLOT, iy);
            } else draw(g, mc, row.text, x + 9, yy, w - 18, MUTED);
            yy += row.height();
        }
        if (pages.size() > 1)
            draw(
                    g,
                    mc,
                    tr("iu.hud.page") + " " + (page + 1) + "/" + pages.size(),
                    x + 9,
                    y + h - 11,
                    w - 18,
                    CYAN);

        drawSlotCounts(g, mc);
    }

    private static List<List<Row>> layout(
            Minecraft mc, CompoundTag data, int w, int room, boolean analyzer) {
        if (cachedPages != null
                && cachedWidth == w
                && cachedRoom == room
                && cachedAnalyzer == analyzer) return cachedPages;
        List<Row> rows = new ArrayList<>();
        {
            if (data == null) rows.add(new Row(tr("iu.hud.loading"), null, null));
            else if (data.getBooleanOr("private", false))
                rows.add(new Row(tr("iu.hud.private"), null, null));
            else {
                if (!data.getBooleanOr("biological", false))
                    rows.add(
                            new Row(
                                    tr(
                                            data.getBooleanOr("transport", false)
                                                    ? "iu.hud.flow"
                                                    : data.getBooleanOr("active", false)
                                                            ? "iu.hud.active"
                                                            : "iu.hud.idle"),
                                    null,
                                    null));
                if (!data.getBooleanOr("biological", false)
                        || data.getBooleanOr("analyzer", false) == analyzer)
                    addSpecialRows(rows, mc, data.getListOrEmpty("special_rows"), w);
                ListTag bars = data.getListOrEmpty("bars");
                for (int i = 0; i < bars.size(); i++)
                    rows.add(new Row(null, bars.getCompoundOrEmpty(i), null));
                if (data.contains("pipe_sides")) addPipeRows(rows, mc, data, w);
                else addRecipes(rows, data.getListOrEmpty("recipes"), w);
                if (!data.contains("pipe_sides") && data.getBooleanOr("inventory", false)) {
                    ListTag list = data.getListOrEmpty("items");
                    if (list.isEmpty()) rows.add(new Row(tr("iu.hud.empty_inventory"), null, null));
                    else addItems(rows, list, "iu.hud.inventory", w);
                    if (data.getBooleanOr("truncated", false))
                        rows.add(new Row(tr("iu.hud.more"), null, null));
                }
            }
        }
        List<List<Row>> pages = new ArrayList<>();
        List<Row> part = new ArrayList<>();
        int used = 0;
        for (Row row : rows) {
            if (used + row.height() > room && !part.isEmpty()) {
                pages.add(part);
                part = new ArrayList<>();
                used = 0;
            }
            part.add(row);
            used += row.height();
        }
        if (!part.isEmpty() || pages.isEmpty()) pages.add(part);
        cachedWidth = w;
        cachedRoom = room;
        cachedAnalyzer = analyzer;
        cachedPages = pages;
        return pages;
    }

    private record PipeLine(String label, String value, int color) {}

    private static void addSpecialRows(List<Row> rows, Minecraft mc, ListTag list, int width) {
        for (int i = 0; i < Math.min(100, list.size()); i++) {
            CompoundTag row = list.getCompoundOrEmpty(i);
            if (row.getBooleanOr("meter", false)) rows.add(new Row(null, row, null));
            else {
                String value = row.getStringOr("text", "");
                if (row.getBooleanOr("translated", false)) value = tr(value);
                addPipeLine(
                        rows,
                        mc,
                        tr(row.getStringOr("label", "")),
                        value,
                        row.getIntOr("color", 0),
                        width);
            }
        }
    }

    private static void addPipeRows(List<Row> rows, Minecraft mc, CompoundTag data, int width) {
        String mode = data.getStringOr("pipe_mode", "");
        addPipeLine(rows, mc, tr("iu.hud.pipe_mode"), tr("iu.hud.pipe_" + mode), CYAN, width);
        if (!data.getBooleanOr("pipe_work", false))
            addPipeLine(
                    rows, mc, tr("iu.hud.pipe_mode"), tr("iu.hud.pipe_paused"), 0xFFFFB76B, width);
        ListTag sides = data.getListOrEmpty("pipe_sides");
        for (int i = 0; i < Math.min(6, sides.size()); i++) {
            CompoundTag side = sides.getCompoundOrEmpty(i);
            String name = tr("iu.hud.pipe_side_" + side.getStringOr("direction", ""));
            String state =
                    tr(
                            side.getBooleanOr("blocked", false)
                                    ? "iu.hud.pipe_blocked"
                                    : side.getBooleanOr("connected", false)
                                            ? "iu.hud.pipe_connected"
                                            : "iu.hud.pipe_free");
            int color =
                    side.getBooleanOr("blocked", false)
                            ? 0xFFFF7777
                            : side.getBooleanOr("connected", false) ? 0xFF75D9AF : MUTED;
            ListTag black = side.getListOrEmpty("black"), white = side.getListOrEmpty("white");
            addPipeLine(rows, mc, name, state, color, width);
            if (!"transit".equals(mode)) {
                if (black.isEmpty() && white.isEmpty()) {
                    addPipeLine(rows, mc, name, tr("iu.hud.pipe_no_filter"), MUTED, width);
                } else {
                    String shortSide = tr("iu.hud.pipe_short_" + side.getStringOr("direction", ""));
                    addFilterRows(
                            rows,
                            mc,
                            shortSide,
                            black,
                            "iu.hud.pipe_black",
                            false,
                            0xFFFF8A8A,
                            width);
                    addFilterRows(
                            rows,
                            mc,
                            shortSide,
                            white,
                            "iu.hud.pipe_white",
                            !black.isEmpty(),
                            black.isEmpty() ? 0xFF7BE3B5 : MUTED,
                            width);
                }
            }
        }
    }

    private static void addFilterRows(
            List<Row> rows,
            Minecraft mc,
            String side,
            ListTag list,
            String key,
            boolean ignored,
            int color,
            int width) {
        if (list.isEmpty()) return;
        String label = side + " · " + tr(key);

        StringJoiner names = new StringJoiner(", ");
        if (ignored) names.add(tr("iu.hud.pipe_white_ignored"));
        for (int i = 0; i < Math.min(9, list.size()); i++) names.add(tr(list.getStringOr(i, "")));
        addPipeLine(rows, mc, label, names.toString(), color, width);
    }

    private static int pipeLabelWidth(Minecraft mc, String label, int width) {
        return Math.min(
                Math.max(30, Math.min(width - 35, width * 3 / 5)), textWidth(mc, label) + 2);
    }

    private static void addPipeLine(
            List<Row> rows, Minecraft mc, String label, String value, int color, int width) {
        int inner = width - 18;
        int room = Math.max(8, inner - pipeLabelWidth(mc, label, inner) - 5);
        String rest = value;
        do {
            String part = mc.font.plainSubstrByWidth(rest, room);
            if (part.isEmpty() && !rest.isEmpty())
                part = rest.substring(0, Character.charCount(rest.codePointAt(0)));

            if (part.length() < rest.length()) {
                int cut = part.lastIndexOf(' ');
                if (cut > 0) part = part.substring(0, cut);
            }
            rows.add(new Row(null, null, null, null, new PipeLine(label, part, color)));
            rest = rest.substring(part.length()).stripLeading();
        } while (!rest.isEmpty());
    }

    private static void drawPipeLine(
            GuiGraphicsExtractor g, Minecraft mc, PipeLine line, int x, int y, int width) {
        int labelWidth = pipeLabelWidth(mc, line.label(), width);
        draw(g, mc, line.label(), x, y, labelWidth, line.color());
        draw(g, mc, line.value(), x + labelWidth + 5, y, width - labelWidth - 5, WHITE);
    }

    private static void addItems(List<Row> rows, ListTag list, String key, int width) {
        int per = Math.max(1, (width - 16) / SLOT);
        for (int i = 0; i < list.size(); i += per) {
            List<CompoundTag> items = new ArrayList<>();
            for (int j = i; j < Math.min(list.size(), i + per); j++)
                items.add(list.getCompoundOrEmpty(j));
            rows.add(new Row(i == 0 ? tr(key) : null, null, items));
        }
    }

    private static final int SLOT = 36, ARROW = 18;

    private record RecipeLine(
            List<CompoundTag> inputs,
            List<CompoundTag> outputs,
            int inCapacity,
            int slot,
            int segment,
            int segments) {}

    private record Row(
            String text,
            CompoundTag bar,
            List<CompoundTag> items,
            RecipeLine recipe,
            PipeLine pipe) {
        Row(String text, CompoundTag bar, List<CompoundTag> items, RecipeLine recipe) {
            this(text, bar, items, recipe, null);
        }

        Row(String text, CompoundTag bar, List<CompoundTag> items) {
            this(text, bar, items, null, null);
        }

        int height() {
            return recipe != null
                    ? 32
                    : bar != null ? 20 : items != null ? (text != null ? 32 : 22) : 12;
        }
    }

    private static void addRecipes(List<Row> rows, ListTag recipes, int width) {
        if (recipes.isEmpty()) return;
        int cells = Math.max(2, (width - 16 - ARROW) / SLOT);
        for (int r = 0; r < recipes.size(); r++) {
            CompoundTag entry = recipes.getCompoundOrEmpty(r);
            ListTag in = entry.getListOrEmpty("in"), out = entry.getListOrEmpty("out");
            if (in.isEmpty() && out.isEmpty()) continue;
            int ni = Math.max(1, in.size()), no = Math.max(1, out.size());
            int left = Math.max(1, Math.min(cells - 1, ni));
            if (ni + no > cells)
                left =
                        Math.max(
                                1,
                                Math.min(
                                        cells - 1,
                                        (int) Math.round(cells * (double) ni / (ni + no))));
            int right = cells - left;
            int segments =
                    Math.max(
                            1,
                            Math.max(
                                    (in.size() + left - 1) / left,
                                    (out.size() + right - 1) / right));
            for (int k = 0; k < segments; k++) {
                List<CompoundTag> a = new ArrayList<>(), b = new ArrayList<>();
                for (int i = k * left; i < Math.min(in.size(), (k + 1) * left); i++)
                    a.add(in.getCompoundOrEmpty(i));
                for (int i = k * right; i < Math.min(out.size(), (k + 1) * right); i++)
                    b.add(out.getCompoundOrEmpty(i));
                rows.add(
                        new Row(
                                null,
                                null,
                                null,
                                new RecipeLine(
                                        a, b, left, entry.getIntOr("slot", 0), k + 1, segments)));
            }
        }
    }

    private static void drawRecipe(
            GuiGraphicsExtractor g, Minecraft mc, RecipeLine line, int x, int y, int w) {
        String index = line.slot() > 0 ? "#" + line.slot() : "";
        if (line.segments() > 1)
            index += (index.isEmpty() ? "" : "  ") + line.segment() + "/" + line.segments();
        int iy = y + 11, ax = x + line.inCapacity() * SLOT;
        draw(
                g,
                mc,
                (index.isEmpty() ? "" : index + " · ") + tr("iu.hud.inputs"),
                x + 2,
                y,
                Math.max(1, ax - x - 4),
                MUTED);
        draw(
                g,
                mc,
                tr("iu.hud.outputs"),
                ax + ARROW + 2,
                y,
                Math.max(1, x + w - ax - ARROW - 4),
                MUTED);
        for (int i = 0; i < line.inputs().size(); i++)
            drawSlot(g, mc, line.inputs().get(i), x + i * SLOT, iy);
        if (line.inputs().isEmpty()) draw(g, mc, "—", x + 4, iy + 6, SLOT - 8, MUTED);
        for (int i = 0; i < line.outputs().size(); i++)
            drawSlot(g, mc, line.outputs().get(i), ax + ARROW + i * SLOT, iy);
        if (line.outputs().isEmpty()) draw(g, mc, "—", ax + ARROW + 3, iy + 6, SLOT - 8, MUTED);
    }

    private static void drawSlot(
            GuiGraphicsExtractor g, Minecraft mc, CompoundTag item, int x, int y) {
        g.item(stack(item), x + 1, y + 2);
        String count =
                counts.computeIfAbsent(
                        item, key -> Integer.toString(Math.max(1, key.getIntOr("count", 0))));
        slotCounts.add(new SlotCount(count, x + SLOT - 4, y + 10));
    }

    private static void drawSlotCounts(GuiGraphicsExtractor g, Minecraft mc) {
        if (slotCounts.isEmpty()) return;
        g.nextStratum();
        try {
            for (SlotCount slot : slotCounts) {
                int textWidth = textWidth(mc, slot.count());
                g.pose().pushMatrix();
                try {
                    g.pose().translate(slot.x(), slot.y());
                    float scale = Math.min(1f, 14f / Math.max(1, textWidth));
                    g.pose().scale(scale, scale);
                    g.text(mc.font, slot.count(), -textWidth, 0, WHITE, true);
                } finally {
                    g.pose().popMatrix();
                }
            }
            g.nextStratum();
        } finally {
            slotCounts.clear();
        }
    }

    private record EnergySkin(int color, int pattern, String symbol) {}

    private static final Map<String, EnergySkin> SKINS =
            Map.of(
                    "EF", new EnergySkin(0xFF47A8FF, 0, "EF"),
                    "SOLARIUM", new EnergySkin(0xFFFFD65C, 1, "SE"),
                    "NIGHT", new EnergySkin(0xFF948BFF, 2, "NE"),
                    "QUANTUM", new EnergySkin(0xFFCB68FF, 3, "QE"),
                    "EXPERIENCE", new EnergySkin(0xFF8BEB56, 4, "EXP"),
                    "POSITRONS", new EnergySkin(0xFFFF83CA, 5, "e+"),
                    "RADIATION", new EnergySkin(0xFFC9F560, 6, "RAD"),
                    "STEAM", new EnergySkin(0xFFCFEDF4, 7, "STEAM"),
                    "BIOFUEL", new EnergySkin(0xFF4CDC9D, 8, "BIO"),
                    "AMPERE", new EnergySkin(0xFFFF925A, 9, "A"));

    private static EnergySkin skin(String type) {
        return SKINS.get(type);
    }

    private static final Map<Integer, ThermalView> thermalViews = new HashMap<>();
    private static final int COLD = 0xFF45B9FF, HOT = 0xFFFF4545;
    private static final long THERMAL_BLEND = 250_000_000L, TREND_HOLD = 1_000_000_000L;

    private record ThermalView(
            String kind,
            double from,
            double target,
            double capacity,
            long start,
            int trend,
            long changed,
            int fromColor,
            int targetColor) {
        double progress(long now) {
            return clamp((now - start) / (double) THERMAL_BLEND);
        }

        double ratio(long now) {
            return from + (target - from) * progress(now);
        }

        int color(long now) {
            return mix(fromColor, targetColor, progress(now));
        }
    }

    private static double clamp(double n) {
        return Math.max(0.0, Math.min(1.0, n));
    }

    private static int mix(int a, int b, double t) {
        t = clamp(t);
        int r = (int) Math.round(((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * t);
        int g = (int) Math.round(((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * t);
        int bl = (int) Math.round((a & 255) + ((b & 255) - (a & 255)) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    private static int thermalColor(String kind, double ratio, int trend) {
        if ("cold_reserve".equals(kind)) return mix(0xFF356FAD, 0xFF69E6FF, ratio);
        if (trend > 0) return mix(0xFFE58A63, HOT, ratio);
        if (trend < 0) return mix(0xFF69E6FF, COLD, ratio);
        return mix(COLD, HOT, ratio);
    }

    private static void updateThermals(CompoundTag tag, long now) {
        Map<Integer, ThermalView> updated = new HashMap<>();
        ListTag list = tag.getListOrEmpty("bars");
        for (int i = 0; i < list.size(); i++) {
            CompoundTag b = list.getCompoundOrEmpty(i);
            String kind = b.getStringOr("thermal", "");
            if (kind.isEmpty()) continue;
            double value = b.getDoubleOr("value", 0.0D), max = b.getDoubleOr("max", 0.0D);
            if (!Double.isFinite(value) || !Double.isFinite(max) || max <= 0) continue;
            int id = b.getIntOr("thermal_slot", 0);
            double ratio = clamp(value / max);
            ThermalView previous = thermalViews.get(id);
            if (previous == null
                    || !kind.equals(previous.kind())
                    || Double.compare(max, previous.capacity()) != 0) {
                int color = thermalColor(kind, ratio, 0);
                updated.put(
                        id, new ThermalView(kind, ratio, ratio, max, now, 0, now, color, color));
                continue;
            }
            double delta = ratio - previous.target();
            int trend = previous.trend();
            long changed = previous.changed();
            if (Math.abs(delta) > 1e-7) {
                trend = delta > 0 ? 1 : -1;
                changed = now;
            } else if (now - changed >= TREND_HOLD) trend = 0;
            updated.put(
                    id,
                    new ThermalView(
                            kind,
                            previous.ratio(now),
                            ratio,
                            max,
                            now,
                            trend,
                            changed,
                            previous.color(now),
                            thermalColor(kind, ratio, trend)));
        }
        thermalViews.clear();
        thermalViews.putAll(updated);
    }

    private static void drawThermal(
            GuiGraphicsExtractor g, Minecraft mc, CompoundTag b, int x, int y, int w, long now) {
        String kind = b.getStringOr("thermal", "");
        boolean cold = "cold_reserve".equals(kind);
        double capacity = b.getDoubleOr("max", 0.0D), value = b.getDoubleOr("value", 0.0D);
        double actual = capacity > 0 ? clamp(value / capacity) : 0;
        ThermalView view = thermalViews.get(b.getIntOr("thermal_slot", 0));
        int trend = view == null ? 0 : view.trend();
        int color = view == null ? thermalColor(kind, actual, 0) : view.color(now);
        int accent = cold ? COLD : trend > 0 ? HOT : trend < 0 ? COLD : color;
        String amount = amounts.computeIfAbsent(b, key -> number(100 * actual) + "%");
        int n = textWidth(mc, amount);
        g.text(mc.font, amount, x + w - n, y + 1, WHITE, false);
        draw(
                g,
                mc,
                tr(b.getStringOr("key", "")),
                x + 17,
                y + 1,
                Math.max(0, w - 17 - n - 5),
                accent);
    }

    private static void thermalGeometry(HudMesh g, CompoundTag b, int x, int y, int w, long now) {
        String kind = b.getStringOr("thermal", "");
        boolean cold = "cold_reserve".equals(kind);
        double capacity = b.getDoubleOr("max", 0.0D), value = b.getDoubleOr("value", 0.0D);
        double actual = capacity > 0 ? clamp(value / capacity) : 0;
        ThermalView view = thermalViews.get(b.getIntOr("thermal_slot", 0));
        double ratio = view == null ? actual : view.ratio(now);
        int trend = view == null ? 0 : view.trend();
        int color = view == null ? thermalColor(kind, actual, 0) : view.color(now);
        int accent = cold ? COLD : trend > 0 ? HOT : trend < 0 ? COLD : color;

        if (cold) {
            g.fill(x + 3, y + 1, x + 4, y + 9, accent);
            g.fill(x, y + 4, x + 7, y + 5, accent);
            for (int i = 0; i < 3; i++) {
                g.fill(x + i, y + 1 + i, x + i + 1, y + 2 + i, accent);
                g.fill(x + 6 - i, y + 1 + i, x + 7 - i, y + 2 + i, accent);
                g.fill(x + i, y + 7 - i, x + i + 1, y + 8 - i, accent);
                g.fill(x + 6 - i, y + 7 - i, x + 7 - i, y + 8 - i, accent);
            }
        } else {
            g.fill(x + 2, y + 1, x + 5, y + 6, 0xFF90AEBE);
            g.fill(x + 3, y + 2, x + 4, y + 7, accent);
            g.fill(x + 1, y + 6, x + 6, y + 9, accent);
        }
        if (trend != 0) {
            int ax = x + 10;
            g.fill(ax + 2, y + 2, ax + 3, y + 8, accent);
            int ay = trend > 0 ? y + 1 : y + 8;
            for (int i = 0; i < 3; i++) {
                int yy = ay + (trend > 0 ? i : -i);
                g.fill(ax + 2 - i, yy, ax + 3 + i, yy + 1, accent);
            }
        }

        int by = y + 11, end = x + (int) Math.round(w * ratio);
        g.fill(x, by, x + w, by + 5, 0xA0203B50);
        if (end > x) {
            g.fill(x, by, end, by + 5, color);
            g.fill(x, by, end, by + 1, 0x80FFFFFF);

            if (trend != 0) {
                int phase = (int) ((now / 100_000_000L) % 12);
                for (int i = 0; i < end - x; i += 12) {
                    int offset = trend > 0 ? phase : 11 - phase;
                    int px = x + i + offset;
                    if (px < end) g.fill(px, by + 1, px + 1, by + 4, 0x90FFFFFF);
                }
            }
        }
        for (int i = 1; i < 4; i++) {
            int px = x + w * i / 4;
            g.fill(px, by + 3, px + 1, by + 5, 0x90204050);
        }
        g.fill(x, by + 4, x + w, by + 5, 0x80397B98);
    }

    private static void drawFlow(
            GuiGraphicsExtractor g, Minecraft mc, CompoundTag b, int x, int y, int w, long now) {
        EnergySkin skin = skin(b.getStringOr("energy", ""));
        int color = skin == null ? 0xFF000000 | b.getIntOr("color", 0) : skin.color();
        String label = skin == null ? tr(b.getStringOr("key", "")) : skin.symbol();
        double value = b.getDoubleOr("value", 0.0D);
        String amount =
                amounts.computeIfAbsent(
                        b,
                        key -> {
                            String formatted =
                                    value == 0
                                            ? "0"
                                            : value < 0.001
                                                    ? String.format(Locale.ROOT, "%.2e", value)
                                                    : String.format(Locale.ROOT, "%,.3f", value)
                                                            .replaceAll("0+$", "")
                                                            .replaceAll("[.]$", "");
                            String unit = key.getStringOr("unit", "");
                            return unit.isEmpty() ? formatted : formatted + " " + unit;
                        });
        int left = x;
        if (skin != null) left += 16;
        int budget = Math.max(1, w - (left - x) - 35);
        float scale = Math.min(1f, budget / (float) Math.max(1, textWidth(mc, amount)));
        int n = (int) Math.ceil(textWidth(mc, amount) * scale);
        g.pose().pushMatrix();
        try {
            g.pose().translate(x + w, y + 1);
            g.pose().scale(scale, scale);
            g.text(mc.font, amount, -textWidth(mc, amount), 0, WHITE, false);
        } finally {
            g.pose().popMatrix();
        }
        draw(g, mc, label, left, y + 1, Math.max(0, x + w - n - left - 5), color);
    }

    private static void flowGeometry(HudMesh g, CompoundTag b, int x, int y, int w, long now) {
        EnergySkin skin = skin(b.getStringOr("energy", ""));
        int color = skin == null ? 0xFF000000 | b.getIntOr("color", 0) : skin.color();
        double value = b.getDoubleOr("value", 0.0D);
        if (skin != null) energySymbol(g, x, y + 1, skin);

        int by = y + 11;
        g.fill(x, by, x + w, by + 5, 0xA0203B50);
        if (value > 0) {
            g.fill(x, by + 2, x + w, by + 3, color);
            int phase = (int) ((now / 70_000_000L) % 16);
            for (int i = phase - 16; i < w; i += 16) {
                int l = Math.max(0, i), r = Math.min(w, i + 5);
                if (l < r) g.fill(x + l, by + 1, x + r, by + 4, color);
            }
        }
    }

    private static void drawBar(
            GuiGraphicsExtractor g, Minecraft mc, CompoundTag b, int x, int y, int w, long now) {
        if (b.getBooleanOr("flow", false)) {
            drawFlow(g, mc, b, x, y, w, now);
            return;
        }
        if (!b.getStringOr("thermal", "").isEmpty()) {
            drawThermal(g, mc, b, x, y, w, now);
            return;
        }
        String key = b.getStringOr("key", ""), unit = b.getStringOr("unit", "");
        double value = b.getDoubleOr("value", 0.0D), max = b.getDoubleOr("max", 0.0D);
        EnergySkin skin = skin(b.getStringOr("energy", ""));
        int color = skin != null ? skin.color() : 0xFF000000 | b.getIntOr("color", 0);
        int left = x;
        String title = skin != null ? skin.symbol() : key.isEmpty() ? unit : tr(key);
        if (skin != null) left += 16;
        String amount =
                amounts.computeIfAbsent(
                        b,
                        sample -> {
                            String valueString =
                                    sample.getBooleanOr("meter", false) && Double.isFinite(value)
                                            ? java.math.BigDecimal.valueOf(value)
                                                    .setScale(2, java.math.RoundingMode.HALF_UP)
                                                    .stripTrailingZeros()
                                                    .toPlainString()
                                            : number(value);
                            return valueString
                                    + (unit.equals("%")
                                            ? "%"
                                            : " / "
                                                    + number(max)
                                                    + (unit.isEmpty() ? "" : " " + unit));
                        });
        int maxNum = Math.max(0, w - (left - x) - Math.min(52, textWidth(mc, title)) - 5);
        String shown = amount;

        if (textWidth(mc, shown) > maxNum && maxNum > 0) {
            float scale = Math.min(1f, maxNum / (float) Math.max(1, textWidth(mc, shown)));
            g.pose().pushMatrix();
            try {
                g.pose().translate(x + w, y + 1);
                g.pose().scale(scale, scale);
                g.text(mc.font, shown, -textWidth(mc, shown), 0, WHITE, false);
            } finally {
                g.pose().popMatrix();
            }
        } else if (maxNum > 0)
            g.text(mc.font, shown, x + w - textWidth(mc, shown), y + 1, WHITE, false);
        draw(g, mc, title, left, y + 1, Math.max(1, Math.min(w - (left - x), 52)), color);
    }

    private static void barGeometry(HudMesh g, CompoundTag b, int x, int y, int w, long now) {
        if (b.getBooleanOr("flow", false)) {
            flowGeometry(g, b, x, y, w, now);
            return;
        }
        if (!b.getStringOr("thermal", "").isEmpty()) {
            thermalGeometry(g, b, x, y, w, now);
            return;
        }
        double value = b.getDoubleOr("value", 0.0D), max = b.getDoubleOr("max", 0.0D);
        EnergySkin skin = skin(b.getStringOr("energy", ""));
        int color = skin != null ? skin.color() : 0xFF000000 | b.getIntOr("color", 0);
        if (skin != null) energySymbol(g, x, y + 1, skin);
        int bx = x, by = y + 11, bw = w, bh = 5;
        double ratio = max > 0 ? Math.max(0, Math.min(1, value / max)) : 0;
        int f = (int) Math.round(bw * ratio);
        g.fill(bx, by, bx + bw, by + bh, 0xA0203B50);
        if (f > 0) {
            int end = bx + f;
            g.fill(bx, by, end, by + bh, color);
            int p = skin == null ? 0 : skin.pattern();
            int period = 8, offset = 7, length = 1, stripe = 0xA0072340;
            switch (p) {
                case 1 -> {
                    period = 5;
                    offset = 0;
                    length = 1;
                    stripe = 0x70FFFFFF;
                }
                case 2 -> {
                    period = 12;
                    offset = 0;
                    length = 3;
                    stripe = 0x66302666;
                }
                case 3 -> {
                    period = 13;
                    offset = (int) ((now / 110_000_000L) % 13);
                    length = 3;
                    stripe = 0x90FFFFFF;
                }
                case 4 -> {
                    period = 7;
                    offset = 5;
                    length = 1;
                    stripe = 0x9034612A;
                }
                case 5 -> {
                    period = 10;
                    offset = 5;
                    length = 1;
                    stripe = 0x70FFFFFF;
                }
                case 6 -> {
                    period = 10;
                    offset = 6;
                    length = 4;
                    stripe = 0x903D4B0D;
                }
                case 7 -> {
                    period = 6;
                    offset = 0;
                    length = 2;
                    stripe = 0x80FFFFFF;
                }
                case 8 -> {
                    period = 9;
                    offset = 0;
                    length = 3;
                    stripe = 0x70327D47;
                }
                case 9 -> {
                    period = 4;
                    offset = 3;
                    length = 1;
                    stripe = 0x903A170A;
                }
                default -> {}
            }

            for (int i = offset - period; i < f; i += period) {
                int l = Math.max(0, i), r = Math.min(f, i + length);
                if (l < r) g.fill(bx + l, by + 1, bx + r, by + bh - 1, stripe);
            }
            g.fill(bx, by, end, by + 1, 0x90FFFFFF);
        }
        g.fill(bx, by + bh - 1, bx + bw, by + bh, 0x80397B98);
    }

    private static final String[][] ENERGY_GLYPHS = {
        {"00011000", "00110000", "01100000", "11111100", "00011000", "00110000", "01100000"},
        {"10010010", "01010100", "00111000", "11111110", "00111000", "01010100", "10010010"},
        {"00111100", "01100000", "11000000", "11000000", "11000000", "01100000", "00111100"},
        {"00011000", "00100100", "01000010", "10011001", "01000010", "00100100", "00011000"},
        {"00010000", "00111000", "01111100", "11111110", "01111100", "00111000", "00010000"},
        {"00011000", "00011000", "11111111", "11111111", "00011000", "00011000", "00000000"},
        {"11000011", "01100110", "00011000", "00011000", "01100110", "11000011", "00000000"},
        {"00100100", "01001000", "00100100", "00000000", "01111110", "01000010", "01111110"},
        {"00000110", "00001110", "00011110", "00111100", "01111000", "01100000", "11000000"},
        {"00111000", "01101100", "11000110", "11111110", "11000110", "11000110", "11000110"}
    };

    private static void energySymbol(HudMesh g, int x, int y, EnergySkin skin) {
        String[] pattern = ENERGY_GLYPHS[skin.pattern()];
        for (int row = 0; row < pattern.length; row++) {
            String pixels = pattern[row];
            for (int col = 0; col < pixels.length(); ) {
                if (pixels.charAt(col) != '1') {
                    col++;
                    continue;
                }
                int start = col++;
                while (col < pixels.length() && pixels.charAt(col) == '1') col++;
                g.fill(x + start, y + row, x + col, y + row + 1, skin.color());
            }
        }
    }

    private static void draw(
            GuiGraphicsExtractor g, Minecraft mc, String text, int x, int y, int w, int color) {
        if (w <= 0) return;
        if (textWidth(mc, text) > w)
            text = mc.font.plainSubstrByWidth(text, Math.max(0, w - textWidth(mc, "…"))) + "…";
        g.text(mc.font, text, x, y, color, false);
    }

    private static void renderGeometry(
            GuiGraphicsExtractor g,
            int x,
            int y,
            int w,
            int h,
            boolean expanded,
            boolean primitive,
            List<Row> visible,
            CompoundTag data,
            long now) {
        if (geometryRows == null
                || geometryX != x
                || geometryY != y
                || geometryWidth != w
                || geometryHeight != h) {
            FRAME.begin();
            panel(FRAME, x, y, w, h);
            FRAME.finish();
        }
        if (geometryRows != visible
                || geometryX != x
                || geometryY != y
                || geometryWidth != w
                || geometryHeight != h
                || geometryExpanded != expanded) {
            STRUCTURE.begin();
            if (expanded) {
                STRUCTURE.fill(x + 7, y + 35, x + w - 7, y + 36, 0x7061D7F0);
                int yy = y + 40;
                for (Row row : visible) {
                    if (row.recipe != null) recipeGeometry(STRUCTURE, row.recipe, x + 8, yy);
                    else if (row.items != null) {
                        int iy = yy + (row.text != null ? 10 : 0);
                        for (int i = 0; i < row.items.size(); i++)
                            slotGeometry(STRUCTURE, x + 8 + i * SLOT, iy);
                    }
                    yy += row.height();
                }
            }
            STRUCTURE.finish();
            geometryRows = visible;
            geometryX = x;
            geometryY = y;
            geometryWidth = w;
            geometryHeight = h;
            geometryExpanded = expanded;
        }
        SCAN.begin();
        int scan = y + 2 + (int) ((now / 50_000_000L) % Math.max(1, h - 4));
        SCAN.fill(x + 2, scan, x + w - 2, scan + 1, 0x1864E2FF);
        SCAN.finish();

        updateGaugeMesh(x, y, w, expanded, primitive, visible, data, now);
        g.nextStratum();
        FRAME.submit(g);
        SCAN.submit(g);
        STRUCTURE.submit(g);
        GAUGES.submit(g);
    }

    private static void trackAnimation(CompoundTag bar) {
        if (bar.getBooleanOr("flow", false)) {
            flowMotion |= bar.getDoubleOr("value", 0.0D) > 0;
        } else if (!bar.getStringOr("thermal", "").isEmpty()) {
            ThermalView view = thermalViews.get(bar.getIntOr("thermal_slot", 0));
            if (view != null) {
                thermalMotion |= view.trend() != 0;
                if (view.from() != view.target() || view.fromColor() != view.targetColor())
                    thermalUntil = Math.max(thermalUntil, view.start() + THERMAL_BLEND);
            }
        } else {
            quantumMotion |=
                    "QUANTUM".equals(bar.getStringOr("energy", ""))
                            && bar.getDoubleOr("value", 0.0D) > 0;
        }
    }

    private static void updateGaugeMesh(
            int x,
            int y,
            int w,
            boolean expanded,
            boolean primitive,
            List<Row> visible,
            CompoundTag data,
            long now) {
        boolean changed =
                gaugeRows != visible
                        || gaugeData != data
                        || gaugeX != x
                        || gaugeY != y
                        || gaugeWidth != w
                        || gaugeExpanded != expanded
                        || gaugePrimitive != primitive;
        CompoundTag progress =
                !expanded
                                && primitive
                                && data != null
                                && !data.getBooleanOr("private", false)
                                && data.contains("primitive_progress")
                        ? data.getCompoundOrEmpty("primitive_progress")
                        : null;
        if (changed) {
            gaugeRows = visible;
            gaugeData = data;
            gaugeX = x;
            gaugeY = y;
            gaugeWidth = w;
            gaugeExpanded = expanded;
            gaugePrimitive = primitive;
            flowMotion = quantumMotion = thermalMotion = false;
            thermalUntil = 0;
            if (expanded) {
                for (Row row : visible) if (row.bar != null) trackAnimation(row.bar);
            } else if (progress != null) trackAnimation(progress);
        }

        long stamp = 0;
        if (flowMotion) stamp = stamp * 17 + (now / 70_000_000L) % 16;
        if (quantumMotion) stamp = stamp * 14 + (now / 110_000_000L) % 13;
        if (thermalMotion) stamp = stamp * 13 + (now / 100_000_000L) % 12;
        if (now < thermalUntil) stamp = now;
        if (!changed && gaugeStamp == stamp) return;
        gaugeStamp = stamp;
        GAUGES.begin();
        if (expanded) {
            int yy = y + 40;
            for (Row row : visible) {
                if (row.bar != null) barGeometry(GAUGES, row.bar, x + 9, yy, w - 18, now);
                yy += row.height();
            }
        } else if (progress != null) barGeometry(GAUGES, progress, x + 9, y + 32, w - 18, now);
        GAUGES.finish();
    }

    private static void slotGeometry(HudMesh g, int x, int y) {
        g.fill(x, y, x + SLOT - 2, y + 20, 0x8034556A);
        g.fill(x, y, x + SLOT - 2, y + 1, 0x8061D7F0);
    }

    private static void recipeGeometry(HudMesh g, RecipeLine line, int x, int y) {
        int iy = y + 11, ax = x + line.inCapacity() * SLOT;
        for (int i = 0; i < line.inputs().size(); i++) slotGeometry(g, x + i * SLOT, iy);
        g.fill(ax + 2, iy + 9, ax + 13, iy + 11, CYAN);
        for (int j = 0; j < 5; j++) {
            g.fill(ax + 9 + j, iy + 5 + j, ax + 10 + j, iy + 6 + j, CYAN);
            g.fill(ax + 9 + j, iy + 14 - j, ax + 10 + j, iy + 15 - j, CYAN);
        }
        for (int i = 0; i < line.outputs().size(); i++) slotGeometry(g, ax + ARROW + i * SLOT, iy);
    }

    private static void panel(HudMesh g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xD0081A2C);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0x5012324B);
        g.fill(x, y, x + w, y + 1, 0xC060DFF3);
        g.fill(x, y + h - 1, x + w, y + h, 0xC060DFF3);
        g.fill(x, y, x + 1, y + h, 0x8054A5BD);
        g.fill(x + w - 1, y, x + w, y + h, 0x8054A5BD);
        g.fill(x, y, x + 10, y + 2, CYAN);
        g.fill(x + w - 10, y, x + w, y + 2, CYAN);
        g.fill(x, y + h - 2, x + 10, y + h, CYAN);
        g.fill(x + w - 10, y + h - 2, x + w, y + h, CYAN);
    }
}
