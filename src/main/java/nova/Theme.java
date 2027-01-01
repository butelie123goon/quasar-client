package nova;

import net.minecraft.client.gui.GuiGraphics;
import java.util.Random;

public class Theme {
    public static void background(GuiGraphics g, int w, int h) {
        double t = System.currentTimeMillis() / 1000.0;
        g.fillGradient(0, 0, w, h, 0xFF12041F, 0xFF4A0E5C);
        for (int x = 0; x < w; x += 4) {
            int y = (int) (h * 0.45 + 22 * Math.sin(x * 0.018 + t) + 10 * Math.sin(x * 0.05 - t * 1.6));
            g.fillGradient(x, y - 60, x + 4, y, 0x00A855F7, 0x70FF4FC3);
            g.fillGradient(x, y, x + 4, y + 70, 0x70FF4FC3, 0x008B3DFF);
        }
        var rnd = new Random(3);
        for (int i = 0; i < 120; i++) {
            int x = rnd.nextInt(Math.max(1, w)), y = (int) ((rnd.nextInt(Math.max(1, h)) + h - t * (3 + i % 7)) % Math.max(1, h));
            g.fill(x, y, x + 1 + i % 13 / 12, y + 1 + i % 13 / 12, i % 3 == 0 ? 0xFFFFFFFF : 0xB0FF9BE8);
        }
    }
}
