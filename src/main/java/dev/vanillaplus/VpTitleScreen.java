package dev.vanillaplus;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.util.Identifier;

public class VpTitleScreen extends UiScreen {
    private static final Identifier LOGO = Identifier.of("vanillaplus", "textures/gui/logo.png");

    public VpTitleScreen() { super("VanillaPlus"); }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta); // vanilla panorama background
        begin(mouseX, mouseY);
        int size = Math.max(60, Math.min(150, height - 150));
        int top = Math.max(4, (height - size - 120) / 2);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, LOGO, (width - size) / 2, top, 0f, 0f, size, size, size, size);
        int x = width / 2 - 90, y = top + size + 6;
        button(ctx, "Singleplayer", x, y, 180, 20, false, () -> client.setScreen(new SelectWorldScreen(this)));
        button(ctx, "Multiplayer", x, y + 23, 180, 20, false, () -> client.setScreen(new MultiplayerScreen(this)));
        button(ctx, "Mods", x, y + 46, 180, 20, true, () -> client.setScreen(new MenuScreen(this)));
        button(ctx, "Options", x, y + 69, 88, 20, false, () -> client.setScreen(new OptionsScreen(this, client.options)));
        button(ctx, "Quit Game", x + 92, y + 69, 88, 20, false, client::scheduleStop);
        button(ctx, "Vanilla Menu", 4, height - 20, 76, 16, false, () -> {
            VanillaPlus.vanillaTitle = true;
            client.setScreen(new TitleScreen());
        });
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }
}
