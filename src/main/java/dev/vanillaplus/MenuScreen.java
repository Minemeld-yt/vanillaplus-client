package dev.vanillaplus;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import java.util.*;

/** Mods, themes and profiles. The HUD editor tab opens EditScreen. */
public class MenuScreen extends UiScreen {
    private static final String[] CATEGORIES = {"All", "HUD", "PvP", "Survival", "Visual"};
    private final Screen parent;
    private TextFieldWidget search, name;
    private String tab = "Mods", category = "All", status = "", target = "Text";
    private Module selected = Module.KEYSTROKES;
    private int part = 2, scroll, maxScroll, px, py, pw, ph;

    public MenuScreen(Screen parent) {
        super("VanillaPlus");
        this.parent = parent;
    }

    @Override
    protected void init() {
        pw = Math.min(520, width - 8);
        ph = Math.min(290, height - 8);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        search = new TextFieldWidget(textRenderer, px + 216, py + 27, pw - 222, 14, Text.literal("Search"));
        search.setPlaceholder(Text.literal("Search mods..."));
        search.setChangedListener(v -> scroll = 0);
        name = new TextFieldWidget(textRenderer, px + 8, py + 140, 140, 16, Text.literal("Profile name"));
        name.setText("custom");
        addDrawableChild(search);
        addDrawableChild(name);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        begin(mouseX, mouseY);
        search.setVisible(tab.equals("Mods"));
        name.setVisible(tab.equals("Profiles"));
        box(ctx, px, py, pw, ph, Theme.bg(), Theme.border());
        ctx.fill(px + 2, py + 22, px + pw - 2, py + 23, Theme.accent());
        ctx.drawTextWithShadow(textRenderer, "Vanilla", px + 8, py + 8, Theme.text());
        ctx.drawTextWithShadow(textRenderer, "Plus", px + 8 + textRenderer.getWidth("Vanilla"), py + 8, Theme.accent());
        String[] tabs = {"Mods", "HUD Editor", "Themes", "Profiles"};
        int[] widths = {36, 62, 46, 48};
        int x = px + pw - 24;
        button(ctx, "X", x, py + 4, 18, 15, false, this::close);
        for (int i = tabs.length - 1; i >= 0; i--) {
            String t = tabs[i];
            x -= widths[i] + 3;
            button(ctx, t, x, py + 4, widths[i], 15, t.equals(tab), () -> {
                if (t.equals("HUD Editor")) client.setScreen(new EditScreen(this));
                else tab = t;
                setFocused(null);
            });
        }
        if (tab.equals("Themes")) themes(ctx);
        else if (tab.equals("Profiles")) profiles(ctx);
        else mods(ctx);
        super.render(ctx, mouseX, mouseY, delta);
    }

    private void mods(DrawContext ctx) {
        for (int i = 0; i < CATEGORIES.length; i++) {
            String c = CATEGORIES[i];
            button(ctx, c, px + 6 + i * 42, py + 26, 40, 15, c.equals(category), () -> { category = c; scroll = 0; });
        }
        int panel = pw >= 420 ? 156 : 134;
        int x = px + 6, y = py + 46, w = pw - panel - 15, h = ph - 50;
        String query = search.getText().toLowerCase(Locale.ROOT);
        List<Module> found = Arrays.stream(Module.values())
                .filter(m -> category.equals("All") || m.category.equals(category))
                .filter(m -> m.title.toLowerCase(Locale.ROOT).contains(query))
                .toList();
        int cols = w >= 300 ? 2 : 1, cw = (w - (cols - 1) * 4) / cols, rows = Math.max(1, (h + 4) / 34);
        maxScroll = Math.max(0, (found.size() + cols - 1) / cols - rows);
        scroll = Math.min(scroll, maxScroll);
        for (int i = scroll * cols; i < Math.min(found.size(), (scroll + rows) * cols); i++) {
            Module m = found.get(i);
            int cx = x + i % cols * (cw + 4), cy = y + (i / cols - scroll) * 34;
            boolean on = Config.on(m);
            box(ctx, cx, cy, cw, 30, Theme.card(), m == selected ? Theme.accent() : Theme.border());
            ctx.drawItem(new ItemStack(icon(m)), cx + 6, cy + 7);
            ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(m.title, cw - 56), cx + 28, cy + 6, Theme.text());
            ctx.drawText(textRenderer, textRenderer.trimToWidth(m.description, cw - 56), cx + 28, cy + 17,
                    (Theme.text() & 0xFFFFFF) | 0x99000000, false);
            area(cx, cy, cw, 30, () -> selected = m);
            toggle(ctx, cx + cw - 26, cy + 9, on, () -> Config.get(m).enabled = !on);
        }
        options(ctx, px + pw - panel - 6, y, panel, h);
    }

    private void options(DrawContext ctx, int x, int y, int w, int h) {
        Module m = selected;
        Config.State s = Config.get(m);
        box(ctx, x, y, w, h, Theme.card(), Theme.accent());
        int ix = x + 6, iw = w - 12, iy = y + 6;
        ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(m.title, iw - 26), ix, iy + 2, Theme.text());
        toggle(ctx, ix + iw - 22, iy, s.enabled, () -> s.enabled = !s.enabled);
        if (!m.isHud()) return;
        iy += 16;
        slider(ctx, "Scale", ix, iy, iw, 50, 300, Math.round(s.scale * 100), v -> s.scale = v / 100f);
        slider(ctx, "Opacity", ix, iy += 13, iw, 0, 100, s.background, v -> s.background = v);
        iy += 15;
        ctx.drawTextWithShadow(textRenderer, "Rainbow", ix, iy + 2, Theme.text());
        toggle(ctx, ix + iw - 22, iy, s.rainbow, () -> s.rainbow = !s.rainbow);
        List<String> targets = new ArrayList<>(List.of("Text"));
        if (m == Module.KEYSTROKES) targets.addAll(List.of("Border", "Press"));
        else if (m != Module.ARMOR) {
            targets.addAll(List.of("Label", "[ ]"));
            iy += 13;
            ctx.drawTextWithShadow(textRenderer, "Show label", ix, iy + 2, Theme.text());
            toggle(ctx, ix + iw - 22, iy, s.showLabel, () -> s.showLabel = !s.showLabel);
        }
        if (!targets.contains(target)) target = "Text";
        iy += 15;
        int tw = iw / targets.size();
        for (int i = 0; i < targets.size(); i++) {
            String t = targets.get(i);
            button(ctx, t, ix + i * tw, iy, tw - 2, 13, t.equals(target), () -> target = t);
        }
        int color = switch (target) {
            case "Border" -> s.border;
            case "Press" -> s.pressed;
            case "Label" -> s.label;
            case "[ ]" -> s.bracket;
            default -> s.color;
        };
        rgb(ctx, ix, iy + 15, iw, color, c -> {
            switch (target) {
                case "Border" -> s.border = c;
                case "Press" -> s.pressed = c;
                case "Label" -> s.label = c;
                case "[ ]" -> s.bracket = c;
                default -> s.color = c;
            }
        });
        button(ctx, "Reset", ix, y + h - 17, iw, 13, false, () -> Config.reset(m));
    }

    /** Color picker made of three sliders and a preview strip. */
    private void rgb(DrawContext ctx, int x, int y, int w, int color, java.util.function.IntConsumer set) {
        slider(ctx, "Red", x, y, w, 0, 255, color >> 16 & 255, v -> set.accept(color & 0x00FFFF | v << 16));
        slider(ctx, "Green", x, y + 12, w, 0, 255, color >> 8 & 255, v -> set.accept(color & 0xFF00FF | v << 8));
        slider(ctx, "Blue", x, y + 24, w, 0, 255, color & 255, v -> set.accept(color & 0xFFFF00 | v));
        ctx.fill(x, y + 37, x + w, y + 40, 0xFF000000 | color);
    }

    private void themes(DrawContext ctx) {
        List<String> names = Theme.names();
        if (Theme.data.custom != null) names.add("Custom");
        int half = (pw - 18) / 2;
        ctx.drawTextWithShadow(textRenderer, "Themes", px + 8, py + 28, Theme.text());
        for (int i = 0; i < names.size(); i++) {
            String t = names.get(i);
            button(ctx, t, px + 6 + i % 2 * (half / 2), py + 40 + i / 2 * 17, half / 2 - 3, 15,
                    t.equals(Theme.data.theme), () -> Theme.use(t));
        }
        int x = px + 12 + half;
        ctx.drawTextWithShadow(textRenderer, "Customize", x, py + 28, Theme.text());
        for (int i = 0; i < Theme.PARTS.length; i++) {
            int index = i, ry = py + 40 + i * 16;
            button(ctx, Theme.PARTS[i], x, ry, half - 20, 14, part == i, () -> part = index);
            box(ctx, x + half - 16, ry, 14, 14, Theme.part(i), Theme.text());
        }
        rgb(ctx, x, py + 156, half, Theme.part(part) & 0xFFFFFF, c -> Theme.setPart(part, c));
    }

    private void profiles(DrawContext ctx) {
        ctx.drawTextWithShadow(textRenderer, "Presets", px + 8, py + 28, Theme.text());
        int w = (pw - 16) / 5;
        for (int i = 0; i < Config.PRESETS.length; i++) {
            String p = Config.PRESETS[i];
            button(ctx, p, px + 8 + i % 5 * w, py + 40 + i / 5 * 20, w - 3, 17, false, () -> {
                Config.applyPreset(p);
                status = "Applied " + p;
            });
        }
        ctx.drawTextWithShadow(textRenderer, "Your profile", px + 8, py + 128, Theme.text());
        button(ctx, "Save", px + 154, py + 140, 44, 16, false,
                () -> status = Config.save(name.getText()) ? "Saved" : "Save failed");
        button(ctx, "Load", px + 201, py + 140, 44, 16, false,
                () -> status = Config.read(name.getText()) ? "Loaded" : "No such profile");
        button(ctx, "Copy", px + 8, py + 162, 68, 16, false, () -> {
            client.keyboard.setClipboard(Config.export());
            status = "Copied to clipboard";
        });
        button(ctx, "Paste", px + 80, py + 162, 68, 16, false,
                () -> status = Config.load(client.keyboard.getClipboard()) ? "Imported" : "Not a config");
        ctx.drawTextWithShadow(textRenderer, status, px + 8, py + 186, Theme.accent());
    }

    private static Item icon(Module m) {
        return switch (m) {
            case FPS -> Items.REDSTONE_TORCH;
            case CPS -> Items.STONE_SWORD;
            case KEYSTROKES -> Items.OAK_BUTTON;
            case COORDS -> Items.MAP;
            case DIRECTION -> Items.COMPASS;
            case PING -> Items.ENDER_PEARL;
            case BIOME -> Items.GRASS_BLOCK;
            case CLOCK -> Items.CLOCK;
            case STOPWATCH -> Items.REPEATER;
            case MEMORY -> Items.COMPARATOR;
            case WEATHER -> Items.WATER_BUCKET;
            case SPEED -> Items.FEATHER;
            case ARMOR -> Items.DIAMOND_CHESTPLATE;
            case POTIONS -> Items.POTION;
            case SPRINT -> Items.LEATHER_BOOTS;
            case SNEAK -> Items.CHAINMAIL_LEGGINGS;
            case LOW_HEALTH -> Items.GOLDEN_APPLE;
            case DURABILITY -> Items.ANVIL;
            case DEATH -> Items.SKELETON_SKULL;
            case ZOOM -> Items.SPYGLASS;
            case FULLBRIGHT -> Items.GLOWSTONE;
        };
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.signum(vertical)));
        return true;
    }

    @Override
    public void close() { client.setScreen(parent); }

    @Override
    public void removed() {
        Config.save(null);
        Theme.save();
    }
}
