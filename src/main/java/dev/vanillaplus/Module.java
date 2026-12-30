package dev.vanillaplus;

public enum Module {
    FPS("FPS Counter", "HUD", "Frames per second"), CPS("CPS Counter", "HUD", "Clicks per second"),
    KEYSTROKES("Keystrokes", "HUD", "WASD, mouse buttons and CPS"), COORDS("Coordinates", "HUD", "Your XYZ position"),
    DIRECTION("Direction", "HUD", "Which way you face"), PING("Ping", "HUD", "Server latency"),
    BIOME("Biome", "HUD", "Current biome"), CLOCK("Clock", "HUD", "Real world time"),
    STOPWATCH("Stopwatch", "HUD", "Press K to start or stop"), MEMORY("Memory", "HUD", "Game memory use"),
    WEATHER("Weather", "HUD", "Current weather"), SPEED("Speedometer", "HUD", "Blocks per second"),
    ARMOR("Armor Status", "PvP", "Armor and item durability"), POTIONS("Potion Effects", "PvP", "Effects and timers"),
    SPRINT("Toggle Sprint", "PvP", "Press once to sprint"), SNEAK("Toggle Sneak", "PvP", "Press once to sneak"),
    LOW_HEALTH("Low Health", "Survival", "Warns at 3 hearts"), DURABILITY("Durability Warning", "Survival", "Warns before items break"),
    DEATH("Death Coordinates", "Survival", "Where you last died"),
    ZOOM("Zoom", "Visual", "Hold C to zoom"), FULLBRIGHT("Fullbright", "Visual", "See in the dark");

    public final String title, category, description;

    Module(String title, String category, String description) {
        this.title = title;
        this.category = category;
        this.description = description;
    }

    /** Modules with a position on screen. */
    public boolean isHud() { return this != ZOOM && this != FULLBRIGHT && this != SPRINT && this != SNEAK; }
}
