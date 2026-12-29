package dev.vanillaplus;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import java.util.*;

/** Categories left, modules in the middle, settings or themes in a right panel. */
public class MenuScreen extends UiScreen {
    private static final String[] TABS = {"All", "HUD", "PvP", "Survival", "Visual"};
    private TextFieldWidget search, name, hex, bgHex, accentHex;
    private String tab = "All", profile = "Profile", status = "", target = "Value";
    private Module selected;
    private boolean themes, profiles;
    private int scroll, maxScroll, px, py, pw, ph;

    public MenuScreen() { super("VanillaPlus"); }

    private TextFieldWidget field(int x, int y, int w, String text) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x, y, w, 14, Text.literal(text));
        addDrawableChild(f);
        return f;
    }

    @Override
    protected void init() {
        pw = Math.min(500, width - 8);
        ph = Math.min(270, height - 8);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        search = field(px + 160, py + 5, pw - 236, "Search");
        search.setPlaceholder(Text.literal("Search..."));
        search.setChangedListener(v -> scroll = 0);
        name = field(px + 66, py + 169, 96, "Profile name");
        name.setText("custom");
        hex = field(px + pw - 128, py + ph - 52, 122, "Hex color");
        hex.setMaxLength(6);
        hex.setChangedListener(v -> {
            Integer c = parse(v);
            if (c == null || selected == null) return;
            Config.State s = Config.get(selected);
            switch (target) {
                case "Label" -> s.label = c;
                case "Bracket" -> s.bracket = c;
                case "Border" -> s.border = c;
                case "Pressed" -> s.pressed = c;
                default -> s.color = c;
            }
        });
        bgHex = field(px + pw - 128, py + 138, 122, "Background hex");
        accentHex = field(px + pw - 128, py + 166, 122, "Accent hex");
        bgHex.setText(String.format("%06X", Theme.data.customBg));
        accentHex.setText(String.format("%06X", Theme.data.customAccent));
        bgHex.setChangedListener(v -> custom(parse(v), true));
        accentHex.setChangedListener(v -> custom(parse(v), false));
    }

    private static Integer parse(String v) {
        return v.matches("[0-9a-fA-F]{6}") ? Integer.parseInt(v, 16) : null;
    }

    private void custom(Integer c, boolean background) {
        if (c == null) return;
        if (background) Theme.data.customBg = c;
        else Theme.data.customAccent = c;
        Theme.data.theme = Theme.NAMES.length - 1;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        mx = mouseX;
        my = mouseY;
        hits.clear();
        boolean panel = selected != null || themes;
        name.setVisible(profiles);
        hex.setVisible(selected != null && selected.isHud() && !themes);
        bgHex.setVisible(themes);
        accentHex.setVisible(themes);

        box(ctx, px, py, pw, ph, Theme.bg(), Theme.accent());
        ctx.drawTextWithShadow(textRenderer, "VanillaPlus", px + 6, py + 9, Theme.textOn(Theme.bg()));
        button(ctx, profile + " v", px + 72, py + 4, 84, 16, Theme.card(), () -> profiles = !profiles);
        button(ctx, "Theme", px + pw - 70, py + 4, 46, 16, themes ? Theme.accent() : Theme.card(),
                () -> { themes = !themes; setFocused(null); });
        button(ctx, "X", px + pw - 20, py + 4, 16, 16, Theme.card(), this::close);

        for (int i = 0; i < TABS.length; i++) {
            String t = TABS[i];
            button(ctx, t, px + 4, py + 26 + i * 18, 52, 16, t.equals(tab) ? Theme.accent() : Theme.card(),
                    () -> { tab = t; scroll = 0; });
        }
        button(ctx, Theme.data.list ? "Grid" : "List", px + 4, py + ph - 38, 52, 16, Theme.card(),
                () -> { Theme.data.list = !Theme.data.list; scroll = 0; });
        button(ctx, "Edit HUD", px + 4, py + ph - 20, 52, 16, Theme.accent(), () -> client.setScreen(new EditScreen(this)));
        ctx.drawTextWithShadow(textRenderer, status, px + 62, py + ph - 11, Theme.textOn(Theme.bg()));

        modules(ctx, px + 60, py + 25, pw - 64 - (panel ? 130 : 0), ph - 38);
        if (themes) themePanel(ctx, px + pw - 128, py + 25);
        else if (selected != null) options(ctx, px + pw - 128, py + 25);
        if (profiles) dropdown(ctx, px + 62, py + 21);
        super.render(ctx, mouseX, mouseY, delta);
    }

    private void modules(DrawContext ctx, int x, int y, int w, int h) {
        String query = search.getText().toLowerCase(Locale.ROOT);
        List<Module> found = Arrays.stream(Module.values())
                .filter(m -> tab.equals("All") || m.category.equals(tab))
                .filter(m -> m.title.toLowerCase(Locale.ROOT).contains(query))
                .toList();
        boolean list = Theme.data.list;
        int cols = list ? 1 : Math.max(1, w / 84), ch = list ? 20 : 66;
        int rows = Math.max(1, h / (ch + 3)), cw = (w - (cols - 1) * 3) / cols;
        maxScroll = Math.max(0, (found.size() + cols - 1) / cols - rows);
        scroll = Math.min(scroll, maxScroll);
        for (int i = scroll * cols; i < Math.min(found.size(), (scroll + rows) * cols); i++) {
            Module m = found.get(i);
            int cx = x + i % cols * (cw + 3), cy = y + (i / cols - scroll) * (ch + 3);
            boolean on = Config.on(m);
            box(ctx, cx, cy, cw, ch, Theme.card(), m == selected ? Theme.accent() : on ? 0xFF55CC66 : 0xFF000000);
            int color = Theme.textOn(Theme.card());
            String label = textRenderer.trimToWidth(m.title, list ? cw - 90 : cw - 6);
            if (list) {
                ctx.drawItem(new ItemStack(icon(m)), cx + 2, cy + 2);
                ctx.drawTextWithShadow(textRenderer, label, cx + 22, cy + 6, color);
                button(ctx, "Set", cx + cw - 62, cy + 3, 26, 14, Theme.bg() | 0xFF000000, () -> select(m));
                button(ctx, on ? "ON" : "OFF", cx + cw - 33, cy + 3, 30, 14, on ? 0xFF2E8B50 : 0xFF8B3040,
                        () -> Config.get(m).enabled = !on);
            } else {
                ctx.drawItem(new ItemStack(icon(m)), cx + cw / 2 - 8, cy + 6);
                ctx.drawCenteredTextWithShadow(textRenderer, label, cx + cw / 2, cy + 27, color);
                button(ctx, "Settings", cx + 3, cy + 38, cw - 6, 12, Theme.bg() | 0xFF000000, () -> select(m));
                button(ctx, on ? "ON" : "OFF", cx + 3, cy + 51, cw - 6, 12, on ? 0xFF2E8B50 : 0xFF8B3040,
                        () -> Config.get(m).enabled = !on);
            }
        }
    }

    private void select(Module m) {
        selected = m;
        themes = false;
        target = "Value";
        hex.setText(String.format("%06X", Config.get(m).color & 0xFFFFFF));
    }

    private void row(DrawContext ctx, String label, int x, int y, int i, Runnable action) {
        button(ctx, label, x, y + i * 15, 122, 14, Theme.card(), action);
    }

    private void colorRow(DrawContext ctx, String key, int value, int x, int y, int i) {
        row(ctx, (key.equals(target) ? "> " : "") + key + " #" + String.format("%06X", value & 0xFFFFFF), x, y, i, () -> {
            target = key;
            hex.setText(String.format("%06X", value & 0xFFFFFF));
        });
    }

    private void options(DrawContext ctx, int x, int y) {
        Module m = selected;
        Config.State s = Config.get(m);
        int i = 0;
        row(ctx, m.title + (s.enabled ? ": ON" : ": OFF"), x, y, i++, () -> s.enabled = !s.enabled);
        if (m.isHud()) {
            row(ctx, "Scale " + Math.round(s.scale * 100) + "%", x, y, i++, () -> s.scale = s.scale >= 2f ? 0.5f : s.scale + 0.25f);
            row(ctx, "Background " + s.background + "%", x, y, i++, () -> s.background = (s.background + 20) % 120);
            row(ctx, "Rainbow: " + (s.rainbow ? "ON" : "OFF"), x, y, i++, () -> s.rainbow = !s.rainbow);
            colorRow(ctx, "Value", s.color, x, y, i++);
            if (m == Module.KEYSTROKES) {
                colorRow(ctx, "Border", s.border, x, y, i++);
                colorRow(ctx, "Pressed", s.pressed, x, y, i++);
            } else if (m != Module.ARMOR) {
                row(ctx, "Label: " + (s.showLabel ? "ON" : "OFF"), x, y, i++, () -> s.showLabel = !s.showLabel);
                colorRow(ctx, "Label", s.label, x, y, i++);
                colorRow(ctx, "Bracket", s.bracket, x, y, i++);
            }
            ctx.drawTextWithShadow(textRenderer, "Type hex for " + target, x, py + ph - 63, Theme.textOn(Theme.bg()));
        }
        button(ctx, "Reset", x, py + ph - 34, 60, 14, Theme.card(), () -> Config.reset(m));
        button(ctx, "Close", x + 62, py + ph - 34, 60, 14, Theme.accent(), () -> { selected = null; setFocused(null); });
    }

    private void themePanel(DrawContext ctx, int x, int y) {
        for (int i = 0; i < Theme.NAMES.length; i++) {
            int index = i;
            row(ctx, (Theme.data.theme == i ? "> " : "") + Theme.NAMES[i], x, y, i, () -> Theme.data.theme = index);
        }
        ctx.drawTextWithShadow(textRenderer, "Custom background", x, py + 127, Theme.textOn(Theme.bg()));
        ctx.drawTextWithShadow(textRenderer, "Custom accent", x, py + 155, Theme.textOn(Theme.bg()));
    }

    private void dropdown(DrawContext ctx, int x, int y) {
        hits.clear();
        button(ctx, "Close", px + 72, py + 4, 84, 16, Theme.accent(), () -> profiles = false);
        box(ctx, x, y, 104, 200, Theme.bg() | 0xFF000000, Theme.accent());
        for (int i = 0; i < Config.PRESETS.length; i++) {
            String p = Config.PRESETS[i];
            button(ctx, p, x + 4, y + 4 + i * 14, 96, 13, Theme.card(), () -> {
                Config.applyPreset(p);
                profile = p;
                profiles = false;
                status = "Applied " + p;
            });
        }
        button(ctx, "Save", x + 4, y + 166, 47, 14, Theme.card(),
                () -> status = Config.save(name.getText()) ? "Saved " + name.getText() : "Save failed");
        button(ctx, "Load", x + 53, y + 166, 47, 14, Theme.card(),
                () -> status = Config.read(name.getText()) ? "Loaded " + name.getText() : "No such profile");
        button(ctx, "Copy", x + 4, y + 182, 47, 14, Theme.card(), () -> {
            client.keyboard.setClipboard(Config.export());
            status = "Copied";
        });
        button(ctx, "Paste", x + 53, y + 182, 47, 14, Theme.card(),
                () -> status = Config.load(client.keyboard.getClipboard()) ? "Imported" : "Not a config");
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
    public void removed() {
        Config.save(null);
        Theme.save();
    }
}
