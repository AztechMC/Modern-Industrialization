/*
 * MIT License
 *
 * Copyright (c) 2020 Azercoco & Technici4n
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package aztech.modern_industrialization.client.machines.gui;

import aztech.modern_industrialization.MI;
import aztech.modern_industrialization.MIText;
import aztech.modern_industrialization.client.DynamicTooltip;
import aztech.modern_industrialization.client.screen.MIContainerScreen;
import aztech.modern_industrialization.client.util.RenderHelper;
import aztech.modern_industrialization.inventory.BackgroundRenderedSlot;
import aztech.modern_industrialization.inventory.ConfigurableFluidStack;
import aztech.modern_industrialization.inventory.ConfigurableItemStack;
import aztech.modern_industrialization.machines.gui.MachineGuiParameters;
import aztech.modern_industrialization.network.machines.AdjustSlotCapacityPacket;
import aztech.modern_industrialization.network.machines.LockAllPacket;
import aztech.modern_industrialization.network.machines.SetLockingModePacket;
import aztech.modern_industrialization.util.FluidHelper;
import aztech.modern_industrialization.util.Rectangle;
import aztech.modern_industrialization.util.TextHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.minecraft.util.CommonColors;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.transfer.fluid.FluidResource;

public class MachineScreen extends MIContainerScreen<MachineMenuClient> implements ClientComponentRenderer.ButtonContainer {
    public static final Identifier SLOT_ATLAS = MI.id("textures/gui/container/slot_atlas.png");
    public static final Identifier BACKGROUND = MI.id("textures/gui/container/background.png");

    private final List<ClientComponentRenderer> renderers = new ArrayList<>();

    public MachineScreen(MachineMenuClient handler, Inventory inventory, Component title) {
        super(handler, inventory, title, handler.guiParams.backgroundWidth, handler.guiParams.backgroundHeight);

        for (GuiComponentClient<?, ?> component : handler.components) {
            renderers.add(component.createRenderer(this));
        }

        this.inventoryLabelY = this.imageHeight - 94;
    }

    public int x() {
        return leftPos;
    }

    public int y() {
        return topPos;
    }

    private int nextButtonX;
    private static final int BUTTON_Y = 4;

    private int buttonX() {
        nextButtonX -= 22;
        return nextButtonX + 22 + leftPos;
    }

    private int buttonY() {
        return BUTTON_Y + topPos;
    }

    @Override
    protected void init() {
        super.init();
        this.nextButtonX = 152;
        if (menu.guiParams.lockButton) {
            addLockButton();
        }

        for (ClientComponentRenderer renderer : renderers) {
            renderer.addButtons(this);
        }
    }

    public void blitButton(Button button, GuiGraphicsExtractor guiGraphics, int baseU, int baseV, int selectedOverlayU, int selectedOverlayV) {
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, SLOT_ATLAS, button.getX(), button.getY(), baseU, baseV, button.getWidth(), button.getHeight(), 256, 256);
        if (button.isHoveredOrFocused()) {
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, SLOT_ATLAS, button.getX(), button.getY(), selectedOverlayU, selectedOverlayV, button.getWidth(), button.getHeight(), 256, 256);
        }
    }

    /**
     * Helper method to draw a 20x20 button.
     */
    public void blitButton(Button button, GuiGraphicsExtractor guiGraphics, int u, int v) {
        blitButton(button, guiGraphics, u, v, 60, 18);
    }

    /**
     * Helper method to draw a 12x12 button.
     */
    public void blitButtonSmall(Button button, GuiGraphicsExtractor guiGraphics, int u, int v) {
        blitButton(button, guiGraphics, u, v, 138, 58);
    }

    public void blitButtonNoHighlight(Button button, GuiGraphicsExtractor guiGraphics, int u, int v) {
        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, SLOT_ATLAS, button.getX(), button.getY(), u, v, button.getWidth(), button.getHeight(), 256, 256);
    }

    @Override
    public MachineButton addButton(int u, Consumer<Integer> pressAction, Supplier<List<Component>> tooltipSupplier,
            Supplier<Boolean> isPressed) {
        return addRenderableWidget(new MachineButton(buttonX(), buttonY(), 20, 20, b -> pressAction.accept(menu.containerId),
                tooltipSupplier,
                (screen, button, guiGraphics, mouseX, mouseY, delta) -> {
                    blitButton(button, guiGraphics, u, isPressed.get() ? 38 : 18);
                }, () -> true));
    }

    @Override
    public MachineButton addButton(int posX, int posY, int width, int height, Consumer<Integer> pressAction,
            Supplier<List<Component>> tooltipSupplier, ClientComponentRenderer.CustomButtonRenderer renderer, Supplier<Boolean> isButtonPresent) {
        return addRenderableWidget(new MachineButton(posX + leftPos, posY + topPos, width, height, b -> {
            pressAction.accept(menu.containerId);
        }, tooltipSupplier, renderer, isButtonPresent));
    }

    private void addLockButton() {
        addButton(40, syncId -> {
            if (Minecraft.getInstance().hasShiftDown()) {
                boolean lock = menu.hasUnlockedSlot();
                menu.lockAll(lock);
                new LockAllPacket(syncId, lock).sendToServer();
            } else {
                boolean newLockingMode = !menu.lockingMode;
                menu.lockingMode = newLockingMode;
                new SetLockingModePacket(syncId, newLockingMode).sendToServer();
            }
        }, () -> {
            List<Component> lines = new ArrayList<>();
            if (menu.lockingMode) {
                lines.add(MIText.LockingModeOn.text());
                lines.add(MIText.ClickToDisable.text().setStyle(TextHelper.GRAY_TEXT));
            } else {
                lines.add(MIText.LockingModeOff.text());
                lines.add(MIText.ClickToEnable.text().setStyle(TextHelper.GRAY_TEXT));
            }
            lines.add((menu.hasUnlockedSlot() ? MIText.ShiftClickToLockAll : MIText.ShiftClickToUnlockAll).text().setStyle(TextHelper.GRAY_TEXT));
            return lines;
        }, () -> menu.lockingMode);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float delta) {
        // Update button visibility
        for (var element : renderables) {
            if (element instanceof MachineButton machineButton) {
                machineButton.visible = machineButton.isPresent.get();
            }
        }

        // Normal render - handles background and slots
        super.extractRenderState(guiGraphics, mouseX, mouseY, delta);
        // Tooltips
        for (ClientComponentRenderer renderer : renderers) {
            if (renderer.renderTooltip(this, font, guiGraphics, leftPos, topPos, mouseX, mouseY)) {
                return;
            }
        }
        renderConfigurableSlotTooltips(guiGraphics, mouseX, mouseY);
    }

    private FormattedCharSequence titleToRender() {
        final int maxWidth = this.nextButtonX + 22 - this.titleLabelX;
        if (font.width(this.title) > maxWidth) {
            var text = FormattedText.composite(
                    font.substrByWidth(this.title, maxWidth - font.width("...")),
                    FormattedText.of("..."));
            return Language.getInstance().getVisualOrder(text);
        } else {
            return title.getVisualOrderText();
        }
    }

    /**
     * We override this method to clip the title if it's too long.
     */
    @Override
    protected void extractLabels(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY) {
        guiGraphics.text(this.font, titleToRender(), this.titleLabelX, this.titleLabelY, CommonColors.DARK_GRAY, false);
        guiGraphics.text(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, CommonColors.DARK_GRAY, false);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);

        int bw = menu.guiParams.backgroundWidth;
        int bh = menu.guiParams.backgroundHeight;
        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, leftPos, topPos + 4, 0, 256 - bh + 4, bw, bh - 4, 256, 256);
        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, leftPos, topPos, 0, 0, bw, 4, 256, 256);

        for (ClientComponentRenderer renderer : renderers) {
            renderer.extractBackground(graphics, leftPos, topPos);
        }

        renderConfigurableSlotBackgrounds(graphics);
    }

    private void renderConfigurableSlotBackgrounds(GuiGraphicsExtractor guiGraphics) {
        for (Slot slot : this.menu.slots) {
            if (slot instanceof BackgroundRenderedSlot brs) {
                var atlas = brs.getBackgroundAtlasLocation();
                if (atlas == null) {
                    continue;
                }
                int px = leftPos + slot.x - 1;
                int py = topPos + slot.y - 1;
                guiGraphics.blit(RenderPipelines.GUI_TEXTURED, atlas, px, py, brs.getBackgroundU(), brs.getBackgroundV(), 18, 18, 256, 256);
            }
        }
    }

    @Override
    protected void extractSlot(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY) {
        if (slot instanceof ConfigurableFluidStack.ConfigurableFluidSlot cfs) {
            ConfigurableFluidStack stack = cfs.getConfStack();
            FluidResource renderedKey = stack.getLockedInstance() == null ? stack.getResource() : FluidResource.of(stack.getLockedInstance());
            if (!renderedKey.isEmpty()) {
                RenderHelper.drawFluidInGui(graphics, renderedKey, slot.x, slot.y);
            }
            return;
        }

        if (slot instanceof ConfigurableItemStack.ConfigurableItemSlot itemSlot) {
            ConfigurableItemStack itemStack = itemSlot.getConfStack();
            if ((itemStack.isPlayerLocked() || itemStack.isMachineLocked()) && itemStack.getResource().isEmpty()) {
                Item item = itemStack.getLockedInstance();
                if (item != Items.AIR) {
                    RenderHelper.renderAndDecorateItem(graphics, font, new ItemStack(item), slot.x, slot.y, "0");
                }
            }
        }
        super.extractSlot(graphics, slot, mouseX, mouseY);
    }

    private void renderConfigurableSlotTooltips(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY) {
        Slot slot = hoveredSlot;
        if (slot instanceof ConfigurableFluidStack.ConfigurableFluidSlot) {
            ConfigurableFluidStack stack = ((ConfigurableFluidStack.ConfigurableFluidSlot) slot).getConfStack();
            FluidResource renderedKey = stack.getLockedInstance() != null ? FluidResource.of(stack.getLockedInstance()) : stack.getResource();
            List<Component> tooltip = new ArrayList<>(
                    FluidHelper.getTooltipForFluidStorage(renderedKey, stack.getAmount(), stack.getCapacity(), false));

            if (stack.canPlayerInsert()) {
                if (stack.canPlayerExtract()) {
                    tooltip.add(MIText.FluidSlotIO.text().setStyle(TextHelper.GRAY_TEXT));
                } else {
                    tooltip.add(MIText.FluidSlotInput.text().setStyle(TextHelper.GRAY_TEXT));
                }
            } else if (stack.canPlayerExtract()) {
                tooltip.add(MIText.FluidSlotOutput.text().setStyle(TextHelper.GRAY_TEXT));
            }
            guiGraphics.setTooltipForNextFrame(font, tooltip, Optional.empty(), mouseX, mouseY);
        } else if (slot instanceof ConfigurableItemStack.ConfigurableItemSlot confSlot) {
            renderConfigurableItemStackTooltip(guiGraphics, confSlot.getConfStack(), mouseX, mouseY);
        } else if (slot != null && slot.hasItem()) {
            // regular tooltip
            guiGraphics.setTooltipForNextFrame(font, slot.getItem(), mouseX, mouseY);
        }
    }

    private void renderConfigurableItemStackTooltip(GuiGraphicsExtractor guiGraphics, ConfigurableItemStack stack, int mouseX, int mouseY) {
        ItemStack vanillaStack = stack.isEmpty() ? stack.getLockedInstance() == null ? ItemStack.EMPTY : new ItemStack(stack.getLockedInstance())
                : stack.getResource().toStack((int) stack.getAmount());
        // Regular information
        List<Component> textTooltip;
        if (vanillaStack.isEmpty()) {
            textTooltip = new ArrayList<>();
            textTooltip.add(MIText.Empty.text());
        } else {
            textTooltip = getTooltipFromItem(Minecraft.getInstance(), vanillaStack);
        }
        Optional<TooltipComponent> data = vanillaStack.getTooltipImage();
        // Append capacity
        if (stack.getMaxCapacity() > 1) {
            var capacityText = Component.literal(String.valueOf(stack.getAdjustedCapacity()));
            if (stack.getAdjustedCapacity() != 64) {
                capacityText.setStyle(TextHelper.YELLOW_BOLD);
            }
            textTooltip.add(MIText.ConfigurableSlotCapacity.text(capacityText).setStyle(TextHelper.GRAY_TEXT));
        }
        // Render
        guiGraphics.setTooltipForNextFrame(font, textTooltip, data, mouseX, mouseY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amountX, double amountY) {
        if (hoveredSlot instanceof ConfigurableItemStack.ConfigurableItemSlot confSlot) {
            ConfigurableItemStack stack = confSlot.getConfStack();
            if (stack.getMaxCapacity() > 1) {
                boolean isIncrease = amountY > 0;
                boolean isShiftDown = Minecraft.getInstance().hasShiftDown();
                // Client side update
                stack.adjustCapacity(isIncrease, isShiftDown);
                // Server side update
                new AdjustSlotCapacityPacket(menu.containerId, menu.slots.indexOf(hoveredSlot), isIncrease, isShiftDown)
                        .sendToServer();
                return true;
            }
        }
        return false;
    }

    @Override
    protected boolean hasClickedOutside(double mx, double my, int xo, int yo) {
        return getExtraBoxes().stream().noneMatch(r -> r.contains(mx, my))
                && super.hasClickedOutside(mx, my, xo, yo);
    }

    public MachineGuiParameters getGuiParams() {
        return menu.getGuiParams();
    }

    // This is used by the REI plugin to detect fluid slots
    public Slot getFocusedSlot() {
        return hoveredSlot;
    }

    public List<Rectangle> getExtraBoxes() {
        var list = new ArrayList<Rectangle>();
        for (var renderer : renderers) {
            renderer.addExtraBoxes(list, leftPos, topPos);
        }
        return list;
    }

    public class MachineButton extends Button {
        private final Supplier<List<Component>> tooltipSupplier;
        final ClientComponentRenderer.CustomButtonRenderer renderer;
        final Supplier<Boolean> isPresent;

        private MachineButton(int x, int y, int width, int height, OnPress onPress, Supplier<List<Component>> tooltipSupplier,
                ClientComponentRenderer.CustomButtonRenderer renderer, Supplier<Boolean> isPresent) {
            super(x, y, width, height, Component.empty(), onPress, Button.DEFAULT_NARRATION);
            this.tooltipSupplier = tooltipSupplier;
            this.setTooltip(new DynamicTooltip(tooltipSupplier));
            this.renderer = renderer;
            this.isPresent = isPresent;
        }

        @Override
        public Component getMessage() {
            var tooltip = tooltipSupplier.get();
            return tooltip.isEmpty() ? Component.empty() : tooltip.getFirst();
        }

        @Override
        public final void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
            this.visible = isPresent.get();
            super.extractRenderState(graphics, mouseX, mouseY, a);
        }

        @Override
        public void extractContents(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
            renderer.renderButton(MachineScreen.this, this, guiGraphics, mouseX, mouseY, partialTick);
        }
    }
}
