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

package aztech.modern_industrialization.client.compat.viewer.util;

import aztech.modern_industrialization.MI;
import aztech.modern_industrialization.MIText;
import aztech.modern_industrialization.client.compat.viewer.abstraction.ViewerCategory;
import aztech.modern_industrialization.client.machines.gui.MachineScreen;
import aztech.modern_industrialization.client.machines.guicomponents.EnergyBarClient;
import aztech.modern_industrialization.client.machines.guicomponents.ProgressBarClient;
import aztech.modern_industrialization.compat.rei.machines.SteamMode;
import aztech.modern_industrialization.machines.guicomponents.ProgressBar;
import aztech.modern_industrialization.util.TextHelper;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class CategoryHelper {
    public static void drawProgressBar(ViewerCategory.WidgetList widgets, int x, int y, ProgressBar.Params params, int duration) {
        double recipeMillis = CategoryHelper.getSeconds(duration) * 1000;
        widgets.drawable(matrices -> {
            ProgressBarClient.renderProgress(matrices, x, y, params,
                    (float) (System.currentTimeMillis() / recipeMillis % 1.0));
        });
    }

    public static void drawEnergyTypeIcon(ViewerCategory.WidgetList widgets, SteamMode steamMode) {
        widgets.drawable(guiGraphics -> {
            guiGraphics.pose().pushPose();

            guiGraphics.pose().translate(5, 5, 0);
            guiGraphics.pose().scale(0.5f, 0.5f, 0.5f);
            switch (steamMode) {
                case BOTH -> {
                    guiGraphics.blit(MachineScreen.SLOT_ATLAS, -2, -2, 80, 18, 20, 20);
                }
                case STEAM_ONLY -> {
                    guiGraphics.blit(MI.id("textures/item/steam_bucket.png"), 0, 0, 0, 0, 16, 16, 16, 16);
                }
                case ELECTRIC_ONLY -> {
                    EnergyBarClient.Renderer.renderEnergy(guiGraphics, 0, 0, 1);
                }
            }

            guiGraphics.pose().popPose();
        });
    }

    public static int drawEuText(ViewerCategory.WidgetList widgets, SteamMode steamMode, int eu) {
        int endOfEuText;
        if (steamMode != SteamMode.NEITHER) {
            var euText = TextHelper.getEuTextTick(eu);
            int startx = 15 + (steamMode.steam ? 2 : 0);
            widgets.text(euText, startx, 5, ViewerCategory.TextAlign.LEFT, false, true, null);

            var font = Minecraft.getInstance().font;
            endOfEuText = startx + font.width(euText);
        } else {
            endOfEuText = 15;
        }

        return endOfEuText;
    }

    public static void drawDurationText(ViewerCategory.WidgetList widgets, int width, int duration) {
        widgets.text(
                MIText.BaseDurationSeconds.text(CategoryHelper.getSeconds(duration)),
                width - 5, 5, ViewerCategory.TextAlign.RIGHT, false, true, null);
    }

    public static void drawConditionDisplay(ViewerCategory.WidgetList widgets, int width, int endOfEuText, List<ItemStack> displayedItems) {
        double x = width / 2f - 3;
        double y = 3.75;
        double wh = 10.8;
        widgets.drawable(graphics -> {
            int itemIndex = (int) ((System.currentTimeMillis() / 1500L) % displayedItems.size());
            ItemStack displayedItem = displayedItems.get(itemIndex).copyWithCount(1);

            graphics.pose().pushPose();
            // Make sure that we don't overlap with the EU/t text
            double itemx = Math.max(x, endOfEuText + 1);
            graphics.pose().translate(itemx, y, 0);
            graphics.pose().scale((float) wh / 16, (float) wh / 16, 1);
            graphics.renderFakeItem(displayedItem, 0, 0);
            graphics.pose().popPose();
        });
    }

    public static void drawTooltips(ViewerCategory.WidgetList widgets, int width, List<Component> tooltips) {
        if (tooltips.isEmpty()) return;
        widgets.tooltip(3, 3, width - 6, 13, tooltips);
    }

    private static double getSeconds(int ticks) {
        return ticks / 20.0;
    }
}
