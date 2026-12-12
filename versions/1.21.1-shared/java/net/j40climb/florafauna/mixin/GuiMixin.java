package net.j40climb.florafauna.mixin;

import net.j40climb.florafauna.client.LocatorWaypoints;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class GuiMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void florafauna$renderWaypoints(GuiGraphics gui, DeltaTracker delta, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui) return;
        int top = gui.guiHeight() - 37;
        LocatorWaypoints.renderHuskWaypoint(minecraft.player, gui, delta, top);
        LocatorWaypoints.renderAnchorWaypoint(minecraft.player, gui, delta, top);
    }
}
