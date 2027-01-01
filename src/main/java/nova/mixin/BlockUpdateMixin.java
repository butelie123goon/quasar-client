package nova.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import nova.Plus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public class BlockUpdateMixin {
    @Inject(method = "setServerVerifiedBlockState", at = @At("HEAD"))
    private void nova$blockUpdate(BlockPos pos, BlockState state, int flags, CallbackInfo ci) {
        Plus.onBlockUpdate(pos, state);
    }
}
