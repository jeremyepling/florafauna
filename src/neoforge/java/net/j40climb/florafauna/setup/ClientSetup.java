package net.j40climb.florafauna.setup;

import com.google.common.reflect.TypeToken;
import net.minecraft.client.renderer.entity.SpiderRenderer;
import net.minecraft.world.entity.monster.spider.Spider;
//? if >1.21.1 {
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
//?}

import com.mojang.blaze3d.platform.InputConstants;
import net.j40climb.florafauna.FloraFauna;
import net.j40climb.florafauna.common.block.cocoonchamber.CocoonChamberScreen;
import net.j40climb.florafauna.common.block.cocoonchamber.networking.OpenCocoonScreenPayload;
import net.j40climb.florafauna.debug.DebugOverlay;
import net.j40climb.florafauna.common.block.containmentchamber.ContainmentChamberScreen;
import net.j40climb.florafauna.common.entity.gecko.GeckoModel;
import net.j40climb.florafauna.common.entity.lizard.LizardModel;
import net.j40climb.florafauna.common.entity.gecko.GeckoRenderer;
import net.j40climb.florafauna.common.entity.lizard.LizardRenderer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.j40climb.florafauna.common.block.slimegrate.SlimeSplitLayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
//? if <26.4 {
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
//?} else {
/*import net.j40climb.florafauna.common.entity.gecko.GeckoEntity;
import net.j40climb.florafauna.common.entity.lizard.LizardEntity;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.gui.screens.MenuScreens;
import net.j40climb.florafauna.common.block.containmentchamber.ContainmentChamberMenu;
import net.neoforged.neoforge.registries.RegisterEvent;
*///?}
import net.neoforged.neoforge.client.gui.GuiLayer;
//? if >1.21.1 {
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
//?}
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.util.Lazy;

/**
 * Handles all client-side initialization: renderers, screens, key bindings, GUI layers.
 * Call init() from main mod class to register listeners on the mod event bus.
 * Only runs on client. Never loaded on server.
 */
public class ClientSetup {

    // ==================== KEY MAPPINGS ====================

//? if >1.21.1 {
    public static final KeyMapping.Category KEY_CATEGORY = new KeyMapping.Category(
            Identifier.fromNamespaceAndPath("florafauna", "key-category"));
//?} else {
/*    public static final String KEY_CATEGORY = "key.category.florafauna.key-category";
*///?}

    public static final Lazy<KeyMapping> DASH_KEY = Lazy.of(() -> new KeyMapping(
            "key.florafauna.dash",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.MOUSE,
            InputConstants.MOUSE_BUTTON_4,
            KEY_CATEGORY
    ));

    public static final Lazy<KeyMapping> MOB_BARRIER_CONFIG_KEY = Lazy.of(() -> new KeyMapping(
            "key.florafauna.mob_barrier_config",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            InputConstants.KEY_B,
            KEY_CATEGORY
    ));

    public static final Lazy<KeyMapping> NOCLIP_KEY = Lazy.of(() -> new KeyMapping(
            "key.florafauna.noclip",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            InputConstants.KEY_N,
            KEY_CATEGORY
    ));

    public static void sendToServer(net.minecraft.network.protocol.common.custom.CustomPacketPayload payload) {
        net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(payload);
    }

    // ==================== GUI LAYERS ====================

    public static final Identifier SYMBIOTE_DEBUG_LAYER_ID = Identifier.fromNamespaceAndPath(
            FloraFauna.MOD_ID, "symbiote_debug");

    // ==================== INITIALIZATION ====================

    /**
     * Registers all client-side event listeners on the mod event bus.
     * Call this from the main mod class.
     */
    public static void init(IEventBus modEventBus) {
        modEventBus.addListener(ClientSetup::registerLayers);
        //? if <26.4 {
        modEventBus.addListener(ClientSetup::registerRenderers);
        //?} else {
        /*modEventBus.addListener(ClientSetup::registerClientEntries);
        *///?}
//? if >1.21.1 {
        modEventBus.addListener(SlimeSplitLayer::addLayer);
//?}
//? if >1.21.1 {
        modEventBus.addListener(SlimeSplitLayer::registerState);
//?}
//? if >1.21.1 {
        modEventBus.addListener(ClientSetup::registerSilkPose);
//?}
        //? if <26.4 {
        modEventBus.addListener(ClientSetup::registerScreens);
        //?}
//? if >1.21.1 {
        modEventBus.addListener(ClientSetup::registerPayloads);
//?}
        modEventBus.addListener(ClientSetup::registerKeyBindings);
        modEventBus.addListener(ClientSetup::registerGuiLayers);
        modEventBus.addListener(DebugOverlay::receiveHammerDiagnostics);
    }

    private static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(GeckoModel.GECKO, GeckoModel::createBodyLayer);
        event.registerLayerDefinition(LizardModel.LIZARD, LizardModel::createBodyLayer);
    }

    // ==================== EVENT HANDLERS ====================

//? if >1.21.1 {
    private static void registerSilkPose(RegisterRenderStateModifiersEvent event) {
        event.registerEntityModifier(new TypeToken<SpiderRenderer<Spider>>() {}, (spider, state) -> {
            if (net.j40climb.florafauna.platform.AttachmentAccess.has(spider, FloraFaunaRegistry.SILK_HANGING) && net.j40climb.florafauna.platform.AttachmentAccess.get(spider, FloraFaunaRegistry.SILK_HANGING)) state.isUpsideDown = true;
        });
    }
//?}

//? if >1.21.1 {
    private static void registerPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(OpenCocoonScreenPayload.TYPE, (data, context) ->
                Minecraft.getInstance().setScreen(new CocoonChamberScreen(data.chamberPos())));
    }
//?}

    /**
     * Client setup: register entity renderers.
     */
    //? if <=1.21.1 {
    /*static void openCocoon(OpenCocoonScreenPayload data) {
        Minecraft.getInstance().setScreen(new CocoonChamberScreen(data.chamberPos()));
    }
    *///?}
    //? if <26.4 {
    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(FloraFaunaRegistry.GECKO.get(), GeckoRenderer::new);
        event.registerEntityRenderer(FloraFaunaRegistry.LIZARD.get(), LizardRenderer::new);
    }
    //?}

    /**
     * Register menu screens.
     */
    //? if <26.4 {
    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(FloraFaunaRegistry.CONTAINMENT_CHAMBER_MENU.get(), ContainmentChamberScreen::new);
    }
    //?} else {
    /*private static void registerClientEntries(RegisterEvent event) {
        event.register(ClientRegistries.ENTITY_RENDERER, entries -> {
            entries.register(FloraFaunaRegistry.GECKO_KEY.identifier(), (EntityRendererProvider<GeckoEntity>) GeckoRenderer::new);
            entries.register(FloraFaunaRegistry.LIZARD_KEY.identifier(), (EntityRendererProvider<LizardEntity>) LizardRenderer::new);
        });
        event.register(ClientRegistries.MENU_SCREEN, entries -> entries.register(
                FloraFaunaRegistry.CONTAINMENT_CHAMBER_MENU_ID,
                (MenuScreens.ScreenConstructor<ContainmentChamberMenu, ContainmentChamberScreen>) ContainmentChamberScreen::new));
    }
    *///?}

    /**
     * Register key bindings.
     */
    private static void registerKeyBindings(RegisterKeyMappingsEvent event) {
//? if >1.21.1 {
        event.registerCategory(KEY_CATEGORY);
//?}

        event.register(DASH_KEY.get());
        event.register(MOB_BARRIER_CONFIG_KEY.get());
        event.register(NOCLIP_KEY.get());
    }

    /**
     * Register GUI layers (HUD overlays).
     */
    private static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(SYMBIOTE_DEBUG_LAYER_ID, (GuiLayer) new DebugOverlay());
    }
}
