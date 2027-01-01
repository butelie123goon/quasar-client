package nova.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import nova.Nova;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(GameRenderer.class)
public class FovMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void nova$fov(Camera camera, float tick, boolean useSetting, CallbackInfoReturnable<Float> cir) {
        if (useSetting) cir.setReturnValue(Nova.fov(cir.getReturnValue()));
    }
}
