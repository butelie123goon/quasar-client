package nova;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;

public class NovaTitle extends Screen {
    public NovaTitle() { super(Component.literal("Quasar Client")); }

    private void add(int row, String name, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(name), b -> action.run())
            .bounds(30, height / 2 - 30 + row * 24, 150, 20).build());
    }

    @Override
    protected void init() {
        add(0, "SINGLEPLAYER", () -> minecraft.setScreen(new SelectWorldScreen(this)));
        add(1, "MULTIPLAYER", () -> minecraft.setScreen(new JoinMultiplayerScreen(this)));
        add(2, "OPTIONS", () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)));
        add(3, "QUIT GAME", minecraft::stop);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        Theme.background(g, width, height);
        g.pose().pushMatrix();
        g.pose().translate(30, height / 2f - 88);
        g.pose().scale(4, 4);
        g.drawString(font, "QUASAR", 0, 0, 0xFFFFFFFF);
        g.pose().popMatrix();
        g.drawString(font, "-----  C L I E N T  -----", 32, height / 2 - 48, 0xFFFF7FD8);
        g.drawString(font, "Made by @sebiiinbb", 8, height - 14, 0xFFD8B8FF);
        blackHole(g, width * 0.7f, height / 2f, Math.min(width * 0.13f, height * 0.22f));
        super.render(g, mx, my, delta);
    }

    private void dot(GuiGraphics g, double x, double y, int size, int color) {
        g.fill((int) x, (int) y, (int) x + size, (int) y + size, color);
    }

    // tilted accretion disk, event horizon, photon ring, lensed halo and jets
    private void blackHole(GuiGraphics g, float cx, float cy, float r) {
        double t = System.currentTimeMillis() / 1000.0, cos = Math.cos(-0.22), sin = Math.sin(-0.22);
        for (int i = 0; i < r * 3; i++) {
            double fade = 1 - i / (r * 3.0), wob = Math.sin(i * 0.3 - t * 9) * 2;
            int color = (int) (fade * 200) << 24 | 0xD9A0FF;
            dot(g, cx + i * sin * 1.1 + wob, cy - i * cos * 1.1, 2, color);
            dot(g, cx - i * sin * 1.1 - wob, cy + i * cos * 1.1, 2, color);
        }
        for (int front = 0; front < 2; front++) {
            var rnd = new java.util.Random(11);
            for (int i = 0; i < 2200; i++) {
                double k = Math.pow(rnd.nextDouble(), 1.7), orbit = r * (1.25 + k * 1.9);
                double a = rnd.nextDouble() * Math.PI * 2 + t * 1.8 / (0.4 + k * 2);
                if ((Math.sin(a) > 0 ? 1 : 0) != front) continue;
                double x = Math.cos(a) * orbit, y = Math.sin(a) * orbit * 0.27;
                int rgb = k < 0.12 ? 0xFFF0FF : k < 0.4 ? 0xFF8AD8 : k < 0.7 ? 0xE04FC8 : 0x8B3DFF;
                int alpha = (int) ((1 - k * 0.7) * (Math.cos(a) < 0 ? 255 : 165));
                dot(g, cx + x * cos - y * sin, cy + x * sin + y * cos, k < 0.3 ? 2 : 1, alpha << 24 | rgb);
            }
            if (front == 0) {
                for (int y = (int) -r; y <= r; y++) {
                    int half = (int) Math.sqrt(r * r - y * y);
                    g.fill((int) cx - half, (int) cy + y, (int) cx + half, (int) cy + y + 1, 0xFF000000);
                }
                for (int i = 0; i < 1400; i++) {
                    double a = i * 0.0617 + t * 0.9, out = r * (1.02 + (i % 7) * 0.035);
                    double glow = Math.sin(a) < 0 ? 1.0 + 0.12 * (i % 3) : 1.0;
                    int alpha = 250 - (i % 7) * 32;
                    dot(g, cx + Math.cos(a) * out, cy + Math.sin(a) * out * glow, 1,
                            alpha << 24 | (i % 7 < 2 ? 0xFFE0FA : 0xFF6FD0));
                }
            }
        }
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }
}
