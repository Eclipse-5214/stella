package co.stellarskys.stella.mixins.accessors;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MouseHandler.class)
public interface AccessorMouseHandler {
    @Accessor("xpos")
    double getXpos();

    @Accessor("ypos")
    double getYpos();
}
