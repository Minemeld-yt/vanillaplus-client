package dev.vanillaplus;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import java.util.EnumMap;
import java.util.Map;

/** Drag enabled HUD modules; scroll over one to resize it. */
public class EditScreen extends UiScreen {
    private final Screen parent;
    private final Map<Module, int[]> boxes = new EnumMap<>(Module.class);
    private Module dragging;
    private double grabX, grabY;
    private boolean showList;

    public EditScreen(Screen parent) {
        super("HUD Editor");
        this.parent = parent;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        mx = mouseX;
        my = mouseY;
        hits.clear();
        if (dragging != null) {
            int[] box = boxes.get(dragging);
            Config.State s = Config.get(dragging);
            s.x = (float) Math.max(0, Math.min(1, (mouseX - grabX) / Math.max(1, width - box[2])));
            s.y = (float) Math.max(0, Math.min(1, (mouseY - grabY) / Math.max(1, height - box[3])));
            // snap to edges and screen centre
            for (float g : new float[]{0f, 0.5f, 1f}) {
                if (Math.abs(s.x - g) * (width - box[2]) < 6) {
                    s.x = g;
                    if (g == 0.5f) ctx.fill(width / 2, 0, width / 2 + 1, height, 0x80FFFF55);
                }
                if (Math.abs(s.y - g) * (height - box[3]) < 6) {
                    s.y = g;
                    if (g == 0.5f) ctx.fill(0, height / 2, width, height / 2 + 1, 0x80FFFF55);
                }
            }
        }
        boxes.clear();
        if (client.player == null) {
            ctx.drawCenteredTextWithShadow(textRenderer, "Join a world to edit the HUD", width / 2, height / 2, 0xFFFFFFFF);
            return;
        }
        for (Module m : Module.values()) {
            if (!m.isHud() || !Config.on(m)) continue;
            int[] box = Hud.draw(ctx, m, true);
            if (box == null) continue;
            boxes.put(m, box);
            ctx.drawStrokedRectangle(box[0], box[1], box[2], box[3], 0x80FFFFFF);
        }
        ctx.drawCenteredTextWithShadow(textRenderer, "Drag to move, scroll to resize, Esc to finish",
                width / 2, height / 2 - 20, 0xFFFFFFFF);
        button(ctx, showList ? "Hide list" : "Modules", width / 2 - 36, height / 2 - 8, 72, 16, Theme.accent(),
                () -> showList = !showList);
        if (!showList) return;
        int i = 0, perColumn = Math.max(1, (height - 8) / 14);
        for (Module m : Module.values()) {
            if (!m.isHud()) continue;
            button(ctx, m.title, 4 + i / perColumn * 108, 4 + i % perColumn * 14, 106, 13,
                    Config.on(m) ? 0xFF2E8B50 : Theme.card(), () -> Config.get(m).enabled = !Config.on(m));
            i++;
        }
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // no blur or tint: the game stays visible as a live preview
    }

    private Module at(double x, double y) {
        for (var e : boxes.entrySet()) {
            int[] b = e.getValue();
            if (x >= b[0] && x < b[0] + b[2] && y >= b[1] && y < b[1] + b[3]) return e.getKey();
        }
        return null;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) return true;
        dragging = at(click.x(), click.y());
        if (dragging == null) return false;
        grabX = click.x() - boxes.get(dragging)[0];
        grabY = click.y() - boxes.get(dragging)[1];
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = null;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        Module m = at(x, y);
        if (m == null) return false;
        Config.State s = Config.get(m);
        s.scale = (float) Math.max(0.5, Math.min(3, s.scale + Math.signum(vertical) * 0.1));
        return true;
    }

    @Override
    public void close() { client.setScreen(parent); }

    @Override
    public void removed() { Config.save(null); }
}
