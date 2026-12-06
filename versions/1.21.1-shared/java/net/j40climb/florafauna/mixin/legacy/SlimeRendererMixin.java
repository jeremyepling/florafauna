package net.j40climb.florafauna.mixin.legacy;

import com.mojang.blaze3d.vertex.PoseStack;
import net.j40climb.florafauna.common.block.slimegrate.SlimeSplitLayer;
import net.minecraft.client.model.SlimeModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.SlimeRenderer;
import net.minecraft.world.entity.monster.Slime;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SlimeRenderer.class)
abstract class SlimeRendererMixin extends MobRenderer<Slime, SlimeModel<Slime>> {
    private SlimeRendererMixin(EntityRendererProvider.Context context, SlimeModel<Slime> model, float shadow) {
        super(context, model, shadow);
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void florafauna$addSplitLayer(EntityRendererProvider.Context context, CallbackInfo ci) {
        addLayer(new SlimeSplitLayer((SlimeRenderer) (Object) this, context.getModelSet()));
    }

    @Inject(method = "scale(Lnet/minecraft/world/entity/monster/Slime;Lcom/mojang/blaze3d/vertex/PoseStack;F)V", at = @At("TAIL"))
    private void florafauna$scaleSplit(Slime slime, PoseStack pose, float partialTick, CallbackInfo ci) {
        float scale = 1 - 0.37F * SlimeSplitLayer.opening(SlimeSplitLayer.progress(slime, partialTick));
        pose.scale(scale, scale, scale);
    }
}
