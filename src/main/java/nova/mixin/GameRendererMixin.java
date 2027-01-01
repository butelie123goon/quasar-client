package nova.mixin;

import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.Identifier;
import nova.Nova;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "render", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
        target = "Lnet/minecraft/client/renderer/GameRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;)V"))
    private void nova$blur(CallbackInfo ci) {
        if (Nova.contourOn()) nova$run("contour");
        if (Nova.glowLevel() > 0) nova$run("glow" + Nova.glowLevel());
        if (Nova.blur) nova$run("motion_blur");
    }

    @org.spongepowered.asm.mixin.Unique
    private void nova$run(String name) {
        Minecraft mc = Minecraft.getInstance();
        PostChain chain = mc.getShaderManager().getPostChain(
            Identifier.fromNamespaceAndPath("nova", name), LevelTargetBundle.MAIN_TARGETS);
        if (chain != null) chain.process(mc.getMainRenderTarget(), GraphicsResourceAllocator.UNPOOLED);
    }
}
