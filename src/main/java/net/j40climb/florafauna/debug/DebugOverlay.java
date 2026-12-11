package net.j40climb.florafauna.debug;

import net.j40climb.florafauna.Config;
import net.j40climb.florafauna.FloraFauna;
import net.j40climb.florafauna.common.block.mininganchor.pod.AbstractStoragePodBlockEntity;
import net.j40climb.florafauna.common.block.mininganchor.pod.PodContents;
import net.j40climb.florafauna.common.block.mobbarrier.data.MobBarrierConfig;
import net.j40climb.florafauna.common.mobsymbiote.fear.FearData;
import net.j40climb.florafauna.common.mobsymbiote.fear.FearState;
import net.j40climb.florafauna.common.mobsymbiote.irongarden.IronGardenActivity;
import net.j40climb.florafauna.common.mobsymbiote.irongarden.IronGardenData;
import net.j40climb.florafauna.common.mobsymbiote.irongarden.IronGardenHelper;
import net.j40climb.florafauna.common.mobsymbiote.irongarden.IronGardenState;
import net.j40climb.florafauna.common.mobsymbiote.MobSymbioteData;
import net.j40climb.florafauna.common.block.mininganchor.AnchorFillState;
import net.j40climb.florafauna.common.symbiote.abilities.SymbiotePassiveStats;
import net.j40climb.florafauna.common.symbiote.data.PlayerSymbioteData;
import net.j40climb.florafauna.common.symbiote.data.SymbioteData;
import net.j40climb.florafauna.common.symbiote.onboarding.SymbioteOnboarding;
import net.j40climb.florafauna.setup.FloraFaunaRegistry;
import net.j40climb.florafauna.common.block.mobbarrier.MobBarrierBlockEntity;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
//? if neoforge {
import net.neoforged.fml.InterModComms;
import net.neoforged.fml.event.lifecycle.InterModProcessEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
//? if >=26.4 {
/*import net.neoforged.neoforge.client.gui.HudLayer;
*///?} else {
import net.neoforged.neoforge.client.gui.GuiLayer;
//?}
//?}
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;

/**
 * Debug overlay that displays symbiote state information on screen.
 * Toggle with /florafauna debug.
 */
public class DebugOverlay
//? if neoforge {
        //? if >=26.4 {
        /*implements HudLayer
        *///?} else {
        implements GuiLayer
        //?}
//?}
{
    public static final Identifier LAYER_ID = Identifier.fromNamespaceAndPath(FloraFauna.MOD_ID, "symbiote_debug");

    private static BiConsumer<ItemStack, List<String>> hammerDiagnostics;

    /** Native loader adapters install the optional provider using only game and JDK types. */
    public static void setHammerDiagnostics(BiConsumer<ItemStack, List<String>> provider) {
        hammerDiagnostics = provider;
    }

//? if neoforge {
    @SuppressWarnings("unchecked") // The matching Hammer sender and message ID define the callback's argument types.
    public static void receiveHammerDiagnostics(InterModProcessEvent event) {
        InterModComms.getMessages(FloraFauna.MOD_ID, "hammer_tool_diagnostics"::equals)
                .filter(message -> message.senderModId().equals("hammer"))
                .map(message -> message.messageSupplier().get())
                .filter(BiConsumer.class::isInstance)
                .findFirst().ifPresent(callback -> hammerDiagnostics = (BiConsumer<ItemStack, List<String>>) callback);
    }


//?}
    // Auto-enable in dev environment for convenience
    //? if neoforge {
    private static boolean enabled = !FMLEnvironment.isProduction();
    //?} else {
    /*private static boolean enabled = net.fabricmc.loader.api.FabricLoader.getInstance().isDevelopmentEnvironment();
    *///?}

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    public static void toggle() {
        setEnabled(!enabled);
    }

    /**
     * Registers the GUI layer. Called from FloraFauna mod event bus.
     */
//? if neoforge {
    public static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(LAYER_ID, new DebugOverlay());
    }


//?}
    // Simple record to hold a line of text with its color
    private record DebugLine(String text, int color) {}

    //? if neoforge {
    @Override
    //?}
    //? if >=26.4 {
    /*public void render(GuiGraphicsExtractor guiGraphics) {
    *///?} else {
    public void render(GuiGraphicsExtractor guiGraphics, DeltaTracker deltaTracker) {
    //?}
        if (!enabled) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }

        Font font = mc.font;

        // Colors
        int color = 0xFFF0F0F0; // Very bright gray
        int headerColor = 0xFFCB8AFF; // Bright purple
        int valueColor = 0xFFFFFFFF; // White
        int enabledColor = 0xFF55FF77; // Bright green
        int disabledColor = 0xFFFF7777; // Bright red
        int bgColor = 0xE0080808; // Near black, 88% opaque

        // Build all lines first
        List<DebugLine> lines = new ArrayList<>();
        buildDebugLines(lines, player, color, headerColor, valueColor, enabledColor, disabledColor);

        // Calculate dimensions
        int lineHeight = 10;
        int padding = 4;
        int x = 10;
        int y = 10;

        // Calculate max width based on actual text
        int maxWidth = 0;
        for (DebugLine line : lines) {
            int width = font.width(line.text());
            if (width > maxWidth) {
                maxWidth = width;
            }
        }
        maxWidth += padding * 2;

        int totalHeight = lines.size() * lineHeight + padding;

        // Scale to half size for compact display
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().scale(0.5f, 0.5f);

        // Draw background (sized to fit content)
        guiGraphics.fill(x - padding, y - padding, x + maxWidth, y + totalHeight, bgColor);

        // Draw all lines
        for (DebugLine line : lines) {
            guiGraphics.text(font, line.text(), x, y, line.color(), false);
            y += lineHeight;
        }

        guiGraphics.pose().popMatrix();
    }

    /**
     * Builds all debug lines with their colors.
     */
    private void buildDebugLines(List<DebugLine> lines, LocalPlayer player,
                                  int color, int headerColor, int valueColor,
                                  int enabledColor, int disabledColor) {
        PlayerSymbioteData data = net.j40climb.florafauna.platform.AttachmentAccess.get(player, FloraFaunaRegistry.PLAYER_SYMBIOTE_DATA);

        // Header
        lines.add(new DebugLine("=== Symbiote Debug ===", headerColor));

        // Symbiote State section
        lines.add(new DebugLine("State: " + data.symbioteState().getSerializedName(), valueColor));

        if (data.symbioteState().isBonded()) {
            lines.add(new DebugLine("Bond Time: " + data.bondTime(), color));
            lines.add(new DebugLine("Tier: " + data.tier(), color));
            lines.add(new DebugLine("Abilities Active: " + (data.symbioteState().areAbilitiesActive() ? "Yes" : "No"),
                    data.symbioteState().areAbilitiesActive() ? enabledColor : disabledColor));
            buildAbilityLines(lines, player, data, color, enabledColor);
        }

        // Cocoon State section
        lines.add(new DebugLine("--- Cocoon State ---", headerColor));
        lines.add(new DebugLine("Bindable: " + formatBool(data.symbioteBindable()), data.symbioteBindable() ? enabledColor : color));
        lines.add(new DebugLine("Pollen: " + formatBool(data.pollenConsumedOnce()), color));
        lines.add(new DebugLine("Cocoon Set: " + formatBool(data.cocoonSpawnSetOnce()), color));
        lines.add(new DebugLine("Cocoon: " + formatPosAndDim(data.cocoonSpawnPos(), data.cocoonSpawnDim()), color));
        lines.add(new DebugLine("Prev Bed: " + formatPosAndDim(data.previousBedSpawnPos(), data.previousBedSpawnDim()), color));

        // Restoration Husk section
        lines.add(new DebugLine("--- Restoration Husk ---", headerColor));
        lines.add(new DebugLine("Active: " + formatBool(data.restorationHuskActive()), data.restorationHuskActive() ? enabledColor : color));
        lines.add(new DebugLine("Pos: " + formatPosAndDim(data.restorationHuskPos(), data.restorationHuskDim()), color));

        // Mining Anchor section
        lines.add(new DebugLine("--- Mining Anchor ---", headerColor));
        boolean hasBound = data.hasAnchorBound();
        lines.add(new DebugLine("Bound: " + formatBool(hasBound), hasBound ? enabledColor : color));
        lines.add(new DebugLine("Anchor: " + formatPosAndDim(data.boundAnchorPos(), data.boundAnchorDim()), color));
        lines.add(new DebugLine("Waypoint: " + formatPosAndDim(data.activeWaypointAnchorPos(), data.activeWaypointAnchorDim()), color));
        lines.add(new DebugLine("Fill State: " + formatFillState(data.lastAnnouncedFillState()),
                getFillStateColor(data.lastAnnouncedFillState())));

        // Held Item section
        ItemStack heldItem = player.getMainHandItem();
        if (!heldItem.isEmpty()) {
            lines.add(new DebugLine("--- Held Item ---", headerColor));
            lines.add(new DebugLine("Item: " + heldItem.getHoverName().getString(), valueColor));

            List<String> componentLines = getModDataComponentLines(heldItem);
            if (componentLines.isEmpty()) {
                lines.add(new DebugLine("No mod components", color));
            } else {
                for (String line : componentLines) {
                    lines.add(new DebugLine(line, color));
                }
            }
        }

        // Targeted Entity or Block section
        buildTargetedEntityOrBlockLines(lines, player, color, headerColor, valueColor, enabledColor, disabledColor);
    }

    private static void buildAbilityLines(List<DebugLine> lines, LocalPlayer player, PlayerSymbioteData data,
                                          int color, int enabledColor) {
        boolean active = data.symbioteState().areAbilitiesActive();
        var progress = net.j40climb.florafauna.platform.AttachmentAccess.get(player, FloraFaunaRegistry.SYMBIOTE_PROGRESS_ATTACHMENT);

        String dash = data.dash() ? "unlocked" : "sprint-jump "
                + Math.max(1, SymbioteOnboarding.DASH_JUMPS_REQUIRED - SymbioteOnboarding.sprintJumpCount(progress))
                + " more times";
        lines.add(new DebugLine("  Dash: " + dash, active && data.dash() ? enabledColor : color));
        String feather = data.featherFalling() ? "negates fall damage" : "survive "
                + Math.max(1, SymbioteOnboarding.FALLS_REQUIRED - SymbioteOnboarding.damagingLandingCount(progress))
                + " more damaging falls";
        lines.add(new DebugLine("  Feather Falling: " + feather, active && data.featherFalling() ? enabledColor : color));

        int speedLevel = data.speedLevel();
        int speedPercent = speedPercent(speedLevel);
        String speed = speedLevel == 0 ? "off" : "+" + speedPercent + "% movement speed" + (active ? "" : " (inactive)");
        lines.add(new DebugLine("  Speed: " + speed, active && speedLevel > 0 ? enabledColor : color));
        if (speedLevel < SymbioteData.MAX_SPEED_LEVEL) {
            int goal = speedLevel == 0 ? SymbioteOnboarding.SPEED_ONE_CM : SymbioteOnboarding.SPEED_TWO_CM;
            int remainingCm = Math.max(1, goal - SymbioteOnboarding.sprintDistanceCm(progress));
            int remainingBlocks = (remainingCm + 99) / 100;
            lines.add(new DebugLine("    Sprint " + remainingBlocks + " more blocks for +"
                    + speedPercent(speedLevel + 1) + "% total", color));
        }

        int jumpLevel = data.jumpBoost();
        if (jumpLevel > 0) {
            String bonus = String.format(Locale.ROOT, "+%.2f jump velocity", SymbiotePassiveStats.jumpBonus(jumpLevel));
            lines.add(new DebugLine("  Jump " + jumpLevel + ": " + bonus + (active ? "" : " (inactive)"),
                    active ? enabledColor : color));
            lines.add(new DebugLine("    Survival max: level 1", color));
            return;
        }

        int jumpsLeft = Math.max(0, SymbioteOnboarding.JUMPS_REQUIRED - SymbioteOnboarding.jumpCount(progress));
        int biomesLeft = Math.max(0, SymbioteOnboarding.BIOMES_REQUIRED - SymbioteOnboarding.jumpBiomeCount(progress));
        String nextBonus = String.format(Locale.ROOT, "+%.2f jump velocity", SymbiotePassiveStats.jumpBonus(1));
        lines.add(new DebugLine("  Jump: off (next: " + nextBonus + ")", color));
        if (jumpsLeft > 0) {
            lines.add(new DebugLine("    Ground jumps remaining: " + jumpsLeft, color));
        }
        if (biomesLeft > 0) {
            lines.add(new DebugLine("    Jump in " + biomesLeft + " new " + (biomesLeft == 1 ? "biome" : "biomes"), color));
        }
        if (jumpsLeft == 0 && biomesLeft == 0) {
            lines.add(new DebugLine("    Jump once while the bond is active", color));
        }
    }

    private static int speedPercent(int level) {
        return (int) Math.round(SymbiotePassiveStats.speedBonus(level) * 100);
    }

    /**
     * Builds debug lines for the entity or block the player is currently looking at.
     * Prioritizes entities over blocks.
     */
    private void buildTargetedEntityOrBlockLines(List<DebugLine> lines, LocalPlayer player,
                                                  int color, int headerColor, int valueColor,
                                                  int enabledColor, int disabledColor) {
        Minecraft mc = Minecraft.getInstance();

        // First check for entity hit (crosshairPickEntity is the entity under crosshair)
        Entity targetEntity = mc.crosshairPickEntity;
        if (targetEntity != null) {
            buildTargetedEntityLines(lines, targetEntity, player, color, headerColor, valueColor, enabledColor, disabledColor);
            return;
        }

        // Fall back to block hit
        HitResult hitResult = mc.hitResult;
        if (hitResult != null && hitResult.getType() == HitResult.Type.BLOCK) {
            buildTargetedBlockLines(lines, player, color, headerColor, valueColor);
        }
    }

    /**
     * Builds debug lines for a targeted entity.
     */
    private void buildTargetedEntityLines(List<DebugLine> lines, Entity entity, LocalPlayer player,
                                           int color, int headerColor, int valueColor,
                                           int enabledColor, int disabledColor) {
        lines.add(new DebugLine("--- Targeted Entity ---", headerColor));
        lines.add(new DebugLine("Entity: " + entity.getName().getString(), valueColor));
        lines.add(new DebugLine("Type: " + entity.getType().toShortString(), color));
        lines.add(new DebugLine("ID: " + entity.getId(), color));

        // Only show FloraFauna data for Mob entities
        if (!(entity instanceof Mob mob)) {
            return;
        }

        long currentTick = player.level().getGameTime();

        // Check for MobSymbiote data
        if (net.j40climb.florafauna.platform.AttachmentAccess.has(mob, FloraFaunaRegistry.MOB_SYMBIOTE_DATA)) {
            MobSymbioteData symbioteData = net.j40climb.florafauna.platform.AttachmentAccess.get(mob, FloraFaunaRegistry.MOB_SYMBIOTE_DATA);
            if (symbioteData.hasMobSymbiote()) {
                lines.add(new DebugLine("-- MobSymbiote --", headerColor));
                lines.add(new DebugLine("Level: " + symbioteData.mobSymbioteLevel(), enabledColor));

                // Show release immunity if active
                if (symbioteData.hasReleaseImmunity(currentTick)) {
                    long immunityRemaining = symbioteData.recentlyReleasedUntil() - currentTick;
                    lines.add(new DebugLine("Capture Immune: " + formatTicks(immunityRemaining), disabledColor));
                }
            } else {
                lines.add(new DebugLine("MobSymbiote: None", color));
            }
        }

        // Check for Fear data
        if (net.j40climb.florafauna.platform.AttachmentAccess.has(mob, FloraFaunaRegistry.FEAR_DATA)) {
            FearData fearData = net.j40climb.florafauna.platform.AttachmentAccess.get(mob, FloraFaunaRegistry.FEAR_DATA);
            FearState state = fearData.fearState();

            lines.add(new DebugLine("-- Fear State --", headerColor));
            lines.add(new DebugLine("State: " + state.name(), getFearStateColor(state)));

            long ticksInState = fearData.getTicksInState(currentTick);
            lines.add(new DebugLine("In State: " + formatTicks(ticksInState), color));

            // Show state-specific timing
            switch (state) {
                case PANICKED -> {
                    long ticksUntilLeak = Config.panicDurationForLeak - ticksInState;
                    if (ticksUntilLeak > 0) {
                        lines.add(new DebugLine("Until LEAK: " + formatTicks(ticksUntilLeak), 0xFFFFAA00));
                    } else {
                        lines.add(new DebugLine("LEAK imminent!", 0xFFFF5555));
                    }
                }
                case EXHAUSTED -> {
                    long ticksUntilCalm = Config.exhaustedCooldownTicks - ticksInState;
                    if (ticksUntilCalm > 0) {
                        lines.add(new DebugLine("Until CALM: " + formatTicks(ticksUntilCalm), 0xFF55FFFF));
                    } else {
                        lines.add(new DebugLine("CALM soon", 0xFF55FF77));
                    }
                }
                case CALM -> {
                    // Nothing special to show
                }
                case LEAK, OVERSTRESS -> {
                    // Transient states, just show current
                }
            }

            // Show leak count
            int leakCount = fearData.leakCountSinceCooldown();
            if (leakCount > 0) {
                int remaining = Config.maxLeaksBeforeOverstress - leakCount;
                int leakColor = remaining <= 1 ? 0xFFFF5555 : (remaining <= 2 ? 0xFFFFAA00 : color);
                lines.add(new DebugLine("Leaks: " + leakCount + "/" + Config.maxLeaksBeforeOverstress, leakColor));
            }

            // Show fear source if present
            fearData.getFearSourcePos().ifPresent(pos ->
                    lines.add(new DebugLine("Fear Source: " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ(), color)));
        }

        // Check for Iron Garden data (Iron Golems only)
        if (mob instanceof IronGolem golem && net.j40climb.florafauna.platform.AttachmentAccess.has(mob, FloraFaunaRegistry.IRON_GARDEN_DATA)) {
            IronGardenData gardenData = net.j40climb.florafauna.platform.AttachmentAccess.get(mob, FloraFaunaRegistry.IRON_GARDEN_DATA);
            IronGardenState state = gardenData.ironGardenState();

            // Only show if the golem is bonded (participating in iron garden)
            if (state != IronGardenState.UNBONDED) {
                lines.add(new DebugLine("-- Iron Garden --", headerColor));
                lines.add(new DebugLine("State: " + state.name(), getIronGardenStateColor(state)));

                // Show current activity (synced from server via IronGardenData)
                String activity = gardenData.activity().getDisplayName();
                lines.add(new DebugLine("Activity: " + activity, getActivityColor(gardenData.activity())));

                long ticksInState = gardenData.getTicksInState(currentTick);
                lines.add(new DebugLine("In State: " + formatTicks(ticksInState), color));

                // Show time until calm for BONDED_NOT_CALM
                if (state == IronGardenState.BONDED_NOT_CALM) {
                    long ticksUntilCalm = IronGardenHelper.getTicksUntilCalm(golem, currentTick);
                    if (ticksUntilCalm > 0) {
                        lines.add(new DebugLine("Until CALM: " + formatTicks(ticksUntilCalm), 0xFFFFAA00));
                    } else {
                        lines.add(new DebugLine("Ready to garden!", 0xFF55FF77));
                    }
                }

                // A calm golem can alternate between planting and harvesting.
                if (state == IronGardenState.CALM && gardenData.activity() == IronGardenActivity.PLANTING) {
                    lines.add(new DebugLine("Plants: " + gardenData.plantsThisPhase() + "/" + Config.ironGardenMaxPlantsPerPhase, color));
                } else if (state == IronGardenState.CALM && gardenData.activity() == IronGardenActivity.HARVESTING) {
                    lines.add(new DebugLine("Harvests: " + gardenData.harvestsThisPhase() + "/" + Config.ironGardenMaxHarvestsPerPhase, color));
                }

                // Show carried poppies
                if (gardenData.carriedPoppies() > 0) {
                    lines.add(new DebugLine("Carrying: " + gardenData.carriedPoppies() + "/" + IronGardenData.MAX_CARRIED_POPPIES + " poppies", 0xFF55FFFF));
                }

                // Show garden center
                gardenData.getGardenCenter().ifPresent(pos ->
                        lines.add(new DebugLine("Garden: " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ(), color)));

                // Show remembered storage
                gardenData.getStorage().ifPresent(pos ->
                        lines.add(new DebugLine("Storage: " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ(), color)));

                // Count nearby ferric poppies
                int poppyCount = IronGardenHelper.countFerricPoppies(golem);
                lines.add(new DebugLine("Poppies: " + poppyCount, poppyCount > 0 ? enabledColor : color));
            }
        }
    }

    /**
     * Builds debug lines for the block the player is currently looking at.
     */
    private void buildTargetedBlockLines(List<DebugLine> lines, LocalPlayer player,
                                          int color, int headerColor, int valueColor) {
        Minecraft mc = Minecraft.getInstance();
        HitResult hitResult = mc.hitResult;

        if (hitResult == null || hitResult.getType() != HitResult.Type.BLOCK) {
            return;
        }

        BlockHitResult blockHit = (BlockHitResult) hitResult;
        BlockPos pos = blockHit.getBlockPos();
        Level level = player.level();
        BlockState blockState = level.getBlockState(pos);

        // Check if this is a FloraFauna block by checking the item form for our components
        ItemStack blockItem = new ItemStack(blockState.getBlock());
        List<String> componentLines = getModDataComponentLines(blockItem);

        // Check for FloraFauna block entities
        BlockEntity blockEntity = level.getBlockEntity(pos);
        List<String> blockLines = blockEntity != null ? getBlockEntityDebugLines(blockEntity) : List.of();

        // Only show section if there's something to display
        if (!componentLines.isEmpty() || !blockLines.isEmpty()) {
            lines.add(new DebugLine("--- Targeted Block ---", headerColor));
            lines.add(new DebugLine("Block: " + blockState.getBlock().getName().getString(), valueColor));
            lines.add(new DebugLine("Pos: " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ(), valueColor));

            // Show item-form data components
            for (String line : componentLines) {
                lines.add(new DebugLine(line, color));
            }

            // Show block entity specific data
            for (String line : blockLines) {
                lines.add(new DebugLine(line, color));
            }
        }
    }

    /**
     * Gets debug lines for FloraFauna block entities.
     */
    private List<String> getBlockEntityDebugLines(BlockEntity blockEntity) {
        List<String> lines = new ArrayList<>();

        if (blockEntity instanceof MobBarrierBlockEntity mobBarrierBE) {
            MobBarrierConfig config = mobBarrierBE.getConfig();
            lines.add("Mob Barrier Block:");
            if (config.entityIds().isEmpty() && config.entityTags().isEmpty()) {
                lines.add("  (no entities configured)");
            } else {
                for (String id : config.entityIds()) {
                    lines.add("  ID: " + id);
                }
                for (String tag : config.entityTags()) {
                    lines.add("  Tag: " + tag);
                }
            }
        }

        if (blockEntity instanceof AbstractStoragePodBlockEntity podBE) {
            lines.add("Storage Pod:");
            if (podBE.isEmpty()) {
                lines.add("  (empty)");
            } else {
                lines.add("  Total: " + podBE.getStoredCount() + " items");
                for (ItemStack item : podBE.getBuffer().getContentsForDrop()) {
                    lines.add("  " + item.getHoverName().getString() + " x" + item.getCount());
                }
            }
        }

        return lines;
    }

    /**
     * Gets debug lines for all FloraFauna data components on the given item.
     */
    public static List<String> getModDataComponentLines(ItemStack stack) {
        List<String> lines = new ArrayList<>();
        if (hammerDiagnostics != null) hammerDiagnostics.accept(stack, lines);

        // Check each FloraFauna data component
        if (stack.has(FloraFaunaRegistry.SYMBIOTE_DATA.get())) {
            SymbioteData symbioteData = stack.get(FloraFaunaRegistry.SYMBIOTE_DATA.get());
            if (symbioteData != null) {
                lines.add("Symbiote: bonded=" + symbioteData.bonded() + ", tier=" + symbioteData.tier());
            }
        }

        if (stack.has(FloraFaunaRegistry.SYMBIOTE_PROGRESS.get())) {
            lines.add("Symbiote Progress: Present");
        }

        if (stack.has(FloraFaunaRegistry.MOB_BARRIER_CONFIG.get())) {
            MobBarrierConfig config = stack.get(FloraFaunaRegistry.MOB_BARRIER_CONFIG.get());
            if (config != null) {
                lines.add("Mob Barrier Config:");
                if (config.entityIds().isEmpty() && config.entityTags().isEmpty()) {
                    lines.add("  (no entities)");
                } else {
                    for (String id : config.entityIds()) {
                        lines.add("  ID: " + id);
                    }
                    for (String tag : config.entityTags()) {
                        lines.add("  Tag: " + tag);
                    }
                }
            }
        }

        if (stack.has(FloraFaunaRegistry.POD_CONTENTS.get())) {
            PodContents contents = stack.get(FloraFaunaRegistry.POD_CONTENTS.get());
            if (contents != null && !contents.isEmpty()) {
                lines.add("Pod Contents: " + contents.getItemCount() + " items");
                // Show item types with counts
                for (ItemStack item : contents.items()) {
                    lines.add("  " + item.getHoverName().getString() + " x" + item.getCount());
                }
            } else {
                lines.add("Pod Contents: Empty");
            }
        }

        return lines;
    }

    private static String formatBool(boolean value) {
        return value ? "Yes" : "No";
    }

    private static String formatPosAndDim(@Nullable BlockPos pos, @Nullable ResourceKey<Level> dim) {
        if (pos == null || dim == null) {
            return "None";
        }
        String dimName = dim.identifier().getPath();
        return String.format("%d,%d,%d (%s)", pos.getX(), pos.getY(), pos.getZ(), dimName);
    }

    private static String formatFillState(AnchorFillState state) {
        return switch (state) {
            case NORMAL -> "Normal (<75%)";
            case WARNING -> "Warning (>=75%)";
            case FULL -> "Full (100%)";
        };
    }

    private static int getFillStateColor(AnchorFillState state) {
        return switch (state) {
            case NORMAL -> 0xFF55FF77;   // Green
            case WARNING -> 0xFFFFAA00;  // Orange
            case FULL -> 0xFFFF5555;     // Red
        };
    }

    /**
     * Formats ticks as a human-readable time string.
     * Shows seconds with one decimal place, or just ticks if under 1 second.
     */
    private static String formatTicks(long ticks) {
        if (ticks < 0) {
            return "0t";
        }
        if (ticks < 20) {
            return ticks + "t";
        }
        double seconds = ticks / 20.0;
        if (seconds < 60) {
            return String.format("%.1fs", seconds);
        }
        int mins = (int) (seconds / 60);
        double secs = seconds % 60;
        return String.format("%dm %.0fs", mins, secs);
    }

    /**
     * Gets the display color for a fear state.
     */
    private static int getFearStateColor(FearState state) {
        return switch (state) {
            case CALM -> 0xFF55FF77;       // Green
            case PANICKED -> 0xFFFFAA00;   // Orange
            case LEAK -> 0xFFFF55FF;       // Magenta
            case EXHAUSTED -> 0xFF55FFFF;  // Cyan
            case OVERSTRESS -> 0xFFFF5555; // Red
        };
    }

    /**
     * Gets the display color for an iron garden state.
     */
    private static int getIronGardenStateColor(IronGardenState state) {
        return switch (state) {
            case UNBONDED -> 0xFFAAAAAA;        // Gray
            case BONDED_NOT_CALM -> 0xFFFFAA00; // Orange
            case CALM -> 0xFF55FF77;             // Green
        };
    }

    /**
     * Gets the display color for an iron garden activity.
     */
    private static int getActivityColor(IronGardenActivity activity) {
        return switch (activity) {
            case IDLE -> 0xFFAAAAAA;        // Gray
            case WANDERING -> 0xFF55FFFF;   // Cyan
            case PLANTING -> 0xFF55FF77;    // Green
            case HARVESTING -> 0xFFFFFF55;  // Yellow
            case DEPOSITING -> 0xFFFF55FF;  // Magenta
        };
    }
}
