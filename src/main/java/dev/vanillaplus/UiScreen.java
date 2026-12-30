package dev.vanillaplus;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/** Rounded themed widgets with click areas rebuilt every frame. */
abstract class UiScreen extends Screen {
    private record Hit(int x, int y, int w, int h, Runnable action) {}
    private record Slider(int x, int w, int min, int max, IntConsumer set) {}
    protected final List<Hit> hits = new ArrayList<>();
    private final List<Slider> sliders = new ArrayList<>();
    private final List<int[]> sliderRows = new ArrayList<>();
    private Slider dragging;
    protected int mx, my;

    UiScreen(String title) { super(Text.literal(title)); }

    protected void begin(int mouseX, int mouseY) {
        mx = mouseX;
        my = mouseY;
        hits.clear();
        sliders.clear();
        sliderRows.clear();
    }

    protected static void round(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x + 2, y, x + w - 2, y + h, color);
        ctx.fill(x + 1, y + 1, x + 2, y + h - 1, color);
        ctx.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, color);
        ctx.fill(x, y + 2, x + 1, y + h - 2, color);
        ctx.fill(x + w - 1, y + 2, x + w, y + h - 2, color);
    }

    protected void box(DrawContext ctx, int x, int y, int w, int h, int color, int border) {
        round(ctx, x, y, w, h, border);
        round(ctx, x + 1, y + 1, w - 2, h - 2, color);
    }

    protected void area(int x, int y, int w, int h, Runnable action) { hits.add(new Hit(x, y, w, h, action)); }

    protected void button(DrawContext ctx, String label, int x, int y, int w, int h, boolean active, Runnable action) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
        int color = active ? Theme.accent() : Theme.card();
        box(ctx, x, y, w, h, color, hover ? Theme.text() : active ? Theme.accent() : Theme.border());
        String s = textRenderer.getWidth(label) <= w - 4 ? label : textRenderer.trimToWidth(label, w - 4);
        ctx.drawTextWithShadow(textRenderer, s, x + (w - textRenderer.getWidth(s)) / 2, y + (h - 8) / 2,
                active ? Theme.textOn(color) : Theme.text());
        area(x, y, w, h, action);
    }

    protected void toggle(DrawContext ctx, int x, int y, boolean on, Runnable action) {
        round(ctx, x, y, 22, 11, on ? Theme.on() : Theme.off());
        round(ctx, on ? x + 12 : x + 1, y + 1, 9, 9, 0xFFFFFFFF);
        area(x, y, 22, 11, action);
    }

    /** A labelled slider, 12 pixels high. */
    protected void slider(DrawContext ctx, String label, int x, int y, int w, int min, int max, int value, IntConsumer set) {
        ctx.drawTextWithShadow(textRenderer, label, x, y + 2, Theme.text());
        int tx = x + 48, tw = w - 74;
        int knob = tx + (Math.max(min, Math.min(max, value)) - min) * tw / (max - min);
        ctx.fill(tx, y + 5, tx + tw, y + 7, Theme.off());
        ctx.fill(tx, y + 5, knob, y + 7, Theme.accent());
        round(ctx, knob - 3, y + 2, 7, 8, Theme.text());
        ctx.drawTextWithShadow(textRenderer, String.valueOf(value), tx + tw + 6, y + 2, Theme.text());
        sliders.add(new Slider(tx, tw, min, max, set));
        sliderRows.add(new int[]{tx - 4, y, tw + 8});
    }

    private void drag(double x) {
        double t = Math.max(0, Math.min(1, (x - dragging.x) / dragging.w));
        dragging.set.accept((int) Math.round(dragging.min + t * (dragging.max - dragging.min)));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        if (dragging != null) drag(mouseX);
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0) {
            for (int i = 0; i < sliderRows.size(); i++) {
                int[] r = sliderRows.get(i);
                if (click.x() >= r[0] && click.x() < r[0] + r[2] && click.y() >= r[1] && click.y() < r[1] + 12) {
                    dragging = sliders.get(i);
                    drag(click.x());
                    return true;
                }
            }
            for (int i = hits.size() - 1; i >= 0; i--) {
                Hit hit = hits.get(i);
                if (click.x() >= hit.x && click.x() < hit.x + hit.w && click.y() >= hit.y && click.y() < hit.y + hit.h) {
                    hit.action.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = null;
        return super.mouseReleased(click);
    }

    @Override
    public boolean shouldPause() { return false; }
}
