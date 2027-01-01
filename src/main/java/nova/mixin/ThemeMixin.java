package nova.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import nova.Theme;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public class ThemeMixin {
    @Inject(method = "renderPanorama", at = @At("HEAD"), cancellable = true, require = 0)
    private void nova$theme(GuiGraphics g, float delta, CallbackInfo ci) {
        Screen screen = (Screen) (Object) this;
        Theme.background(g, screen.width, screen.height);
        ci.cancel();
    }
}
