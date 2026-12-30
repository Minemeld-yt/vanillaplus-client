package dev.vanillaplus;

import dev.vanillaplus.mixin.SimpleOptionAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class VanillaPlus implements ClientModInitializer {
    public static double lastX, lastZ;
    public static String death;
    public static boolean vanillaTitle;
    private static KeyBinding menu, zoom, watch;
    private static long watchStart, watchTotal;
    private static boolean wasDead;
    private static Double oldGamma;
    private static Boolean oldSprint, oldSneak;

    @Override
    public void onInitializeClient() {
        Theme.load();
        Config.read(null);
        var category = KeyBinding.Category.create(Identifier.of("vanillaplus", "main"));
        menu = bind("menu", GLFW.GLFW_KEY_RIGHT_SHIFT, category);
        zoom = bind("zoom", GLFW.GLFW_KEY_C, category);
        watch = bind("stopwatch", GLFW.GLFW_KEY_K, category);
        HudElementRegistry.addLast(Identifier.of("vanillaplus", "hud"), (ctx, tick) -> Hud.render(ctx));
        ClientTickEvents.START_CLIENT_TICK.register(mc -> {
            if (mc.player != null) { lastX = mc.player.getX(); lastZ = mc.player.getZ(); }
        });
        ClientTickEvents.END_CLIENT_TICK.register(VanillaPlus::tick);
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof InventoryScreen || screen instanceof CreativeInventoryScreen)) return;
            ScreenEvents.afterRender(screen).register((current, ctx, mouseX, mouseY, delta) -> {
                var font = client.textRenderer;
                int x = ctx.getScaledWindowWidth() - font.getWidth("VanillaPlus") - 6;
                int y = ctx.getScaledWindowHeight() - 14;
                ctx.drawTextWithShadow(font, "Vanilla", x, y, 0xFFFFFFFF);
                ctx.drawTextWithShadow(font, "Plus", x + font.getWidth("Vanilla"), y, Theme.accent());
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> death = null);
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> { restore(mc); Config.save(null); });
    }

    private static KeyBinding bind(String name, int key, KeyBinding.Category category) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.vanillaplus." + name, InputUtil.Type.KEYSYM, key, category));
    }

    private static void tick(MinecraftClient mc) {
        if (!vanillaTitle && mc.currentScreen != null && mc.currentScreen.getClass() == TitleScreen.class)
            mc.setScreen(new VpTitleScreen());
        while (menu.wasPressed()) mc.setScreen(new MenuScreen(null));
        while (watch.wasPressed()) {
            long now = System.currentTimeMillis();
            if (watchStart == 0) {
                if (watchTotal > 0 && mc.player != null && mc.player.isSneaking()) watchTotal = 0;
                else watchStart = now;
            } else {
                watchTotal += now - watchStart;
                watchStart = 0;
            }
        }
        if (mc.player != null) {
            boolean dead = !mc.player.isAlive();
            if (dead && !wasDead) {
                var pos = mc.player.getBlockPos();
                death = pos.getX() + " " + pos.getY() + " " + pos.getZ();
            }
            wasDead = dead;
        }
        // Vanilla options are only touched while a module is on, then put back.
        if (Config.on(Module.SPRINT)) {
            if (oldSprint == null) oldSprint = mc.options.getSprintToggled().getValue();
            mc.options.getSprintToggled().setValue(true);
        } else if (oldSprint != null) {
            mc.options.getSprintToggled().setValue(oldSprint);
            oldSprint = null;
        }
        if (Config.on(Module.SNEAK)) {
            if (oldSneak == null) oldSneak = mc.options.getSneakToggled().getValue();
            mc.options.getSneakToggled().setValue(true);
        } else if (oldSneak != null) {
            mc.options.getSneakToggled().setValue(oldSneak);
            oldSneak = null;
        }
        if (Config.on(Module.FULLBRIGHT)) {
            if (oldGamma == null) oldGamma = mc.options.getGamma().getValue();
            ((SimpleOptionAccessor) (Object) mc.options.getGamma()).vanillaplus$setValue(16.0);
        } else if (oldGamma != null) {
            mc.options.getGamma().setValue(oldGamma);
            oldGamma = null;
        }
    }

    private static void restore(MinecraftClient mc) {
        if (oldGamma != null) mc.options.getGamma().setValue(oldGamma);
        if (oldSprint != null) mc.options.getSprintToggled().setValue(oldSprint);
        if (oldSneak != null) mc.options.getSneakToggled().setValue(oldSneak);
        mc.options.write();
    }

    public static boolean isZooming() { return Config.on(Module.ZOOM) && zoom.isPressed(); }

    public static String stopwatch() {
        long ms = watchTotal + (watchStart == 0 ? 0 : System.currentTimeMillis() - watchStart);
        return String.format("%02d:%02d.%d", ms / 60000, ms / 1000 % 60, ms / 100 % 10);
    }
}
