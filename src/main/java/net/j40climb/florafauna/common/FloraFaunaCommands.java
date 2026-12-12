package net.j40climb.florafauna.common;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
//? if >=26.4 {
/*import static net.minecraft.commands.arguments.IntegerArgument.getInteger;
import static net.minecraft.commands.arguments.IntegerArgument.integer;
import static net.minecraft.commands.arguments.StringArgument.getString;
import static net.minecraft.commands.arguments.StringArgument.word;
import static net.minecraft.commands.suggestions.SuggestLiteralString.suggestLiteral;
*///?} else {
import static com.mojang.brigadier.arguments.IntegerArgumentType.getInteger;
import static com.mojang.brigadier.arguments.IntegerArgumentType.integer;
import static com.mojang.brigadier.arguments.StringArgumentType.getString;
import static com.mojang.brigadier.arguments.StringArgumentType.word;
import com.mojang.brigadier.suggestion.SuggestionProvider;
//?}
import com.mojang.brigadier.context.CommandContext;
import net.j40climb.florafauna.FloraFauna;
import net.j40climb.florafauna.debug.DebugOverlay;
import net.j40climb.florafauna.noclip.ClippingEntity;
import net.j40climb.florafauna.noclip.NoClipClientState;
import net.j40climb.florafauna.noclip.NoClipPayload;
import net.j40climb.florafauna.common.block.mininganchor.AbstractMiningAnchorBlockEntity;
import net.j40climb.florafauna.common.symbiote.data.PlayerSymbioteData;
import net.j40climb.florafauna.common.symbiote.binding.SymbioteBindingHelper;
import net.j40climb.florafauna.common.symbiote.data.SymbioteState;
import net.j40climb.florafauna.common.symbiote.dream.DreamInsightEngine;
import net.j40climb.florafauna.common.symbiote.dream.DreamLevel;
import net.j40climb.florafauna.common.symbiote.observation.ObservationArbiter;
import net.j40climb.florafauna.common.symbiote.observation.ObservationCategory;
import net.j40climb.florafauna.common.symbiote.progress.ProgressSignalTracker;
import net.j40climb.florafauna.common.symbiote.progress.ProgressSignalUpdater;
import net.j40climb.florafauna.common.symbiote.progress.SignalState;
import net.j40climb.florafauna.common.symbiote.voice.SymbioteVoiceService;
import net.j40climb.florafauna.common.symbiote.voice.VoiceCooldownState;
import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
//? if >1.21.1 {
import net.minecraft.server.permissions.PermissionCheck;
//?}
//? if >1.21.1 {
import net.minecraft.server.permissions.Permissions;
//?}
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
//? if >=26.3 {
/*import net.minecraft.util.Prediction;
*///?}
import net.minecraft.world.level.Level;
//? if neoforge {
import net.neoforged.api.distmarker.Dist;
//?}
//? if neoforge {
//? if neoforge {
import net.neoforged.bus.api.SubscribeEvent;
//?}
//?}
//? if neoforge {
//? if neoforge {
import net.neoforged.fml.common.EventBusSubscriber;
//?}
//?}
//? if neoforge {
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
//?}
//? if neoforge {
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
//?}
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * Centralized command registration for the FloraFauna mod.
 * All commands use /florafauna as the base command.
 *
 * Usage:
 *   /florafauna symbiote check - Display current symbiote data
 *   /florafauna symbiote bond - Bond a symbiote to the player
 *   /florafauna symbiote unbond - Unbond the symbiote from the player
 *   /florafauna symbiote reset - Reset the symbiote completely
 *   /florafauna symbiote toggle <ability> - Toggle an ability
 *   /florafauna symbiote setJumpBoost <0-4> - Set jump boost level
 *   /florafauna symbiote dream - Trigger a dream insight
 *   /florafauna symbiote dream force <1-3> - Force a dream at a specific level
 *   /florafauna symbiote cooldown reset - Reset all voice cooldowns
 *   /florafauna symbiote progress - Show progress signals
 *   /florafauna symbiote progress set <concept> <state> - Set a progress state
 */
public class FloraFaunaCommands {

    /** Permission check: OP level 2 (gamemaster) OR creative mode */
    //? if <26.4 {
    private static SuggestionProvider<CommandSourceStack> suggestLiteral(String... values) {
        return (context, builder) -> {
            for (String value : values) builder.suggest(value);
            return builder.buildFuture();
        };
    }
    //?}

    private static boolean hasDevPermission(CommandSourceStack source) {
        return Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)).test(source) ||
                (source.getEntity() instanceof ServerPlayer p && p.isCreative());
    }

    // Snapshot command trees serialize permission checks before a player's game mode is available.
    private static Command<CommandSourceStack> devCommand(Command<CommandSourceStack> action) {
        return context -> {
            if (!hasDevPermission(context.getSource())) {
                throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand().create();
            }
            return action.run(context);
        };
    }

    /**
     * Registers all mod commands.
     *
     * @param dispatcher the command dispatcher
     */
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("florafauna")
                        //? if <26.4 {
                        .requires(FloraFaunaCommands::hasDevPermission)
                        //?}
                        .then(Commands.literal("symbiote")
                                .then(Commands.literal("check")
                                        .executes(devCommand(FloraFaunaCommands::checkSymbiote)))
                                .then(Commands.literal("bond")
                                        .executes(devCommand(FloraFaunaCommands::bondSymbiote)))
                                .then(Commands.literal("unbond")
                                        .executes(devCommand(FloraFaunaCommands::unbondSymbiote)))
                                .then(Commands.literal("reset")
                                        .executes(devCommand(FloraFaunaCommands::resetSymbiote)))
                                .then(Commands.literal("toggle")
                                        .then(Commands.argument("ability", word())
                                                .suggests(suggestLiteral("dash", "featherFalling", "speed"))
                                                .executes(devCommand(FloraFaunaCommands::toggleAbility))))
                                .then(Commands.literal("setJumpBoost")
                                        .then(Commands.argument("level", integer(0, 4))
                                                .executes(devCommand(FloraFaunaCommands::setJumpBoost))))
                                .then(Commands.literal("dream")
                                        .executes(devCommand(FloraFaunaCommands::triggerDream))
                                        .then(Commands.literal("force")
                                                .then(Commands.argument("level", integer(1, 3))
                                                        .executes(devCommand(FloraFaunaCommands::forceDream)))))
                                .then(Commands.literal("cooldown")
                                        .then(Commands.literal("reset")
                                                .executes(devCommand(FloraFaunaCommands::resetCooldowns))))
                                .then(Commands.literal("progress")
                                        .executes(devCommand(FloraFaunaCommands::showProgress))
                                        .then(Commands.literal("set")
                                                .then(Commands.argument("concept", word())
                                                        .then(Commands.argument("state", word())
                                                                .suggests(suggestLiteral(java.util.Arrays.stream(SignalState.values())
                                                                        .map(state -> state.name().toLowerCase(java.util.Locale.ROOT))
                                                                        .toArray(String[]::new)))
                                                                .executes(devCommand(FloraFaunaCommands::setProgressState)))))))
                        .then(Commands.literal("mininganchor")
                                .then(Commands.literal("fill")
                                        .then(Commands.argument("amount", integer(0, 16000))
                                                .executes(devCommand(FloraFaunaCommands::fillMiningAnchor))))
                                .then(Commands.literal("clear")
                                        .executes(devCommand(FloraFaunaCommands::clearMiningAnchor)))
                                .then(Commands.literal("growpod")
                                        .executes(devCommand(FloraFaunaCommands::growMiningAnchorPod)))
                                .then(Commands.literal("status")
                                        .executes(devCommand(FloraFaunaCommands::miningAnchorStatus))))
        );
    }

    // ==================== Symbiote Commands ====================

    private static int checkSymbiote(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("command.florafauna.symbiote.player_only"));
            return 0;
        }

        PlayerSymbioteData data = net.j40climb.florafauna.platform.AttachmentAccess.get(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA);

        // Display the header
        source.sendSuccess(() -> Component.translatable("command.florafauna.symbiote.header")
                .withStyle(style -> style.withColor(0x9B59B6).withBold(true)), false);

        // Display symbiote state
        source.sendSuccess(() -> formatField("command.florafauna.symbiote.state",
                data.symbioteState().getSerializedName()), false);

        // Display all bond fields if bonded
        if (data.symbioteState().isBonded()) {
            source.sendSuccess(() -> formatField("command.florafauna.symbiote.abilities_active",
                    formatBoolean(data.symbioteState().areAbilitiesActive())), false);
            source.sendSuccess(() -> formatField("command.florafauna.symbiote.bond_time",
                    String.valueOf(data.bondTime())), false);
            source.sendSuccess(() -> formatField("command.florafauna.symbiote.tier",
                    String.valueOf(data.tier())), false);
            source.sendSuccess(() -> formatField("command.florafauna.symbiote.dash",
                    formatEnabledDisabled(data.dash())), false);
            source.sendSuccess(() -> formatField("command.florafauna.symbiote.feather_falling",
                    formatEnabledDisabled(data.featherFalling())), false);
            source.sendSuccess(() -> formatField("command.florafauna.symbiote.speed",
                    formatEnabledDisabled(data.speed())), false);
            source.sendSuccess(() -> formatField("command.florafauna.symbiote.jump_boost",
                    String.valueOf(data.jumpBoost())), false);
        }

        // Display cocoon state section
        source.sendSuccess(() -> Component.translatable("command.florafauna.symbiote.cocoon_header")
                .withStyle(style -> style.withColor(0x9B59B6).withBold(true)), false);

        source.sendSuccess(() -> formatField("command.florafauna.symbiote.bindable",
                formatBoolean(data.symbioteBindable())), false);
        source.sendSuccess(() -> formatField("command.florafauna.symbiote.pollen_consumed",
                formatBoolean(data.pollenConsumedOnce())), false);
        source.sendSuccess(() -> formatField("command.florafauna.symbiote.cocoon_set",
                formatBoolean(data.cocoonSpawnSetOnce())), false);
        source.sendSuccess(() -> formatField("command.florafauna.symbiote.cocoon_spawn",
                formatPosAndDim(data.cocoonSpawnPos(), data.cocoonSpawnDim())), false);
        source.sendSuccess(() -> formatField("command.florafauna.symbiote.previous_bed",
                formatPosAndDim(data.previousBedSpawnPos(), data.previousBedSpawnDim())), false);

        // Display restoration husk section
        source.sendSuccess(() -> Component.translatable("command.florafauna.symbiote.husk_header")
                .withStyle(style -> style.withColor(0x9B59B6).withBold(true)), false);

        source.sendSuccess(() -> formatField("command.florafauna.symbiote.husk_active",
                formatBoolean(data.restorationHuskActive())), false);
        source.sendSuccess(() -> formatField("command.florafauna.symbiote.husk_position",
                formatPosAndDim(data.restorationHuskPos(), data.restorationHuskDim())), false);

        return 1;
    }

    private static int bondSymbiote(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("command.florafauna.symbiote.player_only"));
            return 0;
        }

        PlayerSymbioteData currentData = net.j40climb.florafauna.platform.AttachmentAccess.get(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA);

        if (currentData.symbioteState().isBonded()) {
            source.sendFailure(Component.translatable("command.florafauna.symbiote.already_bonded"));
            return 0;
        }

        PlayerSymbioteData newData = currentData.withBond(
                SymbioteState.BONDED_ACTIVE,
                player.level().getGameTime(),
                1,
                false, false, false, 0
        );
        net.j40climb.florafauna.platform.AttachmentAccess.set(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA, newData);
        net.j40climb.florafauna.platform.AttachmentAccess.set(player, FloraFaunaRegistry.SYMBIOTE_PROGRESS_ATTACHMENT, ProgressSignalTracker.DEFAULT);
        net.j40climb.florafauna.platform.AttachmentAccess.set(player, FloraFaunaRegistry.VOICE_COOLDOWNS, VoiceCooldownState.DEFAULT);

        ObservationArbiter.observe(player, ObservationCategory.BONDING_MILESTONE, 100, Map.of(
                "event", "bonded"
        ));

        source.sendSuccess(() -> Component.translatable("command.florafauna.symbiote.bonded_success")
                .withStyle(style -> style.withColor(0x2ECC71)), false);
        return 1;
    }

    private static int unbondSymbiote(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("command.florafauna.symbiote.player_only"));
            return 0;
        }

        SymbioteBindingHelper.UnbindResult result = SymbioteBindingHelper.unbindSymbiote(player);

        if (!result.success()) {
            source.sendFailure(Component.translatable(result.messageKey()));
            return 0;
        }

        if (!player.getInventory().add(result.symbioteItem())) {
            //? if <26.3 {
            player.drop(result.symbioteItem(), false);
            //?} else {
            /*player.drop(result.symbioteItem(), false, Prediction.SERVER_ONLY);
            *///?}
        }

        source.sendSuccess(() -> Component.translatable("command.florafauna.symbiote.unbonded_success")
                .withStyle(style -> style.withColor(0xE74C3C)), false);
        return 1;
    }

    private static int resetSymbiote(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("command.florafauna.symbiote.player_only"));
            return 0;
        }

        PlayerSymbioteData currentData = net.j40climb.florafauna.platform.AttachmentAccess.get(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA);

        if (!currentData.symbioteState().isBonded()) {
            source.sendFailure(Component.translatable("command.florafauna.symbiote.not_bonded"));
            return 0;
        }

        if (!currentData.symbioteState().areAbilitiesActive()) {
            source.sendFailure(Component.translatable("symbiote.florafauna.recover_first"));
            return 0;
        }

        PlayerSymbioteData resetData = currentData.withSymbioteReset();
        net.j40climb.florafauna.platform.AttachmentAccess.set(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA, resetData);
        net.j40climb.florafauna.platform.AttachmentAccess.set(player, FloraFaunaRegistry.SYMBIOTE_PROGRESS_ATTACHMENT, ProgressSignalTracker.DEFAULT);
        net.j40climb.florafauna.platform.AttachmentAccess.set(player, FloraFaunaRegistry.VOICE_COOLDOWNS, VoiceCooldownState.DEFAULT);

        source.sendSuccess(() -> Component.translatable("command.florafauna.symbiote.reset_success")
                .withStyle(style -> style.withColor(0xF39C12)), false);
        return 1;
    }

    private static int toggleAbility(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("command.florafauna.symbiote.player_only"));
            return 0;
        }

        PlayerSymbioteData currentData = net.j40climb.florafauna.platform.AttachmentAccess.get(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA);

        if (!currentData.symbioteState().isBonded()) {
            source.sendFailure(Component.translatable("command.florafauna.symbiote.not_bonded"));
            return 0;
        }

        String ability = getString(context, "ability");
        PlayerSymbioteData newData;

        switch (ability.toLowerCase()) {
            case "dash":
                newData = currentData.withDash(!currentData.dash());
                break;
            case "featherfalling":
                newData = currentData.withFeatherFalling(!currentData.featherFalling());
                break;
            case "speed":
                newData = currentData.withSpeed(!currentData.speed());
                break;
            default:
                source.sendFailure(Component.translatable("command.florafauna.symbiote.invalid_ability", ability));
                return 0;
        }

        net.j40climb.florafauna.platform.AttachmentAccess.set(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA, newData);

        boolean newState = switch (ability.toLowerCase()) {
            case "dash" -> newData.dash();
            case "featherfalling" -> newData.featherFalling();
            case "speed" -> newData.speed();
            default -> false;
        };

        source.sendSuccess(() -> Component.translatable("command.florafauna.symbiote.toggle_success",
                ability,
                Component.translatable(newState ?
                        "command.florafauna.symbiote.enabled" :
                        "command.florafauna.symbiote.disabled")
        ).withStyle(style -> style.withColor(0xF39C12)), false);

        return 1;
    }

    private static int setJumpBoost(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("command.florafauna.symbiote.player_only"));
            return 0;
        }

        PlayerSymbioteData currentData = net.j40climb.florafauna.platform.AttachmentAccess.get(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA);

        if (!currentData.symbioteState().isBonded()) {
            source.sendFailure(Component.translatable("command.florafauna.symbiote.not_bonded"));
            return 0;
        }

        int level = getInteger(context, "level");
        PlayerSymbioteData newData = currentData.withJumpBoost(level);
        net.j40climb.florafauna.platform.AttachmentAccess.set(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA, newData);

        source.sendSuccess(() -> Component.translatable("command.florafauna.symbiote.jump_boost_set",
                level).withStyle(style -> style.withColor(0xF39C12)), false);

        return 1;
    }

    // ==================== Dream Commands ====================

    private static int triggerDream(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("command.florafauna.symbiote.player_only"));
            return 0;
        }

        PlayerSymbioteData currentData = net.j40climb.florafauna.platform.AttachmentAccess.get(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA);

        if (!currentData.symbioteState().isBonded()) {
            source.sendFailure(Component.translatable("command.florafauna.symbiote.not_bonded"));
            return 0;
        }

        boolean success = DreamInsightEngine.processDream(player);

        if (success) {
            source.sendSuccess(() -> Component.translatable("command.florafauna.symbiote.dream_triggered")
                    .withStyle(style -> style.withColor(0x9B59B6)), false);
        }

        return success ? 1 : 0;
    }

    private static int forceDream(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("command.florafauna.symbiote.player_only"));
            return 0;
        }

        PlayerSymbioteData currentData = net.j40climb.florafauna.platform.AttachmentAccess.get(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA);

        if (!currentData.symbioteState().isBonded()) {
            source.sendFailure(Component.translatable("command.florafauna.symbiote.not_bonded"));
            return 0;
        }

        int levelNum = getInteger(context, "level");
        DreamLevel level = DreamLevel.fromOrdinal(levelNum - 1);

        boolean success = DreamInsightEngine.forceDream(player, level);

        if (success) {
            source.sendSuccess(() -> Component.translatable("command.florafauna.symbiote.dream_forced", level.name())
                    .withStyle(style -> style.withColor(0x9B59B6)), false);
        }

        return success ? 1 : 0;
    }

    // ==================== Voice Debug Commands ====================

    private static int resetCooldowns(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("command.florafauna.symbiote.player_only"));
            return 0;
        }

        SymbioteVoiceService.resetCooldowns(player);

        source.sendSuccess(() -> Component.translatable("command.florafauna.symbiote.cooldowns_reset")
                .withStyle(style -> style.withColor(0x2ECC71)), false);
        return 1;
    }

    private static int showProgress(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("command.florafauna.symbiote.player_only"));
            return 0;
        }

        String summary = ProgressSignalUpdater.getProgressSummary(player);

        for (String line : summary.split("\n")) {
            if (!line.isBlank()) {
                source.sendSuccess(() -> Component.literal(line)
                        .withStyle(style -> style.withColor(0x9B59B6)), false);
            }
        }

        return 1;
    }

    private static int setProgressState(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("command.florafauna.symbiote.player_only"));
            return 0;
        }

        String concept = getString(context, "concept");
        String stateStr = getString(context, "state");

        SignalState state;
        try {
            state = SignalState.valueOf(stateStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            source.sendFailure(Component.translatable("command.florafauna.symbiote.invalid_state", stateStr));
            return 0;
        }

        ProgressSignalUpdater.forceState(player, concept, state);

        source.sendSuccess(() -> Component.translatable("command.florafauna.symbiote.progress_set", concept, state.name())
                .withStyle(style -> style.withColor(0x2ECC71)), false);
        return 1;
    }

    // ==================== Formatting Helpers ====================

    private static Component formatField(String labelKey, String value) {
        return Component.translatable(labelKey).append(": " + value);
    }

    private static String formatBoolean(boolean value) {
        return Component.translatable(value ?
                "command.florafauna.symbiote.yes" :
                "command.florafauna.symbiote.no").getString();
    }

    private static String formatEnabledDisabled(boolean value) {
        return Component.translatable(value ?
                "command.florafauna.symbiote.enabled" :
                "command.florafauna.symbiote.disabled").getString();
    }

    private static String formatPosAndDim(@Nullable BlockPos pos, @Nullable ResourceKey<Level> dim) {
        if (pos == null || dim == null) {
            return Component.translatable("command.florafauna.symbiote.none").getString();
        }
        String dimName = dim.identifier().getPath();
        return String.format("%d, %d, %d (%s)", pos.getX(), pos.getY(), pos.getZ(), dimName);
    }

    // ==================== Mining Anchor Commands ====================

    /**
     * Gets the player's bound mining anchor, or null if none is bound.
     */
    private static AbstractMiningAnchorBlockEntity getBoundAnchor(ServerPlayer player) {
        PlayerSymbioteData data = net.j40climb.florafauna.platform.AttachmentAccess.get(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA);

        if (!data.hasAnchorBound()) {
            return null;
        }

        BlockPos anchorPos = data.boundAnchorPos();
        if (anchorPos == null) {
            return null;
        }

        // Check dimension matches
        if (!player.level().dimension().equals(data.boundAnchorDim())) {
            return null;
        }

        BlockEntity be = player.level().getBlockEntity(anchorPos);
        if (be instanceof AbstractMiningAnchorBlockEntity anchor) {
            return anchor;
        }
        return null;
    }

    private static int fillMiningAnchor(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("command.florafauna.mininganchor.player_only"));
            return 0;
        }

        AbstractMiningAnchorBlockEntity anchor = getBoundAnchor(player);
        if (anchor == null) {
            source.sendFailure(Component.translatable("command.florafauna.mininganchor.no_anchor"));
            return 0;
        }

        int amount = getInteger(context, "amount");

        // Add cobblestone to pods (spawns pods as needed)
        int remaining = amount;
        int totalAdded = 0;
        while (remaining > 0) {
            int stackSize = Math.min(64, remaining);
            ItemStack cobble = new ItemStack(Items.COBBLESTONE, stackSize);
            int added = anchor.addItems(cobble);
            totalAdded += added;
            remaining -= stackSize;
            if (added == 0) {
                break; // No more capacity
            }
        }

        anchor.setChanged();

        source.sendSuccess(() -> Component.translatable("command.florafauna.mininganchor.filled", amount)
                .withStyle(style -> style.withColor(0x2ECC71)), false);
        return 1;
    }

    private static int clearMiningAnchor(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("command.florafauna.mininganchor.player_only"));
            return 0;
        }

        AbstractMiningAnchorBlockEntity anchor = getBoundAnchor(player);
        if (anchor == null) {
            source.sendFailure(Component.translatable("command.florafauna.mininganchor.no_anchor"));
            return 0;
        }

        anchor.clearAllPods();
        anchor.setChanged();

        source.sendSuccess(() -> Component.translatable("command.florafauna.mininganchor.cleared")
                .withStyle(style -> style.withColor(0xF39C12)), false);
        return 1;
    }

    private static int growMiningAnchorPod(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("command.florafauna.mininganchor.player_only"));
            return 0;
        }

        AbstractMiningAnchorBlockEntity anchor = getBoundAnchor(player);
        if (anchor == null) {
            source.sendFailure(Component.translatable("command.florafauna.mininganchor.no_anchor"));
            return 0;
        }

        // Try to force spawn a pod
        boolean spawned = anchor.forceSpawnPod();

        if (spawned) {
            // Fill the newly spawned pod with cobblestone
            var podPositions = anchor.getPodPositions();
            if (!podPositions.isEmpty()) {
                BlockPos newPodPos = podPositions.get(podPositions.size() - 1);
                BlockEntity be = player.level().getBlockEntity(newPodPos);
                if (be instanceof net.j40climb.florafauna.common.block.mininganchor.pod.AbstractStoragePodBlockEntity pod) {
                    // Fill the pod to capacity with cobblestone
                    int capacity = pod.getCapacity();
                    int remaining = capacity;
                    while (remaining > 0) {
                        int stackSize = Math.min(64, remaining);
                        ItemStack cobble = new ItemStack(Items.COBBLESTONE, stackSize);
                        int added = pod.addItems(cobble);
                        remaining -= added;
                        if (added == 0) break;
                    }
                    pod.markChangedAndSync();
                }
            }

            source.sendSuccess(() -> Component.translatable("command.florafauna.mininganchor.pod_grown", anchor.getPodCount())
                    .withStyle(style -> style.withColor(0x2ECC71)), false);
            return 1;
        } else {
            source.sendFailure(Component.translatable("command.florafauna.mininganchor.pod_failed"));
            return 0;
        }
    }

    private static int miningAnchorStatus(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();

        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("command.florafauna.mininganchor.player_only"));
            return 0;
        }

        AbstractMiningAnchorBlockEntity anchor = getBoundAnchor(player);
        if (anchor == null) {
            source.sendFailure(Component.translatable("command.florafauna.mininganchor.no_anchor"));
            return 0;
        }

        int stored = anchor.getStoredCount();
        int max = anchor.getMaxCapacity();
        int pods = anchor.getPodCount();
        String fillState = anchor.getFillState().getSerializedName();

        source.sendSuccess(() -> Component.translatable("command.florafauna.mininganchor.status",
                stored, max, pods, fillState).withStyle(style -> style.withColor(0x9B59B6)), false);
        return 1;
    }

    // ==================== Client Commands ====================

    /**
     * Client-side commands that only affect client state.
     * Registered via event subscriber for Dist.CLIENT.
     *
     * Usage:
     *   /florafauna debug - Toggle debug overlay
     *   /florafauna debug on - Enable debug overlay
     *   /florafauna debug off - Disable debug overlay
     */
    //? if neoforge {
    @EventBusSubscriber(modid = FloraFauna.MOD_ID, value = Dist.CLIENT)
    public static class ClientCommands {

        @SubscribeEvent
        public static void registerClientCommands(RegisterClientCommandsEvent event) {
            CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

            dispatcher.register(
                    Commands.literal("florafauna")
                            //? if <26.4 {
                            .requires(FloraFaunaCommands::hasDevPermission)
                            //?}
                            .then(Commands.literal("debug")
                                    .executes(devCommand(context -> toggleDebug(context.getSource())))
                                    .then(Commands.literal("on")
                                            .executes(devCommand(context -> setDebug(context.getSource(), true))))
                                    .then(Commands.literal("off")
                                            .executes(devCommand(context -> setDebug(context.getSource(), false)))))
                            .then(Commands.literal("noclip")
                                    .executes(devCommand(context -> toggleNoClip(context.getSource())))
                                    .then(Commands.literal("on")
                                            .executes(devCommand(context -> setNoClip(context.getSource(), true))))
                                    .then(Commands.literal("off")
                                            .executes(devCommand(context -> setNoClip(context.getSource(), false)))))
            );
        }

        private static int toggleDebug(CommandSourceStack source) {
            DebugOverlay.toggle();
            boolean newState = DebugOverlay.isEnabled();

            source.sendSuccess(() -> Component.translatable(
                    newState ? "command.florafauna.symbiote.debug_enabled" : "command.florafauna.symbiote.debug_disabled"
            ).withStyle(style -> style.withColor(newState ? 0x2ECC71 : 0xE74C3C)), false);

            return 1;
        }

        private static int setDebug(CommandSourceStack source, boolean enabled) {
            DebugOverlay.setEnabled(enabled);

            source.sendSuccess(() -> Component.translatable(
                    enabled ? "command.florafauna.symbiote.debug_enabled" : "command.florafauna.symbiote.debug_disabled"
            ).withStyle(style -> style.withColor(enabled ? 0x2ECC71 : 0xE74C3C)), false);

            return 1;
        }

        private static int toggleNoClip(CommandSourceStack source) {
            // Check if player is in creative mode
            var player = net.minecraft.client.Minecraft.getInstance().player;
            if (player == null || !player.isCreative()) {
                source.sendFailure(Component.translatable("command.florafauna.noclip.creative_only"));
                return 0;
            }

            boolean newState = NoClipClientState.toggle();
            // Also set on local player immediately for responsive feel
            if (player instanceof ClippingEntity clippingPlayer) {
                clippingPlayer.setClipping(newState);
            }
            // Sync to server
            ClientPacketDistributor.sendToServer(new NoClipPayload(newState));

            source.sendSuccess(() -> Component.translatable(
                    newState ? "command.florafauna.noclip.enabled" : "command.florafauna.noclip.disabled"
            ).withStyle(style -> style.withColor(newState ? 0x2ECC71 : 0xE74C3C)), false);

            return 1;
        }

        private static int setNoClip(CommandSourceStack source, boolean enabled) {
            // Check if player is in creative mode
            var player = net.minecraft.client.Minecraft.getInstance().player;
            if (player == null || !player.isCreative()) {
                source.sendFailure(Component.translatable("command.florafauna.noclip.creative_only"));
                return 0;
            }

            NoClipClientState.setEnabled(enabled);
            // Also set on local player immediately for responsive feel
            if (player instanceof ClippingEntity clippingPlayer) {
                clippingPlayer.setClipping(enabled);
            }
            // Sync to server
            ClientPacketDistributor.sendToServer(new NoClipPayload(enabled));

            source.sendSuccess(() -> Component.translatable(
                    enabled ? "command.florafauna.noclip.enabled" : "command.florafauna.noclip.disabled"
            ).withStyle(style -> style.withColor(enabled ? 0x2ECC71 : 0xE74C3C)), false);

            return 1;
        }
    }
    //?}
}
