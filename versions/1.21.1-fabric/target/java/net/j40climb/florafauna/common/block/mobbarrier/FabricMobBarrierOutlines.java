package net.j40climb.florafauna.common.block.mobbarrier;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;

public final class FabricMobBarrierOutlines {
    private FabricMobBarrierOutlines() {}

    public static void register() {
        WorldRenderEvents.AFTER_TRANSLUCENT.register(context ->
                BarrierOutlines.render(context.matrixStack(), context.camera(), context.consumers()));
    }
}
