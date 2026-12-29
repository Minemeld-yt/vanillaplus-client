package dev.vanillaplus;

public enum Module {
    FPS("FPS", "HUD"), CPS("CPS", "HUD"), KEYSTROKES("Keystrokes", "HUD"), COORDS("Coordinates", "HUD"),
    DIRECTION("Direction", "HUD"), PING("Ping", "HUD"), BIOME("Biome", "HUD"), CLOCK("Clock", "HUD"),
    STOPWATCH("Stopwatch", "HUD"), MEMORY("Memory", "HUD"), WEATHER("Weather", "HUD"), SPEED("Speedometer", "HUD"),
    ARMOR("Armor & Durability", "PvP"), POTIONS("Potion Effects", "PvP"), SPRINT("Toggle Sprint", "PvP"),
    SNEAK("Toggle Sneak", "PvP"), LOW_HEALTH("Low Health Warning", "Survival"),
    DURABILITY("Durability Warning", "Survival"), DEATH("Death Coordinates", "Survival"),
    ZOOM("Zoom (hold C)", "Visual"), FULLBRIGHT("Fullbright", "Visual");

    public final String title, category;
    Module(String title, String category) { this.title = title; this.category = category; }

    /** Modules with no position on screen. */
    public boolean isHud() { return this != ZOOM && this != FULLBRIGHT && this != SPRINT && this != SNEAK; }
}
