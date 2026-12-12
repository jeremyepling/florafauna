package net.j40climb.florafauna.mixin.legacy;

import net.j40climb.florafauna.platform.AttachmentAccess;
import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Spider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
abstract class SpiderPoseMixin {
    @Inject(method = "isEntityUpsideDown", at = @At("HEAD"), cancellable = true)
    private static void florafauna$silkPose(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof Spider spider && AttachmentAccess.has(spider, FloraFaunaRegistry.SILK_HANGING)
                && AttachmentAccess.get(spider, FloraFaunaRegistry.SILK_HANGING)) cir.setReturnValue(true);
    }
}
