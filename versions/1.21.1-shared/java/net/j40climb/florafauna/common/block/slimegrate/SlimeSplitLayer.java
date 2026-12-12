package net.j40climb.florafauna.common.block.slimegrate;

import com.mojang.blaze3d.vertex.PoseStack;
import net.j40climb.florafauna.platform.AttachmentAccess;
import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.minecraft.client.model.SlimeModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.SlimeRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.layers.SlimeOuterLayer;
import net.minecraft.world.entity.monster.Slime;

public final class SlimeSplitLayer extends RenderLayer<Slime, SlimeModel<Slime>> {
    private final SlimeOuterLayer<Slime> skin;

    public SlimeSplitLayer(SlimeRenderer renderer, EntityModelSet models) {
        super(renderer);
        skin = new SlimeOuterLayer<>(renderer, models);
    }

    public static float progress(Slime slime, float partialTick) {
        if (!AttachmentAccess.has(slime, FloraFaunaRegistry.SLIME_LAST_SHED)) return -1;
        long shed = AttachmentAccess.get(slime, FloraFaunaRegistry.SLIME_LAST_SHED);
        float age = slime.level().getGameTime() - shed + partialTick;
        return shed >= 0 && age >= 0 && age < SlimeGrateFarm.SPLIT_TICKS ? age / SlimeGrateFarm.SPLIT_TICKS : -1;
    }

    public static float opening(float progress) {
        return Math.clamp(Math.min(progress * 6, (1 - progress) * 4), 0, 1);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, Slime slime,
                       float swing, float speed, float partialTick, float age, float yaw, float pitch) {
        float progress = progress(slime, partialTick);
        if (progress < 0 || slime.isInvisible()) return;
        float spread = opening(progress);
        pose.pushPose();
        pose.translate(0.83 * spread, -0.17 * Math.abs(Math.sin(2 * Math.PI * progress)), 0.1 * spread);
        getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutout(getTextureLocation(slime))),
                light, LivingEntityRenderer.getOverlayCoords(slime, 0));
        skin.render(pose, buffers, light, slime, swing, speed, partialTick, age, yaw, pitch);
        pose.popPose();
    }
}
