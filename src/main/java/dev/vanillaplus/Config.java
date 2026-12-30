package dev.vanillaplus;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public final class Config {
    public static final class State {
        public boolean enabled;
        public float x, y, scale = 1f; // x and y are fractions of the free screen space
        public int color = 0xFFFFFF, background = 40;
        public boolean rainbow, showLabel = true;
        public int label = 0xFFAA00, bracket = 0xAAAAAA, border = 0xFFD21F, pressed = 0xFFFFFF;
    }

    public static final String[] PRESETS = {"Vanilla", "Lunar-style", "Badlion-style", "PvP", "Crystal PvP",
            "Survival", "SMP", "Minimal", "FPS", "Creator"};
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("vanillaplus");
    private static final Map<Module, State> STATES = new EnumMap<>(Module.class);

    static { applyPreset("Vanilla"); }

    public static State get(Module m) { return STATES.get(m); }
    public static boolean on(Module m) { return get(m).enabled; }

    public static State defaults(Module m) {
        State s = new State();
        Theme.paint(s);
        int i = m.ordinal();
        s.x = i < 12 ? 0f : 1f;
        s.y = (i < 12 ? i : i - 12) * 0.08f;
        if (m == Module.KEYSTROKES) { s.x = 0.5f; s.y = 0.75f; }
        if (m == Module.LOW_HEALTH || m == Module.DURABILITY || m == Module.DEATH) {
            s.x = 0.5f; s.y = m == Module.LOW_HEALTH ? 0.62f : m == Module.DURABILITY ? 0.68f : 0.05f;
        }
        return s;
    }

    public static void reset(Module m) {
        boolean enabled = on(m);
        State s = defaults(m);
        s.enabled = enabled;
        STATES.put(m, s);
    }

    public static void applyPreset(String name) {
        String list = switch (name) {
            case "Lunar-style" -> "FPS CPS KEYSTROKES COORDS PING ARMOR POTIONS SPRINT ZOOM";
            case "Badlion-style" -> "FPS CPS KEYSTROKES PING CLOCK MEMORY ARMOR POTIONS SPRINT ZOOM";
            case "PvP" -> "FPS CPS KEYSTROKES PING ARMOR POTIONS SPRINT LOW_HEALTH ZOOM";
            case "Crystal PvP" -> "FPS CPS PING ARMOR POTIONS SPRINT LOW_HEALTH DURABILITY";
            case "Survival" -> "COORDS DIRECTION BIOME CLOCK WEATHER ARMOR LOW_HEALTH DURABILITY DEATH ZOOM";
            case "SMP" -> "FPS PING COORDS DIRECTION CLOCK ARMOR DURABILITY DEATH ZOOM";
            case "Minimal" -> "FPS COORDS";
            case "FPS" -> "FPS";
            case "Creator" -> "KEYSTROKES CPS ZOOM";
            default -> "";
        };
        Set<String> enabled = Set.of(list.split(" "));
        for (Module m : Module.values()) {
            State s = defaults(m);
            s.enabled = enabled.contains(m.name());
            STATES.put(m, s);
        }
    }

    public static String export() {
        Map<String, State> out = new LinkedHashMap<>();
        STATES.forEach((m, s) -> out.put(m.name(), s));
        return GSON.toJson(out);
    }

    /** Returns false, changing nothing, if the text is not a VanillaPlus config. */
    public static boolean load(String json) {
        try {
            Map<String, State> in = GSON.fromJson(json, new TypeToken<Map<String, State>>() {}.getType());
            if (in == null || Arrays.stream(Module.values()).noneMatch(m -> in.get(m.name()) != null)) return false;
            for (Module m : Module.values()) {
                State s = in.get(m.name());
                if (s == null) continue;
                s.x = clamp(s.x, 0, 1);
                s.y = clamp(s.y, 0, 1);
                s.scale = clamp(s.scale, 0.5f, 3);
                s.background = (int) clamp(s.background, 0, 100);
                STATES.put(m, s);
            }
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static float clamp(float v, float min, float max) {
        return Float.isFinite(v) ? Math.max(min, Math.min(max, v)) : min;
    }

    private static Path file(String preset) {
        if (preset == null) return DIR.resolve("config.json");
        return DIR.resolve("preset-" + preset.replaceAll("[^A-Za-z0-9_-]", "_") + ".json");
    }

    public static boolean save(String preset) {
        try {
            Files.createDirectories(DIR);
            Files.writeString(file(preset), export());
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    public static boolean read(String preset) {
        try {
            return load(Files.readString(file(preset)));
        } catch (IOException e) {
            return false;
        }
    }
}
