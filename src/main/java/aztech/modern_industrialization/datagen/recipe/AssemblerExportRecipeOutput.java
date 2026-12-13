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

package aztech.modern_industrialization.datagen.recipe;

import aztech.modern_industrialization.machines.recipe.MIRecipeJson;
import aztech.modern_industrialization.machines.recipe.MachineRecipeBuilder;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.conditions.ICondition;
import org.jspecify.annotations.Nullable;

public class AssemblerExportRecipeOutput implements RecipeOutput {
    private final HolderGetter<Fluid> fluids;
    private final HolderGetter<Item> items;
    private final RecipeOutput wrapped;

    public AssemblerExportRecipeOutput(HolderGetter<Fluid> fluids, HolderGetter<Item> items, RecipeOutput wrapped) {
        this.fluids = fluids;
        this.items = items;
        this.wrapped = wrapped;
    }

    @Override
    public Advancement.Builder advancement() {
        return wrapped.advancement();
    }

    @Override
    public void includeRootAdvancement() {
        wrapped.includeRootAdvancement();
    }

    @Override
    public void accept(ResourceKey<Recipe<?>> key, Recipe<?> recipe, @Nullable AdvancementHolder advancement, ICondition... conditions) {
        if (!(recipe instanceof ShapedRecipe shapedRecipe)) {
            throw new IllegalArgumentException("Can only export shaped recipes to the assembler, received: " + recipe);
        }
        wrapped.accept(key, recipe, advancement, conditions);

        var assemblerKey = ResourceKey.create(Registries.RECIPE, key.identifier().withPrefix("assembler_generated/"));
        new MachineRecipeBuilder(MIRecipeJson.assemblerFromShaped(fluids, items, shapedRecipe))
                .save(wrapped, assemblerKey);
    }
}
