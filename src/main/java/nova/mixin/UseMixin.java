package nova.mixin;

import net.minecraft.client.Minecraft;
import nova.Nova;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class UseMixin {
    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void nova$use(CallbackInfo ci) {
        if (Nova.onUse()) ci.cancel();
    }
}
