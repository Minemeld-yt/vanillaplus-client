package dev.vanillaplus;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.*;

/** Menu colors and view mode, saved to ui.json. */
public final class Theme {
    public static final String[] NAMES = {"Stone", "Midnight", "Emerald", "Nether", "Amethyst", "Custom"};
    private static final int[][] COLORS = { // background, accent
            {0x2B2B2B, 0x7A7A7A}, {0x101426, 0x3D6FB4}, {0x0F1F17, 0x2E8B50}, {0x240F0F, 0xB0442C}, {0x1B1226, 0x8A55C8}};

    public static final class Data {
        public int theme = 0, customBg = 0x202020, customAccent = 0xC89B2C;
        public boolean list;
    }

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("vanillaplus/ui.json");
    public static Data data = new Data();

    public static void load() {
        try {
            Data d = new Gson().fromJson(Files.readString(FILE), Data.class);
            if (d != null) data = d;
        } catch (Exception ignored) {
            // first start or damaged file: keep the defaults
        }
        data.theme = Math.floorMod(data.theme, NAMES.length);
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, new Gson().toJson(data));
        } catch (Exception e) {
            System.err.println("VanillaPlus: could not save theme: " + e);
        }
    }

    public static int bg() { return 0xF0000000 | (data.theme < COLORS.length ? COLORS[data.theme][0] : data.customBg); }
    public static int accent() { return 0xFF000000 | (data.theme < COLORS.length ? COLORS[data.theme][1] : data.customAccent); }

    /** A lighter or darker shade of the background, for cards and buttons. */
    public static int card() {
        int c = bg(), shift = isLight(c) ? -24 : 24;
        int r = Math.max(0, Math.min(255, (c >> 16 & 255) + shift));
        int g = Math.max(0, Math.min(255, (c >> 8 & 255) + shift));
        int b = Math.max(0, Math.min(255, (c & 255) + shift));
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    public static boolean isLight(int c) {
        return (c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255) > 1500;
    }

    public static int textOn(int c) { return isLight(c) ? 0xFF111111 : 0xFFFFFFFF; }
}
