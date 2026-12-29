package dev.vanillaplus;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import java.util.ArrayList;
import java.util.List;

/** Themed pixel-border buttons with click areas rebuilt every frame. */
abstract class UiScreen extends Screen {
    private record Hit(int x, int y, int w, int h, Runnable action) {}
    protected final List<Hit> hits = new ArrayList<>();
    protected int mx, my;

    UiScreen(String title) { super(Text.literal(title)); }

    protected void box(DrawContext ctx, int x, int y, int w, int h, int color, int border) {
        ctx.fill(x, y, x + w, y + h, color);
        ctx.drawStrokedRectangle(x, y, w, h, border);
    }

    protected void button(DrawContext ctx, String label, int x, int y, int w, int h, int color, Runnable action) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
        box(ctx, x, y, w, h, color, hover ? 0xFFFFFFFF : 0xFF000000);
        String s = textRenderer.getWidth(label) <= w - 4 ? label : textRenderer.trimToWidth(label, w - 4);
        ctx.drawTextWithShadow(textRenderer, s, x + (w - textRenderer.getWidth(s)) / 2, y + (h - 8) / 2, Theme.textOn(color));
        hits.add(new Hit(x, y, w, h, action));
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit hit = hits.get(i);
            if (click.button() == 0 && click.x() >= hit.x && click.x() < hit.x + hit.w
                    && click.y() >= hit.y && click.y() < hit.y + hit.h) {
                hit.action.run();
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean shouldPause() { return false; }
}
