package me.starzebra.lwib.buttons;

import com.mojang.blaze3d.platform.InputConstants;
import me.starzebra.lwib.Lwib;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec2;
import org.joml.Matrix3x2fStack;
import org.jspecify.annotations.NonNull;

import java.awt.*;

public class InvButtonEditorScreen extends Screen {

    public static final Identifier INVENTORY = Identifier.withDefaultNamespace("textures/gui/container/inventory.png");

    private static final int IMAGE_WIDTH = 176;
    private static final int IMAGE_HEIGHT = 166;
    private static final int EDITOR_WIDTH = 120;
    private static final int EDITOR_BUTTON_WIDTH = 14;
    private static final int EDITOR_BUTTON_HEIGHT = 15;
    private static final int DEFAULT_BUTTON_COLOR = 0xFFFFFFFF;

    private int leftPos = (Lwib.mc.getWindow().getGuiScaledWidth() - IMAGE_WIDTH) / 2;
    private int topPos = (Lwib.mc.getWindow().getGuiScaledHeight() - IMAGE_HEIGHT) / 2;

    private EditBox commandBox;
    private Button deleteButton;
    private Button selectItemButton;
    private Button selectColorButton;
    private Vec2 newBtnPos;
    private InventoryButton selectedButton;

    private boolean dragging = false;
    private boolean dragPickupAttempted = false;
    private int oldX = 0;
    private int oldY = 0;

    public InvButtonEditorScreen() {
        super(Component.literal("Edit inventory buttons"));
    }

    @Override
    protected void init() {
        super.init();
        initEditor();
        updateScreen();
    }

    private void updateScreen() {
        leftPos = (Lwib.mc.getWindow().getGuiScaledWidth() - IMAGE_WIDTH) / 2;
        topPos = (Lwib.mc.getWindow().getGuiScaledHeight() - IMAGE_HEIGHT) / 2;

        for (InventoryButton button : Lwib.inventoryButtons) {
            positionButton(button);
        }

        selectedButton = null;
        newBtnPos = null;
        clearEditorControls();
        this.commandBox.setVisible(false);
    }

    private void positionButton(InventoryButton button) {
        int y = button.isBottomAnchored()
                ? topPos + IMAGE_HEIGHT + button.getOffsetY()
                : topPos + button.getOffsetY();
        button.setY(y);
        button.setX(leftPos + button.getOffsetX());
    }

    private InventoryButton getHoveredButtonOrNull(int x, int y) {
        for (InventoryButton button : Lwib.inventoryButtons) {
            if (button.isMarkedForDeletion()) continue;
            if (button.getRectangle().containsPoint(x, y)) {
                return button;
            }
        }
        return null;
    }

    private Button createEditorButton(Component message, Component tooltip, Button.OnPress onPress) {
        Button button = Button.builder(message, onPress)
                .bounds(0, 0, EDITOR_BUTTON_WIDTH, EDITOR_BUTTON_HEIGHT)
                .build();
        button.setTooltip(Tooltip.create(tooltip));
        return button;
    }

    private void clearEditorControls() {
        this.deleteButton = null;
        this.selectItemButton = null;
        this.selectColorButton = null;
    }

    private void initEditorControls() {
        initDeleteButton();
        initItemSelector();
        initColorPicker();
    }

    private void initDeleteButton() {
        this.deleteButton = createEditorButton(
                Component.literal("D").withColor(Color.RED.getRGB()),
                Component.literal("Delete this button").withColor(Color.RED.getRGB()),
                _ -> deleteSelectedButton()
        );
    }

    private void deleteSelectedButton() {
        if (selectedButton != null) {
            selectedButton.setMarkedForDeletion(true);
        }
        this.updateScreen();
    }

    private void initItemSelector() {
        this.selectItemButton = createEditorButton(
                Component.literal("I"),
                Component.literal("Select display item").withColor(Color.WHITE.getRGB()),
                _ -> openItemSelector()
        );
    }

    private void openItemSelector() {
        ItemSelectionScreen itemScreen = new ItemSelectionScreen(this, (item) -> {
            if (item != null) {
                selectedButton.setIcon(item);
            }
        });
        Lwib.setScreen(itemScreen);
    }

    private void initColorPicker() {
        if (newBtnPos == null && selectedButton == null) return;

        int currentColor = selectedButton != null ? selectedButton.getColor() : DEFAULT_BUTTON_COLOR;
        this.selectColorButton = createEditorButton(
                Component.literal("C"),
                Component.literal("Change button color"),
                _ -> openColorPicker(currentColor)
        );
    }

    private void openColorPicker(int currentColor) {
        ColorPickerScreen colorScreen = new ColorPickerScreen(this, currentColor, (selectedColor) -> {
            if (selectedButton != null) {
                selectedButton.setColor(selectedColor);
            }
        });
        Lwib.mc.setScreenAndShow(colorScreen);
    }

    private void initEditor() {
        String string = this.commandBox != null ? this.commandBox.getValue() : "";
        this.commandBox = new EditBox(Lwib.mc.font, 0, 0, EDITOR_WIDTH - 4, 20, Component.empty());
        this.commandBox.setVisible(false);
        this.commandBox.setMaxLength(50);
        this.commandBox.setValue(string);
        this.commandBox.setHint(Component.literal("/lobby"));
    }

    @Override
    protected void extractBlurredBackground(@NonNull GuiGraphicsExtractor graphics) {
        //don't apply blur effect
    }

    @Override
    public boolean keyPressed(@NonNull KeyEvent keyEvent) {
        if (this.commandBox.keyPressed(keyEvent)) {
            return true;
        } else if (this.commandBox.isFocused() && this.commandBox.isVisible() && keyEvent.input() == InputConstants.KEY_RETURN) {

            if (selectedButton != null) {
                selectedButton.setCommand(this.commandBox.getValue());
                this.updateScreen();
                return true;
            }

            if (this.commandBox.getValue().trim().replace("/", "").isEmpty()) {
                return true;
            }

            InventoryButton button = createInventoryButton();

            Lwib.inventoryButtons.add(button);
            this.updateScreen();

            return true;
        } else if (this.commandBox.isFocused() && this.commandBox.isVisible() && !keyEvent.isEscape()) {
            return true;
        } else if (keyEvent.key() == InputConstants.KEY_LCONTROL) {
            dragging = !dragging;
            this.updateScreen();
        }
        return super.keyPressed(keyEvent);
    }

    private boolean isInBottomHalf(float y) {
        return y > (topPos + (IMAGE_HEIGHT / 2f));
    }

    private @NonNull InventoryButton createInventoryButton() {
        boolean isBottomHalf = isInBottomHalf(newBtnPos.y);
        int relX = (int) (newBtnPos.x - leftPos);
        int relY = isBottomHalf
                ? (int) (newBtnPos.y - (topPos + IMAGE_HEIGHT))
                : (int) (newBtnPos.y - topPos);

        return new InventoryButton(relX, relY, this.commandBox.getValue().trim(), isBottomHalf);
    }

    @Override
    public boolean charTyped(@NonNull CharacterEvent characterEvent) {
        if (this.commandBox.charTyped(characterEvent)) {
            return true;
        }
        return super.charTyped(characterEvent);
    }

    private boolean anyButtonClicked(MouseButtonEvent event, boolean isDoubleClick, Button... buttons) {
        for (Button button : buttons) {
            if (button != null && button.mouseClicked(event, isDoubleClick)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseClicked(@NonNull MouseButtonEvent mouseEvent, boolean isDoubleClick) {
        if (this.commandBox != null) {
            if (this.commandBox.mouseClicked(mouseEvent, isDoubleClick)) {
                this.commandBox.setFocused(true);
                return true;
            }
            this.commandBox.setFocused(false);
        }

        if (anyButtonClicked(mouseEvent, isDoubleClick, deleteButton, selectItemButton, selectColorButton)) {
            return true;
        }

        if (mouseEvent.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            dragPickupAttempted = false;
            if (dragging) return false;
            if (this.commandBox == null) return true;

            var clickedPos = new Vec2((int) mouseEvent.x(), (int) mouseEvent.y());

            if (selectedButton != null && !selectedButton.getRectangle().containsPoint((int) clickedPos.x, (int) clickedPos.y)) {
                selectedButton = null;
                newBtnPos = null;
            }

            InventoryButton hoveredButton = getHoveredButtonOrNull((int) mouseEvent.x(), (int) mouseEvent.y());
            if (hoveredButton != null) {
                beginEditingButton(hoveredButton);
                return true;
            }

            beginCreatingButton(clickedPos);
        }

        return super.mouseClicked(mouseEvent, isDoubleClick);
    }

    private void beginEditingButton(InventoryButton button) {
        newBtnPos = null;
        selectedButton = button;
        this.commandBox.moveCursorToStart(false);
        this.commandBox.setVisible(true);
        this.commandBox.setPosition(button.getX() - 42, button.getY() + (int) (button.getSize() * 16));
        this.commandBox.setValue(button.getCommand());
        initEditorControls();
    }

    private void beginCreatingButton(Vec2 pos) {
        this.commandBox.setVisible(true);
        this.commandBox.setPosition((int) pos.x - 1, (int) pos.y + 17);
        this.commandBox.setValue("/");
        clearEditorControls();
        newBtnPos = pos;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging && selectedButton != null) {
            boolean isBottomHalf = isInBottomHalf(selectedButton.getY());
            int relX = selectedButton.getX() - leftPos;
            int relY = isBottomHalf
                    ? selectedButton.getY() - (topPos + IMAGE_HEIGHT)
                    : selectedButton.getY() - topPos;

            selectedButton.updatePos(relX, relY, isBottomHalf);
            selectedButton = null;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!dragging || event.button() != InputConstants.MOUSE_BUTTON_LEFT) return super.mouseDragged(event, dx, dy);

        if (selectedButton == null) {
            if (!dragPickupAttempted) {
                dragPickupAttempted = true;
                InventoryButton hovered = getHoveredButtonOrNull((int) event.x(), (int) event.y());
                if (hovered != null) {
                    selectedButton = hovered;
                    oldX = (int) event.x() - selectedButton.getX();
                    oldY = (int) event.y() - selectedButton.getY();
                }
            }
        } else {
            selectedButton.setPosition((int) (event.x() - oldX), (int) (event.y() - oldY));
        }

        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (selectedButton == null) return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);

        float prevSize = selectedButton.getSize();
        float step = (float) (1 / 10f * scrollY);
        float newSize = prevSize + step;
        float truncatedSize = Math.round(newSize * 10) / 10f;
        selectedButton.setButtonSize(truncatedSize);
        return true;
    }

    @Override
    public void extractBackground(@NonNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        graphics.blit(RenderPipelines.GUI_TEXTURED, INVENTORY, leftPos, topPos, 0, 0, IMAGE_WIDTH, IMAGE_HEIGHT, 256, 256);
    }

    private void renderItemIcon(GuiGraphicsExtractor graphics, ItemStack icon, int x, int y, float size) {
        Matrix3x2fStack pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(16 * size / 2 - 8, 16 * size / 2 - 8);
        graphics.item(icon, x, y);
        pose.popMatrix();
    }

    private void renderEditorControls(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        for (Button button : new Button[]{deleteButton, selectItemButton, selectColorButton}) {
            if (button != null) {
                button.extractRenderState(graphics, mouseX, mouseY, partialTick);
            }
        }
    }

    @Override
    public void extractRenderState(@NonNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        graphics.centeredText(Lwib.mc.font, this.title, this.width / 2, 10, 0xFFFFFFFF);
        graphics.centeredText(Lwib.mc.font, Component.literal("Move mode (LCTRL): " + dragging), this.width / 2, 20, 0xFFFFFFFF);

        for (InventoryButton button : Lwib.inventoryButtons) {
            if (button.isMarkedForDeletion()) continue;
            graphics.fill(RenderPipelines.GUI, button.getX(), button.getY(), button.getX() + button.getWidth(), button.getY() + button.getHeight(), button.getColor());
            renderItemIcon(graphics, button.getIcon().create(), button.getX(), button.getY(), button.getSize());
        }

        // Editor
        if (newBtnPos != null || selectedButton != null && !dragging) {
            int x = (newBtnPos != null) ? (int) newBtnPos.x : selectedButton.getX();
            int y = (newBtnPos != null) ? (int) newBtnPos.y : selectedButton.getY();

            renderEditor(graphics, x, y);

            graphics.centeredText(Lwib.mc.font, Component.literal("Tip: You can resize a button with scroll wheel while editing it."), this.width / 2, 30, 0xFFAAAAAA);
        }

        renderEditorControls(graphics, mouseX, mouseY, partialTick);

        this.commandBox.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    private void renderEditor(GuiGraphicsExtractor graphics, int x, int y) {
        int color = DEFAULT_BUTTON_COLOR;
        String str = "Create a button";
        ItemStack icon = Items.DYE.gray().getDefaultInstance();
        float size = 1f;

        if (selectedButton != null) {
            str = "Editing...";
            color = selectedButton.getColor();
            icon = selectedButton.getIcon().create();
            size = selectedButton.getSize();
        }

        int iconOffset = (int) (size * 8);

        final int topPadding = 20;
        final int editorH = (int) (size * 16) + this.commandBox.getHeight() + 4;

        final int startX = x - EDITOR_WIDTH / 2 + iconOffset;
        final int startY = y - topPadding;
        final int endX = x + EDITOR_WIDTH / 2 + iconOffset;

        // Background
        graphics.fill(startX, startY, endX, y + editorH, 0xFF222222);

        this.commandBox.setPosition(startX + 2, y + 2 + (int) (size * 16));

        if (selectedButton != null) {
            this.selectColorButton.setPosition(endX - 15 - 15, y - 8 - topPadding / 2);
            this.deleteButton.setPosition(endX - 15, y - 8 - topPadding / 2);
            this.selectItemButton.setPosition(endX - 15 - 30, y - 8 - topPadding / 2);
        }

        // Text
        graphics.text(Lwib.mc.font, str, startX + 4, y - 4 - topPadding / 2, 0xFFFFFFFF);

        // Button
        graphics.fill(x, y, (int) (x + 16 * size), (int) (y + 16 * size), color);

        // Icon
        renderItemIcon(graphics, icon, x, y, size);
    }

    @Override
    public void onClose() {
        super.onClose();
        Lwib.inventoryButtons.removeIf(InventoryButton::isMarkedForDeletion);
        Lwib.serializeButtons();
    }
}