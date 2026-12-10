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

package aztech.modern_industrialization.client.machines.guicomponents;

import aztech.modern_industrialization.client.machines.gui.ClientComponentRenderer;
import aztech.modern_industrialization.client.machines.gui.GuiComponentClient;
import aztech.modern_industrialization.client.machines.gui.MachineScreen;
import aztech.modern_industrialization.client.util.RenderHelper;
import aztech.modern_industrialization.machines.blockentities.multiblocks.LargeTankMultiblockBlockEntity;
import aztech.modern_industrialization.machines.guicomponents.LargeTankFluidDisplay;
import aztech.modern_industrialization.util.FluidHelper;

import java.util.Objects;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.CommonColors;
import net.minecraft.util.Unit;
import net.neoforged.neoforge.transfer.fluid.FluidResource;

public class LargeTankFluidDisplayClient extends GuiComponentClient<Unit, LargeTankFluidDisplay.Data> {
    public LargeTankFluidDisplayClient(Unit params, LargeTankFluidDisplay.Data data) {
        super(params, data);
    }

    @Override
    public ClientComponentRenderer createRenderer(MachineScreen machineScreen) {
        return new ClientComponentRenderer() {
            private static final int posX = 70, posY = 12;

            @Override
            public void extractBackground(GuiGraphicsExtractor guiGraphics, int leftPos, int topPos) {
                FluidResource fluid = data.fluid();
                float fracFull = (float) data.amount() / data.capacity();

                guiGraphics.blit(RenderPipelines.GUI_TEXTURED, MachineScreen.SLOT_ATLAS, leftPos + posX, topPos + posY, 92, 38, 46, 62, 256, 256);

                if (!fluid.isEmpty()) {
                    for (int i = 0; i < 2; i++) {
                        for (int j = 0; j < 3; j++) {
                            float localFullness = Math.min(Math.max(3 * fracFull - (2 - j), 0), 1);
                            RenderHelper.drawFluidInGui(guiGraphics, fluid, leftPos + posX + 7 + i * 16,
                                    topPos + posY + 7 + j * 16 + Math.round((1 - localFullness) * 16), 16, localFullness);
                        }
                    }
                }

                guiGraphics.blit(RenderPipelines.GUI_TEXTURED, MachineScreen.SLOT_ATLAS, leftPos + posX + 7, topPos + posY + 7, 60, 38, 32, 48, 256, 256);

                // A bit hacky: draw the capacity corresponding to the shape in the shape selection GUI if it's open. ;)
                var shapeSelection = machineScreen.getMenu().getComponent(ShapeSelectionClient.class);
                var renderer = Objects.requireNonNull(shapeSelection).getRenderer();
                if (renderer.isPanelOpen) {
                    var shapePanelBox = renderer.getBox(leftPos, topPos);
                    var selectedShape = shapeSelection.getData();
                    long capacity = LargeTankMultiblockBlockEntity.getCapacityFromComponents(
                            selectedShape.get(0), selectedShape.get(1), selectedShape.get(2));
                    var capacityText = FluidHelper.getFluidAmountLarge(capacity);

                    guiGraphics.text(Minecraft.getInstance().font, capacityText, shapePanelBox.x() + 14, shapePanelBox.y() + 14, CommonColors.DARK_GRAY,
                            false);
                }
            }

            @Override
            public boolean renderTooltip(MachineScreen screen, Font font, GuiGraphicsExtractor guiGraphics, int x, int y, int cursorX, int cursorY) {
                if (RenderHelper.isPointWithinRectangle(posX + 7, posY + 7, 32, 48, cursorX - x, cursorY - y)) {
                    guiGraphics.setTooltipForNextFrame(font,
                            FluidHelper.getTooltipForFluidStorage(data.fluid(), data.amount(), data.capacity()),
                            Optional.empty(),
                            cursorX, cursorY);
                    return true;
                }
                return false;
            }
        };
    }
}
