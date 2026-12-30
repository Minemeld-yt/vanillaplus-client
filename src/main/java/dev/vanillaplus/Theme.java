package dev.vanillaplus;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.*;
import java.util.*;

/** Color themes for the menu and HUD, saved to ui.json. */
public final class Theme {
    public static final String[] PARTS = {"Background", "Cards", "Accent", "Border", "Text", "Toggle on", "Toggle off"};
    private static final Map<String, int[]> PRESETS = new LinkedHashMap<>();

    private static void add(String name, int bg, int card, int accent, int border, int text, int on, int off) {
        PRESETS.put(name, new int[]{bg, card, accent, border, text, on, off});
    }

    private static void dark(String name, int accent) {
        add(name, 0x101217, 0x1B1E26, accent, 0x2C303B, 0xF2F3F5, accent, 0x3A3F4B);
    }

    static {
        dark("Red", 0xFF3B4E);
        dark("Orange", 0xFF8A2A);
        dark("Gold", 0xF2C230);
        dark("Yellow", 0xF5E642);
        dark("Lime", 0x8FDC2F);
        dark("Green", 0x2ECC71);
        dark("Cyan", 0x22D3EE);
        dark("Blue", 0x4D8DFF);
        dark("Purple", 0xA855F7);
        dark("Pink", 0xFF5FAE);
        dark("Brown", 0xB5794A);
        dark("Silver", 0xAEB6C4);
        add("Black", 0x000000, 0x0E0E10, 0x6B7080, 0x222226, 0xF2F3F5, 0x6B7080, 0x2A2A30);
        add("White", 0xF1F2F5, 0xFFFFFF, 0x3566D0, 0xC9CDD6, 0x151821, 0x3566D0, 0xA8AEBB);
        add("Crystal", 0x0C1C26, 0x132C39, 0x22D3EE, 0xE3B64A, 0xFFFFFF, 0x22D3EE, 0x3C5059);
        add("Stone", 0x2B2B2B, 0x434343, 0x8A8A8A, 0x000000, 0xFFFFFF, 0x55A855, 0x6A6A6A);
    }

    public static final class Data {
        public String theme = "Red";
        public int[] custom;
        public boolean grid = true, snap = true;
    }

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("vanillaplus/ui.json");
    public static Data data = new Data();

    public static List<String> names() { return new ArrayList<>(PRESETS.keySet()); }

    private static int[] colors() {
        if ("Custom".equals(data.theme) && data.custom != null && data.custom.length == PARTS.length) return data.custom;
        return PRESETS.getOrDefault(data.theme, PRESETS.get("Red"));
    }

    public static int part(int i) { return 0xFF000000 | colors()[i]; }
    public static int bg() { return part(0); }
    public static int card() { return part(1); }
    public static int accent() { return part(2); }
    public static int border() { return part(3); }
    public static int text() { return part(4); }
    public static int on() { return part(5); }
    public static int off() { return part(6); }

    /** Selects a theme and recolors the HUD to match. */
    public static void use(String name) {
        data.theme = name;
        for (Module m : Module.values()) paint(Config.get(m));
    }

    public static void paint(Config.State s) {
        s.label = accent() & 0xFFFFFF;
        s.border = accent() & 0xFFFFFF;
        s.pressed = accent() & 0xFFFFFF;
        s.bracket = 0xAAAAAA;
        s.color = 0xFFFFFF;
    }

    /** Changes one part; the result becomes the Custom theme. */
    public static void setPart(int i, int color) {
        int[] copy = colors().clone();
        copy[i] = color;
        data.custom = copy;
        data.theme = "Custom";
    }

    public static void load() {
        try {
            Data d = new Gson().fromJson(Files.readString(FILE), Data.class);
            if (d != null && d.theme != null) data = d;
        } catch (Exception ignored) {
            // first start or damaged file: keep the defaults
        }
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, new Gson().toJson(data));
        } catch (Exception e) {
            System.err.println("VanillaPlus: could not save theme: " + e);
        }
    }

    public static boolean isLight(int c) {
        return (c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255) > 1500;
    }

    public static int textOn(int c) { return isLight(c) ? 0xFF111111 : 0xFFFFFFFF; }
}
