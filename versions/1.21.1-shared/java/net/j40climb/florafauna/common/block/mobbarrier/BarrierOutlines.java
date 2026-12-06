package net.j40climb.florafauna.common.block.mobbarrier;

import com.mojang.blaze3d.vertex.PoseStack;
import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.AABB;

public final class BarrierOutlines {
    private BarrierOutlines() {}

    public static void render(PoseStack pose, Camera camera, MultiBufferSource buffers) {
        var player = Minecraft.getInstance().player;
        if (player == null || !player.getMainHandItem().is(FloraFaunaRegistry.MOB_BARRIER.asItem())) return;
        var center = player.blockPosition();
        var eye = camera.getPosition();
        int radius = 20;
        var lines = buffers.getBuffer(RenderType.lines());
        for (int cx = (center.getX() - radius) >> 4; cx <= (center.getX() + radius) >> 4; cx++) {
            for (int cz = (center.getZ() - radius) >> 4; cz <= (center.getZ() + radius) >> 4; cz++) {
                var chunk = player.level().getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                for (var block : chunk.getBlockEntities().values()) {
                    var pos = block.getBlockPos();
                    if (block instanceof MobBarrierBlockEntity && center.distSqr(pos) <= radius * radius) {
                        LevelRenderer.renderLineBox(pose, lines, new AABB(pos).move(-eye.x, -eye.y, -eye.z), 1F, 0.65F, 0F, 0.4F);
                    }
                }
            }
        }
    }
}
