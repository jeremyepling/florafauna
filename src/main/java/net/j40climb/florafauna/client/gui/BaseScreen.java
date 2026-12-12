package net.j40climb.florafauna.client.gui;

import net.j40climb.florafauna.FloraFauna;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
//? if >1.21.1 {
import net.minecraft.client.renderer.RenderPipelines;
//?}
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Base class for screens WITHOUT inventory slots (buttons, config, text input, etc.).
 * Uses the standard 176x166 Minecraft GUI texture format.
 * <p>
 * <h2>When to use BaseScreen vs BaseContainerScreen:</h2>
 * <ul>
 *   <li><b>BaseScreen</b> - Button-only GUIs, config screens, text editors. No item slots.
 *       Opens directly via {@code Minecraft.getInstance().setScreen(new MyScreen())}.
 *       Examples: Sign editing, Book editing, Command Block, MobBarrierConfigScreen.</li>
 *   <li><b>BaseContainerScreen</b> - GUIs with inventory slots that need server sync.
 *       Opens via Menu system ({@code player.openMenu()}). Requires a Menu class.
 *       Examples: Chests, Furnaces, Crafting Tables, ContainmentChamberScreen.</li>
 * </ul>
 * <p>
 * The Menu system exists for <b>slot synchronization</b>. If you have no slots, use BaseScreen
 * and handle server communication via custom network packets - it's simpler and follows
 * vanilla Minecraft patterns.
 * <p>
 * Subclasses must implement:
 * <ul>
 *   <li>{@link #initContent()} - Add widgets (buttons, text fields)</li>
 *   <li>{@link #renderContent} - Render custom content</li>
 * </ul>
 *
 * @see BaseContainerScreen for screens WITH inventory slots
 * @see BaseContainerMenu for menus WITH player inventory slots
 */
public abstract class BaseScreen extends Screen {
    // Default GUI texture with empty top area
    protected static final Identifier DEFAULT_GUI_TEXTURE =
            Identifier.fromNamespaceAndPath(FloraFauna.MOD_ID, "textures/gui/base_gui.png");



    // Standard Minecraft GUI dimensions
    protected static final int IMAGE_WIDTH = 176;
    protected static final int IMAGE_HEIGHT = 166;

    // Content area bounds (area above inventory for custom content)
    protected static final int CONTENT_X = 8;
    protected static final int CONTENT_Y = 18;
    protected static final int CONTENT_WIDTH = 160;
    protected static final int CONTENT_HEIGHT = 166; // Space between title and inventory

    // Title positioning
    protected static final int TITLE_Y = 6;

    // GUI texture to use (can be overridden by subclass)
    protected final Identifier guiTexture;

    // GUI position (calculated in init)
    protected int leftPos;
    protected int topPos;

    /**
     * Creates a screen with the default GUI texture.
     *
     * @param title the screen title
     */
    protected BaseScreen(Component title) {
        this(title, DEFAULT_GUI_TEXTURE);
    }

    /**
     * Creates a screen with a custom GUI texture.
     *
     * @param title the screen title
     * @param guiTexture the texture to use (should be 176x166 with standard slot layout)
     */
    protected BaseScreen(Component title, Identifier guiTexture) {
        super(title);
        this.guiTexture = guiTexture;
    }

    @Override
    protected void init() {
        super.init();

        // Center the GUI on screen
        this.leftPos = (this.width - IMAGE_WIDTH) / 2;
        this.topPos = (this.height - IMAGE_HEIGHT) / 2;

        // Let subclasses add their widgets
        initContent();
    }

    /**
     * Called during init() to allow subclasses to add widgets and initialize content.
     * The leftPos and topPos are already calculated when this is called.
     */
    protected abstract void initContent();

    @Override
    //? if >=26.4 {
    /*public void extractBackground(GuiGraphicsExtractor guiGraphics) {
        super.extractBackground(guiGraphics);
    *///?} else {
    public void extractBackground(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(guiGraphics, mouseX, mouseY, partialTick);
    //?}

        // 2. Render the GUI texture
//? if >1.21.1 {
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, guiTexture, leftPos, topPos, 0, 0, IMAGE_WIDTH, IMAGE_HEIGHT, 256, 256);
//?} else {
/*        guiGraphics.blit(guiTexture, leftPos, topPos, 0, 0, IMAGE_WIDTH, IMAGE_HEIGHT, 256, 256);
*///?}
    }

    @Override
    //? if >=26.4 {
    /*public void extractRenderState(GuiGraphicsExtractor guiGraphics) {
        super.extractRenderState(guiGraphics);
        renderContent(guiGraphics, guiGraphics.mouseX(), guiGraphics.mouseY(), guiGraphics.partialTicks());
    *///?} else {
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        // 1. Render background and widgets
        super.extractRenderState(guiGraphics, mouseX, mouseY, partialTick);

        // 2. Let subclass render custom content (including title)
        renderContent(guiGraphics, mouseX, mouseY, partialTick);
    //?}
    }

    /**
     * Called during extractRenderState() to allow subclasses to render custom content in the content area.
     * This is called after the title but before the inventory.
     *
     * @param guiGraphics the graphics context
     * @param mouseX mouse X position
     * @param mouseY mouse Y position
     * @param partialTick partial tick time
     */
    protected abstract void renderContent(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick);

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /**
     * Gets the X position for content relative to the GUI.
     */
    protected int getContentX() {
        return leftPos + CONTENT_X;
    }

    /**
     * Gets the Y position for content relative to the GUI.
     */
    protected int getContentY() {
        return topPos + CONTENT_Y;
    }
}
