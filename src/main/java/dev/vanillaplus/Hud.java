package dev.vanillaplus;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public final class Hud {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
            EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
    private static final Deque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();
    private static boolean leftDown, rightDown;

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden || mc.getDebugHud().shouldShowDebugHud()) return;
        trackClicks(mc.options);
        for (Module m : Module.values())
            if (m.isHud() && Config.on(m)) draw(ctx, m, false);
    }

    private static void trackClicks(GameOptions o) {
        long now = System.currentTimeMillis();
        boolean l = o.attackKey.isPressed(), r = o.useKey.isPressed();
        if (l && !leftDown) LEFT.add(now);
        if (r && !rightDown) RIGHT.add(now);
        leftDown = l;
        rightDown = r;
        while (!LEFT.isEmpty() && now - LEFT.peek() > 1000) LEFT.poll();
        while (!RIGHT.isEmpty() && now - RIGHT.peek() > 1000) RIGHT.poll();
    }

    /** Draws one module and returns its on-screen box {x, y, width, height}, or null if it has nothing to show. */
    public static int[] draw(DrawContext ctx, Module m, boolean preview) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Config.State s = Config.get(m);
        List<ItemStack> items = new ArrayList<>();
        List<String> lines = new ArrayList<>();
        int w, h;
        if (m == Module.ARMOR) {
            for (EquipmentSlot slot : SLOTS) {
                ItemStack stack = mc.player.getEquippedStack(slot);
                if (stack.isEmpty()) continue;
                items.add(stack);
                lines.add(stack.isDamageable() ? String.valueOf(stack.getMaxDamage() - stack.getDamage()) : "x" + stack.getCount());
            }
            if (items.isEmpty() && preview) lines.add(m.title);
            w = 54;
            h = items.isEmpty() ? 13 * lines.size() : 18 * items.size();
        } else if (m == Module.KEYSTROKES) {
            w = 64;
            h = 92;
        } else {
            lines.addAll(text(mc, m));
            if (lines.isEmpty() && preview) lines.add(m.title);
            w = 0;
            for (String line : lines) w = Math.max(w, mc.textRenderer.getWidth(prefix(m, s) + line) + 8);
            h = 13 * lines.size();
        }
        if (h == 0) return null;
        int sw = (int) (w * s.scale), sh = (int) (h * s.scale);
        int x = (int) (s.x * Math.max(0, ctx.getScaledWindowWidth() - sw));
        int y = (int) (s.y * Math.max(0, ctx.getScaledWindowHeight() - sh));
        int color = 0xFF000000 | (s.rainbow
                ? java.awt.Color.HSBtoRGB(System.currentTimeMillis() % 4000 / 4000f, 0.8f, 1f) : s.color);
        int bg = (s.background * 255 / 100) << 24;

        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(x, y);
        ctx.getMatrices().scale(s.scale, s.scale);
        if (m == Module.KEYSTROKES) {
            GameOptions o = mc.options;
            key(ctx, s, o.forwardKey, "W", null, 22, 0, 20, 20, color, bg);
            key(ctx, s, o.leftKey, "A", null, 0, 22, 20, 20, color, bg);
            key(ctx, s, o.backKey, "S", null, 22, 22, 20, 20, color, bg);
            key(ctx, s, o.rightKey, "D", null, 44, 22, 20, 20, color, bg);
            key(ctx, s, o.jumpKey, "", null, 0, 44, 64, 10, color, bg);
            key(ctx, s, o.sneakKey, "SHIFT", null, 0, 56, 64, 10, color, bg);
            key(ctx, s, o.attackKey, "LMB", LEFT.size() + " CPS", 0, 68, 31, 24, color, bg);
            key(ctx, s, o.useKey, "RMB", RIGHT.size() + " CPS", 33, 68, 31, 24, color, bg);
        } else if (!items.isEmpty()) {
            ctx.fill(0, 0, w, h, bg);
            for (int i = 0; i < items.size(); i++) {
                ctx.drawItem(items.get(i), 2, i * 18 + 1);
                ctx.drawTextWithShadow(mc.textRenderer, lines.get(i), 22, i * 18 + 5, color);
            }
        } else {
            ctx.fill(0, 0, w, h, bg);
            for (int i = 0; i < lines.size(); i++) {
                int tx = 4, ty = i * 13 + 3;
                if (!prefix(m, s).isEmpty()) {
                    String name = label(m);
                    ctx.drawTextWithShadow(mc.textRenderer, "[", tx, ty, 0xFF000000 | s.bracket);
                    tx += mc.textRenderer.getWidth("[");
                    ctx.drawTextWithShadow(mc.textRenderer, name, tx, ty, 0xFF000000 | s.label);
                    tx += mc.textRenderer.getWidth(name);
                    ctx.drawTextWithShadow(mc.textRenderer, "] ", tx, ty, 0xFF000000 | s.bracket);
                    tx += mc.textRenderer.getWidth("] ");
                }
                ctx.drawTextWithShadow(mc.textRenderer, lines.get(i), tx, ty, color);
            }
        }
        ctx.getMatrices().popMatrix();
        return new int[]{x, y, sw, sh};
    }

    private static void key(DrawContext ctx, Config.State s, KeyBinding k, String label, String sub,
                            int x, int y, int w, int h, int color, int bg) {
        boolean down = k.isPressed();
        ctx.fill(x, y, x + w, y + h, down ? 0xFF000000 | s.pressed : bg);
        ctx.drawStrokedRectangle(x, y, w, h, 0xFF000000 | s.border);
        int text = down ? Theme.textOn(s.pressed) : color;
        var font = MinecraftClient.getInstance().textRenderer;
        ctx.drawText(font, label, x + (w - font.getWidth(label)) / 2, sub == null ? y + (h - 8) / 2 : y + 3, text, !down);
        if (sub != null)
            ctx.drawText(font, sub, x + (w - font.getWidth(sub)) / 2, y + 14, text, !down);
    }

    private static String label(Module m) {
        return switch (m) {
            case FPS -> "FPS";
            case CPS -> "CPS";
            case COORDS -> "XYZ";
            case DIRECTION -> "Facing";
            case PING -> "Ping";
            case BIOME -> "Biome";
            case CLOCK -> "Time";
            case STOPWATCH -> "Timer";
            case MEMORY -> "Mem";
            case WEATHER -> "Weather";
            case SPEED -> "Speed";
            default -> "";
        };
    }

    private static String prefix(Module m, Config.State s) {
        return s.showLabel && !label(m).isEmpty() ? "[" + label(m) + "] " : "";
    }

    private static List<String> text(MinecraftClient mc, Module m) {
        var p = mc.player;
        var world = mc.world;
        List<String> out = new ArrayList<>();
        switch (m) {
            case FPS -> out.add(String.valueOf(mc.getCurrentFps()));
            case CPS -> out.add(LEFT.size() + " | " + RIGHT.size());
            case COORDS -> out.add("" + p.getBlockPos().getX() + " " + p.getBlockPos().getY() + " " + p.getBlockPos().getZ());
            case DIRECTION -> out.add(p.getHorizontalFacing().name());
            case PING -> {
                var net = mc.getNetworkHandler();
                var entry = net == null ? null : net.getPlayerListEntry(p.getUuid());
                if (entry != null) out.add(entry.getLatency() + " ms");
            }
            case BIOME -> world.getBiome(p.getBlockPos()).getKey()
                    .ifPresent(k -> out.add(k.getValue().getPath().replace('_', ' ')));
            case CLOCK -> out.add(LocalTime.now().format(TIME));
            case STOPWATCH -> out.add(VanillaPlus.stopwatch());
            case MEMORY -> {
                Runtime r = Runtime.getRuntime();
                out.add((r.totalMemory() - r.freeMemory()) / 1048576 + " / " + r.maxMemory() / 1048576 + " MB");
            }
            case WEATHER -> out.add(world.isThundering() ? "Thunder" : world.isRaining() ? "Rain" : "Clear");
            case SPEED -> {
                double dx = p.getX() - VanillaPlus.lastX, dz = p.getZ() - VanillaPlus.lastZ;
                out.add(String.format(Locale.ROOT, "%.1f b/s", Math.sqrt(dx * dx + dz * dz) * 20));
            }
            case POTIONS -> {
                for (StatusEffectInstance e : p.getStatusEffects()) {
                    int sec = e.getDuration() / 20;
                    out.add(e.getEffectType().value().getName().getString() + " " + (e.getAmplifier() + 1) + "  "
                            + (e.isInfinite() ? "∞" : String.format("%d:%02d", sec / 60, sec % 60)));
                }
            }
            case LOW_HEALTH -> { if (p.getHealth() <= 6 && p.isAlive()) out.add("LOW HEALTH"); }
            case DURABILITY -> {
                for (EquipmentSlot slot : SLOTS) {
                    ItemStack st = p.getEquippedStack(slot);
                    if (st.isDamageable() && st.getMaxDamage() - st.getDamage() <= st.getMaxDamage() / 10)
                        out.add(st.getName().getString() + " is almost broken");
                }
            }
            case DEATH -> { if (VanillaPlus.death != null) out.add("Last death: " + VanillaPlus.death); }
            default -> {}
        }
        return out;
    }
}
