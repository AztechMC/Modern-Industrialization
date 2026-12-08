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

package aztech.modern_industrialization.client.compat.viewer.usage;

import aztech.modern_industrialization.client.compat.viewer.abstraction.ViewerCategory;
import aztech.modern_industrialization.client.compat.viewer.util.CategoryHelper;
import aztech.modern_industrialization.client.compat.viewer.util.DrawOffset;
import aztech.modern_industrialization.compat.rei.machines.MachineCategoryParams;
import aztech.modern_industrialization.inventory.SlotPositions;
import aztech.modern_industrialization.machines.recipe.MachineRecipe;
import aztech.modern_industrialization.thirdparty.fabrictransfer.api.fluid.FluidVariant;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

public class MachineCategory extends ViewerCategory<RecipeHolder<MachineRecipe>> {
    public static MachineCategory create(MachineCategoryParams params) {
        var dimensions = params.calculateDimensions();
        int width = Math.max(dimensions.width() + 15, 120);
        int height = dimensions.height() + 25; // Room for text above
        return new MachineCategory(params, width, height);
    }

    private final MachineCategoryParams params;

    private MachineCategory(MachineCategoryParams params, int width, int height) {
        super((Class) RecipeHolder.class, params.category,
                Component.translatable("rei_categories.%s.%s".formatted(params.category.getNamespace(), params.category.getPath())),
                BuiltInRegistries.ITEM.get(params.workstations.get(0)).getDefaultInstance(), width, height);

        this.params = params;
    }

    @Override
    public void buildWorkstations(WorkstationConsumer consumer) {
        for (ResourceLocation workstation : params.workstations) {
            consumer.accept(BuiltInRegistries.ITEM.get(workstation));
        }
    }

    @Override
    public void buildRecipes(RecipeManager recipeManager, RegistryAccess registryAccess, Consumer<RecipeHolder<MachineRecipe>> consumer) {
        params.recipeType.getRecipesWithoutCache(Minecraft.getInstance().level).stream()
                .filter(recipe -> params.recipePredicate.test(recipe.value()))
                .sorted(Comparator.comparing(RecipeHolder::id))
                .forEach(consumer);
    }

    @Override
    public void buildLayout(RecipeHolder<MachineRecipe> recipe, LayoutBuilder builder) {
        addItemInputs(builder, recipe.value());
        addItemOutputs(builder, recipe.value());
        addFluidInputs(builder, recipe.value());
        addFluidOutputs(builder, recipe.value());
    }

    private void addItemInputs(LayoutBuilder builder, MachineRecipe recipe) {
        var offset = getOffset();

        var positions = params.itemInputs;
        for (int i = 0; i < positions.size(); i++) {
            var x = offset.x() + positions.getX(i);
            var y = offset.y() + positions.getY(i);
            var slot = builder.inputSlot(x, y);

            if (i < recipe.itemInputs.size()) {
                var input = recipe.itemInputs.get(i);
                slot.ingredient(input.ingredient(), input.amount(), input.probability());
            }
        }
    }

    private void addItemOutputs(LayoutBuilder builder, MachineRecipe recipe) {
        var offset = getOffset();

        var positions = params.itemOutputs;
        for (int i = 0; i < positions.size(); i++) {
            var x = offset.x() + positions.getX(i);
            var y = offset.y() + positions.getY(i);
            var slot = builder.outputSlot(x, y);

            if (i < recipe.itemOutputs.size()) {
                var output = recipe.itemOutputs.get(i);
                slot.item(output.getStack(), output.probability());
            }
        }
    }

    private void addFluidInputs(LayoutBuilder builder, MachineRecipe recipe) {
        var offset = getOffset();

        var positions = params.fluidInputs;
        for (int i = 0; i < positions.size(); i++) {
            var x = offset.x() + positions.getX(i);
            var y = offset.y() + positions.getY(i);
            var slot = builder.inputSlot(x, y);

            if (i < recipe.fluidInputs.size()) {
                var input = recipe.fluidInputs.get(i);
                slot.fluid(input.fluid(), input.amount(), input.probability());
            } else {
                slot.variant(FluidVariant.blank());
            }
        }
    }

    private void addFluidOutputs(LayoutBuilder builder, MachineRecipe recipe) {
        var offset = getOffset();

        var positions = params.fluidOutputs;
        for (int i = 0; i < positions.size(); i++) {
            var x = offset.x() + positions.getX(i);
            var y = offset.y() + positions.getY(i);
            var slot = builder.outputSlot(x, y);

            if (i < recipe.fluidOutputs.size()) {
                var output = recipe.fluidOutputs.get(i);
                slot.fluid(FluidVariant.of(output.fluid()), output.amount(), output.probability());
            } else {
                slot.variant(FluidVariant.blank());
            }
        }
    }

    @Override
    public void buildWidgets(RecipeHolder<MachineRecipe> recipeHolder, WidgetList widgets) {
        var offset = getOffset();
        var recipe = recipeHolder.value();

        CategoryHelper.drawProgressBar(widgets, offset.x(), offset.y(), params.progressBarParams, recipe.duration);
        CategoryHelper.drawEnergyTypeIcon(widgets, params.steamMode);
        CategoryHelper.drawDurationText(widgets, width, recipe.duration);

        int endOfEuText = CategoryHelper.drawEuText(widgets, params.steamMode, recipe.eu);
        if (params.includeRecipeConditionDisplay(recipe)) {
            List<ItemStack> displayedItems = params.getRecipeConditionDisplayItems(recipe);
            CategoryHelper.drawConditionDisplay(widgets, width, endOfEuText, displayedItems);
        }
        CategoryHelper.drawTooltips(widgets, width, params.getRecipeTooltip(recipe));
    }

    private DrawOffset getOffset() {
        // Compute offset relative to the machine coordinates
        int x = 1000, X = 0, y = 1000, Y = 0;
        for (SlotPositions positions : new SlotPositions[] { params.itemInputs, params.itemOutputs, params.fluidInputs, params.fluidOutputs }) {
            for (int i = 0; i < positions.size(); ++i) {
                x = Math.min(x, positions.getX(i));
                X = Math.max(X, positions.getX(i) + 16);
                y = Math.min(y, positions.getY(i));
                Y = Math.max(Y, positions.getY(i) + 16);
            }
        }
        int xoffset = (width - X + x) / 2 - x;
        int yoffset = 17 - y;

        return new DrawOffset(xoffset, yoffset);
    }

    @Override
    public ResourceLocation getRecipeId(RecipeHolder<MachineRecipe> recipe) {
        return recipe.id();
    }
}
