package nova.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(AbstractContainerScreen.class)
public interface ContainerAccessor {
    @Accessor("leftPos")
    int nova$left();

    @Accessor("topPos")
    int nova$top();
}
