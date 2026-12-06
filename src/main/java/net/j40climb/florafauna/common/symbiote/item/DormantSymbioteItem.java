package net.j40climb.florafauna.common.symbiote.item;

import net.j40climb.florafauna.common.symbiote.data.SymbioteData;
import net.j40climb.florafauna.common.symbiote.progress.ProgressSignalTracker;
import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
//? if >1.21.1 {
import net.minecraft.world.item.component.TooltipDisplay;
//?}
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

/**
 * A dormant symbiote item that can be bound to a player via the Cocoon Chamber.
 *
 * This item no longer binds on consume. Instead:
 * 1. Player consumes symbiotic pollen to become "bindable"
 * 2. Player uses Cocoon Chamber's Bind action with this item in inventory
 * 3. Cocoon Chamber consumes this item and binds the symbiote to the player
 *
 * The item stores symbiote data (tier, abilities) and progress tracking,
 * which persist across bind/unbind cycles.
 */
public class DormantSymbioteItem extends Item {

    public DormantSymbioteItem(Properties properties) {
        super(properties
                .component(FloraFaunaRegistry.SYMBIOTE_DATA.get(), SymbioteData.DEFAULT)
                .component(FloraFaunaRegistry.SYMBIOTE_PROGRESS.get(), ProgressSignalTracker.DEFAULT)
        );
    }

    /**
     * Prevents direct consumption of the dormant symbiote.
     * The player must use the Cocoon Chamber to bind.
     */
    @Override
//? if >1.21.1 {
    public @NotNull InteractionResult use(Level level, Player player, InteractionHand hand) {
//?} else {
/*    public @NotNull net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
*///?}
        // Show message that this item must be used via Cocoon Chamber
        if (level.isClientSide()) {
            player.sendOverlayMessage(
                    Component.translatable("symbiote.florafauna.use_cocoon")
                            .withStyle(style -> style.withColor(0x9B59B6).withItalic(true))
            );
        }
//? if >1.21.1 {
        return InteractionResult.FAIL;
//?} else {
/*        return net.minecraft.world.InteractionResultHolder.fail(player.getItemInHand(hand));
*///?}
    }

    @SuppressWarnings("deprecation")
    @Override
//? if >1.21.1 {
    public void appendHoverText(ItemStack itemStack, TooltipContext context, TooltipDisplay tooltipDisplay,
                                Consumer<Component> tooltipComponents, TooltipFlag tooltipFlag) {
//?} else {
/*    public void appendHoverText(ItemStack itemStack, TooltipContext context, java.util.List<Component> lines, TooltipFlag tooltipFlag) {
        Consumer<Component> tooltipComponents = lines::add;
*///?}
        tooltipComponents.accept(Component.translatable("tooltip.florafauna.dormant_symbiote"));

        // Show tier if advanced
        SymbioteData data = itemStack.getOrDefault(FloraFaunaRegistry.SYMBIOTE_DATA.get(), SymbioteData.DEFAULT);
        if (data.tier() > 1) {
            tooltipComponents.accept(Component.translatable("tooltip.florafauna.symbiote_tier", data.tier())
                    .withStyle(style -> style.withColor(0x9B59B6)));
        }

//? if >1.21.1 {
        super.appendHoverText(itemStack, context, tooltipDisplay, tooltipComponents, tooltipFlag);
//?} else {
/*        super.appendHoverText(itemStack, context, lines, tooltipFlag);
*///?}
    }
}
