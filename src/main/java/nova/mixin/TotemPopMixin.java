package nova.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.ping.ClientboundPongResponsePacket;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import nova.Nova;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class TotemPopMixin {
    // event 35 = totem pop: refill the offhand the moment the packet arrives
    @Inject(method = "handleEntityEvent", at = @At("TAIL"))
    private void nova$pop(ClientboundEntityEventPacket packet, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && packet.getEventId() == 35 && packet.getEntity(mc.level) == mc.player) Nova.onTotemPop();
    }

    @Inject(method = "handlePongResponse", at = @At("HEAD"))
    private void nova$pong(ClientboundPongResponsePacket packet, CallbackInfo ci) {
        Nova.onPong(packet.time());
    }
}
