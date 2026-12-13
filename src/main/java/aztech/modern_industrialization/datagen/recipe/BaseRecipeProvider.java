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

import aztech.modern_industrialization.MI;
import aztech.modern_industrialization.machines.init.MIMachineRecipeTypes;
import aztech.modern_industrialization.machines.recipe.MachineRecipeBuilder;
import aztech.modern_industrialization.machines.recipe.MachineRecipeType;
import aztech.modern_industrialization.materials.Material;
import aztech.modern_industrialization.materials.part.PartKeyProvider;
import aztech.modern_industrialization.util.EmptyHolderGetter;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.criterion.InventoryChangeTrigger;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.material.Fluid;

public abstract class BaseRecipeProvider extends RecipeProvider {
    protected final HolderGetter<Fluid> fluids;

    protected BaseRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
        super(registries, output);
        this.fluids = registries.lookupOrThrow(Registries.FLUID);
    }

    protected ResourceKey<Recipe<?>> id(String id) {
        return ResourceKey.create(Registries.RECIPE, MI.id(id));
    }

    protected Item itemInstance(String id) {
        return items.getOrThrow(ResourceKey.create(Registries.ITEM, Identifier.parse(id))).value();
    }

    protected Ingredient item(String id) {
        return Ingredient.of(itemInstance(id));
    }

    protected Ingredient itemOrTag(String id) {
        return id.startsWith("#") ? tag(id.substring(1)) : item(id);
    }

    protected Ingredient tag(String id) {
        return tag(ItemTags.create(Identifier.parse(id)));
    }

    protected Ingredient conventionTag(String path) {
        return tag("c:" + path);
    }

    protected Ingredient partIngredient(Material material, PartKeyProvider part) {
        return material.getPart(part).asIngredient(items);
    }

    protected Criterion<InventoryChangeTrigger.TriggerInstance> hasPartTag(Material material, PartKeyProvider part) {
        var tag = material.getPart(part).asIngredient(items).getValues().unwrapKey();
        return tag.map(this::has).orElseGet(() -> this.has(material.getPartItem(part)));
    }

    protected Criterion<InventoryChangeTrigger.TriggerInstance> hasTag(String id) {
        return has(ItemTags.create(Identifier.parse(id)));
    }

    protected ForgeHammerRecipeBuilder forgeHammer(ItemLike input, ItemLike result, int hammerDamage) {
        return new ForgeHammerRecipeBuilder(Ingredient.of(input), 1, new ItemStackTemplate(result.asItem()), hammerDamage);
    }

    protected ForgeHammerRecipeBuilder forgeHammer(ItemLike input, ItemStackTemplate result, int hammerDamage) {
        return new ForgeHammerRecipeBuilder(Ingredient.of(input), 1, result, hammerDamage);
    }

    protected ForgeHammerRecipeBuilder forgeHammer(TagKey<Item> input, ItemStackTemplate result, int hammerDamage) {
        return new ForgeHammerRecipeBuilder(tag(input), 1, result, hammerDamage);
    }

    protected MachineRecipeBuilder machine(MachineRecipeType type) {
        return machine(type, 2, 100);
    }

    protected MachineRecipeBuilder machine(MachineRecipeType type, int eu, int duration) {
        return new MachineRecipeBuilder(fluids, items, type, eu, duration);
    }

    protected MachineRecipeBuilder exportToMachine(ShapedRecipeBuilder recipe, MachineRecipeType machine, int eu, int duration, int division) {
        var result = recipe.result;
        var pattern = recipe.rows;
        var key = recipe.key;

        if (result.count() % division != 0) {
            throw new IllegalArgumentException("Output must be divisible by division");
        }

        var machineRecipe = new MachineRecipeBuilder(
                EmptyHolderGetter.getInstance(),
                EmptyHolderGetter.getInstance(),
                machine, eu, duration)
                        .itemOut(result.item().value(), result.count() / division);
        for (var entry : key.entrySet()) {
            int count = 0;
            for (var row : pattern) {
                for (char c : row.toCharArray()) {
                    if (c == entry.getKey()) {
                        count++;
                    }
                }
            }

            if (count % division != 0) {
                throw new IllegalArgumentException("Input must be divisible by division");
            }

            machineRecipe.itemIn(entry.getValue(), count / division, 1);
        }

        return machineRecipe;
    }

    public MachineRecipeBuilder exportToAssembler(ShapedRecipeBuilder recipe, int eu, int duration) {
        return exportToMachine(recipe, MIMachineRecipeTypes.ASSEMBLER, eu, duration, 1);
    }

    public MachineRecipeBuilder exportToAssembler(ShapedRecipeBuilder recipe) {
        return exportToAssembler(recipe, 8, 200);
    }
}
