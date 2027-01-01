package nova.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.SkyRenderState;
import nova.Nova;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
public class SkyMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void nova$sky(ClientLevel level, float tick, Camera camera, SkyRenderState state, CallbackInfo ci) {
        if (!Nova.sky) return;
        // slow shift between violet and deep blue, with stars always out
        double t = (Math.sin(System.currentTimeMillis() / 4000.0) + 1) / 2;
        state.skyColor = 0xFF000000 | (int) (45 + 45 * t) << 16 | 8 << 8 | (int) (95 + 35 * t);
        state.starBrightness = 1.0f;
    }
}
