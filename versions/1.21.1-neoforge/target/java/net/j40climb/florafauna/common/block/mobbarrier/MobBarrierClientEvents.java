package net.j40climb.florafauna.common.block.mobbarrier;

import net.j40climb.florafauna.FloraFauna;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

@EventBusSubscriber(modid = FloraFauna.MOD_ID, value = Dist.CLIENT)
public final class MobBarrierClientEvents {
    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        BarrierOutlines.render(event.getPoseStack(), event.getCamera(), buffers);
        buffers.endBatch(RenderType.lines());
    }
}
