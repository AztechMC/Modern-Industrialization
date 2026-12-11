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

package aztech.modern_industrialization.items;

import aztech.modern_industrialization.MIComponents;
import aztech.modern_industrialization.api.datamaps.MIDataMaps;
import aztech.modern_industrialization.util.FluidHelper;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.ItemAccessFluidHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * Helper class for fluid items that can only contain FluidFuels
 */
public interface FluidFuelItemHelper {
    static FluidResource getFluid(ItemInstance stack) {
        return FluidResource.of(stack.getOrDefault(MIComponents.FLUID_CONTENT, SimpleFluidContent.EMPTY).copy());
    }

    static int getAmount(ItemInstance stack) {
        return stack.getOrDefault(MIComponents.FLUID_CONTENT, SimpleFluidContent.EMPTY).getAmount();
    }

    static void decrement(ItemStack stack) {
        var handler = new ItemStorage(ItemAccess.forStack(stack), 0);
        var fluid = handler.getResource(0);
        try (var transaction = Transaction.openRoot()) {
            handler.extract(fluid, 1, transaction);
            transaction.commit();
        }
    }

    class ItemStorage extends ItemAccessFluidHandler {
        public ItemStorage(ItemAccess container, int capacity) {
            super(container, MIComponents.FLUID_CONTENT.get(), capacity);
        }

        @Override
        public boolean isValid(int index, FluidResource resource) {
            return resource.typeHolder().getData(MIDataMaps.FLUID_FUELS) != null;
        }
    }

    static void appendTooltip(ItemStack stack, Consumer<Component> tooltip, long capacity) {
        Style style = Style.EMPTY.withColor(TextColor.fromRgb(0xa9a9a9)).withItalic(true);
        var fluid = getFluid(stack);
        tooltip.accept(FluidHelper.getFluidName(fluid, true));
        if (!fluid.isEmpty()) {
            tooltip.accept(FluidHelper.getFluidAmount(getAmount(stack), capacity).setStyle(style));
        }
    }
}
