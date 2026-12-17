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

package aztech.modern_industrialization.datagen.recipe.compat;

import aztech.modern_industrialization.MI;
import aztech.modern_industrialization.MIFluids;
import aztech.modern_industrialization.MIItem;
import aztech.modern_industrialization.machines.init.MIMachineRecipeTypes;
import aztech.modern_industrialization.machines.recipe.MachineRecipeBuilder;
import aztech.modern_industrialization.materials.MIMaterials;
import aztech.modern_industrialization.materials.part.MIParts;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.Tags;

public class CreateCompatRecipes extends CompatRecipesProvider {
    public CreateCompatRecipes(HolderLookup.Provider registries, RecipeOutput recipeOutput) {
        super(registries, recipeOutput, "create");
    }

    @Override
    protected void generate() {
        addMiRecipe(MIMachineRecipeTypes.PACKER, "#c:nuggets/zinc", 9, "create:zinc_ingot", 1, 2, 200);
        addMiRecipe(MIMachineRecipeTypes.PACKER, "#c:ingots/zinc", 9, "create:zinc_block", 1, 2, 200);
        addMiRecipe(MIMachineRecipeTypes.PACKER, "#c:raw_materials/zinc", 9, "create:raw_zinc_block", 1, 2, 200);
        addMiRecipe(MIMachineRecipeTypes.PACKER, "create:andesite_alloy", 9, "create:andesite_alloy_block", 1, 2, 200);
        addMiRecipe(MIMachineRecipeTypes.UNPACKER, "#c:ingots/zinc", "create:zinc_nugget", 9, 2, 200);
        addMiRecipe(MIMachineRecipeTypes.UNPACKER, "#c:storage_blocks/zinc", "create:zinc_ingot", 9, 2, 200);
        addMiRecipe(MIMachineRecipeTypes.UNPACKER, "#c:storage_blocks/raw_zinc", "create:raw_zinc", 9, 2, 200);
        addMiRecipe(MIMachineRecipeTypes.UNPACKER, "#c:storage_blocks/andesite_alloy", "create:andesite_alloy", 9, 2, 200);

        addMiRecipe(MIMachineRecipeTypes.MACERATOR, "#c:ores/zinc", "create:raw_zinc", 3, 2, 200);
        addCompatRecipe("macerator/raw_zinc_to_crushed_raw_zinc", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.MACERATOR, 2, 100)
                .itemIn(conventionTag("raw_materials/zinc"), 1)
                .itemOut(itemInstance("create:crushed_raw_zinc"), 1)
                .itemOut(itemInstance("create:crushed_raw_zinc"), 1, 0.5f));

        addCompatRecipe("mixer/andesite_alloy/iron", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.MIXER, 2, 100)
                .itemIn(Items.ANDESITE, 1)
                .itemIn(Tags.Items.NUGGETS_IRON, 1)
                .itemOut(itemInstance("create:andesite_alloy"), 1));
        addCompatRecipe("mixer/andesite_alloy/zinc", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.MIXER, 2, 100)
                .itemIn(Items.ANDESITE, 1)
                .itemIn(conventionTag("nuggets/zinc"), 1)
                .itemOut(itemInstance("create:andesite_alloy"), 1));

        addMiRecipe(MIMachineRecipeTypes.COMPRESSOR, "#c:ingots/brass", "create:brass_sheet", 1, 2, 100);

        addCompatRecipe("macerator/wheat_to_wheat_flour", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.MACERATOR, 2, 100)
                .itemIn(Items.WHEAT, 1)
                .itemOut(itemInstance("create:wheat_flour"), 1)
                .itemOut(itemInstance("create:wheat_flour"), 2, 0.25f)
                .itemOut(Items.WHEAT_SEEDS, 1, 0.25f));
        addCompatRecipe("mixer/dough", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.MIXER, 2, 100)
                .itemIn(item("create:wheat_flour"), 1)
                .fluidIn(Fluids.WATER, 1000)
                .itemOut(itemInstance("create:dough"), 1));

        addCompatRecipe("macerator/netherrack_to_cinder_flour", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.MACERATOR, 2, 100)
                .itemIn(Items.NETHERRACK, 1)
                .itemOut(itemInstance("create:cinder_flour"), 1)
                .itemOut(itemInstance("create:cinder_flour"), 1, 0.5f));

        addCompatRecipe("macerator/obsidian_to_powdered_obsidian", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.MACERATOR, 2, 100)
                .itemIn(Items.OBSIDIAN, 1)
                .itemOut(itemInstance("create:powdered_obsidian"), 1)
                .itemOut(Items.OBSIDIAN, 1, 0.75f));

        addCompatRecipe("macerator/asurine", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.MACERATOR, 8, 100)
                .itemIn(tag("#create:stone_types/asurine"), 1)
                .itemOut(itemInstance("create:crushed_raw_zinc"), 1, 0.3f)
                .itemOut(itemInstance("create:zinc_nugget"), 1, 0.3f));
        addCompatRecipe("macerator/crimsite", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.MACERATOR, 8, 100)
                .itemIn(tag("#create:stone_types/crimsite"), 1)
                .itemOut(MIMaterials.IRON.getPart(MIParts.DUST), 1, 0.4f)
                .itemOut(MIMaterials.IRON.getPart(MIParts.TINY_DUST), 1, 0.4f));
        addCompatRecipe("macerator/ochrum", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.MACERATOR, 8, 100)
                .itemIn(tag("#create:stone_types/ochrum"), 1)
                .itemOut(MIMaterials.GOLD.getPart(MIParts.DUST), 1, 0.2f)
                .itemOut(MIMaterials.GOLD.getPart(MIParts.TINY_DUST), 1, 0.2f));
        addCompatRecipe("macerator/veridium", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.MACERATOR, 8, 100)
                .itemIn(tag("#create:stone_types/veridium"), 1)
                .itemOut(MIMaterials.COPPER.getPart(MIParts.DUST), 1, 0.8f)
                .itemOut(MIMaterials.COPPER.getPart(MIParts.TINY_DUST), 1, 0.8f));

        addCompatRecipe("mixer/pulp", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.MIXER, 2, 100)
                .itemIn(tag("#create:pulpifiable"), 4)
                .fluidIn(Fluids.WATER, 250)
                .itemOut(itemInstance("create:pulp"), 1));
        addMiRecipe(MIMachineRecipeTypes.COMPRESSOR, "create:pulp", "create:cardboard", 1, 2, 100);
        addMiRecipe(MIMachineRecipeTypes.COMPRESSOR, "create:cardboard", 4, "create:cardboard_block", 1, 2, 100);
        addMiRecipe(MIMachineRecipeTypes.UNPACKER, "create:cardboard_block", "create:cardboard", 4, 2, 200);

        casing("#c:stripped_logs", "create:andesite_alloy", "create:andesite_casing");
        casing("#c:stripped_woods", "create:andesite_alloy", "create:andesite_casing");
        casing("#c:stripped_logs", "#c:ingots/brass", "create:brass_casing");
        casing("#c:stripped_woods", "#c:ingots/brass", "create:brass_casing");
        casing("#c:stripped_logs", "#c:ingots/copper", "create:copper_casing");
        casing("#c:stripped_woods", "#c:ingots/copper", "create:copper_casing");
        casing("create:brass_casing", "create:sturdy_sheet", "create:railway_casing");

        addCompatRecipe("chemical_reactor/rose_quartz", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.CHEMICAL_REACTOR, 8, 100)
                .itemIn(conventionTag("gems/quartz"), 1)
                .fluidIn(MIFluids.MOLTEN_REDSTONE, 90 * 8)
                .itemOut(itemInstance("create:rose_quartz"), 1));
        addCompatRecipe("chemical_reactor/polished_rose_quartz", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.CHEMICAL_REACTOR, 8, 100)
                .itemIn(item("create:rose_quartz"), 1)
                .itemIn(MIItem.WAX, 1)
                .itemOut(itemInstance("create:polished_rose_quartz"), 1));
        ShapelessRecipeBuilder.shapeless(items, RecipeCategory.MISC, itemInstance("create:polished_rose_quartz"))
                .requires(item("create:rose_quartz"))
                .requires(MIItem.WAX)
                .save(output, MI.id("craft/polished_rose_quartz").toString());
        addCompatRecipe("assembler/electron_tube", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.ASSEMBLER, 8, 100)
                .itemIn(conventionTag("plates/iron"), 1)
                .itemIn(item("create:polished_rose_quartz"), 1)
                .itemOut(itemInstance("create:electron_tube"), 1));

        addMiRecipe(MIMachineRecipeTypes.COMPRESSOR, "minecraft:dried_kelp", 6, "create:belt_connector", 1, 2, 100);
        addMiRecipe(MIMachineRecipeTypes.COMPRESSOR, "modern_industrialization:rubber_sheet", 6, "create:belt_connector", 1, 2, 100);
        ShapedRecipeBuilder.shaped(items, RecipeCategory.MISC, itemInstance("create:belt_connector"))
                .pattern("rrr")
                .pattern("rrr")
                .define('r', MIItem.RUBBER_SHEET)
                .save(output, MI.id("craft/belt").toString());

        addCuttingRecipe("create:andesite_alloy", "create:shaft", 6);

        addCompatRecipe("assembler/cogwheel", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.ASSEMBLER, 8, 100)
                .itemIn(item("create:shaft"), 1)
                .itemIn(ItemTags.PLANKS, 1)
                .itemOut(itemInstance("create:cogwheel"), 1));
        addCompatRecipe("assembler/large_cogwheel", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.ASSEMBLER, 8, 100)
                .itemIn(item("create:cogwheel"), 1)
                .itemIn(ItemTags.PLANKS, 1)
                .itemOut(itemInstance("create:large_cogwheel"), 1));

        addCompatRecipe("assembler/precision_mechanism", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.ASSEMBLER, 8, 500)
                .itemIn(conventionTag("plates/gold"), 1)
                .itemIn(item("create:cogwheel"), 5)
                .itemIn(item("create:large_cogwheel"), 5)
                .itemIn(MIMaterials.IRON.getPart(MIParts.BOLT).asIngredient(items), 5)
                .itemOut(itemInstance("create:precision_mechanism"), 1, 0.8f));
    }

    private void casing(String block, String item, String output) {
        addCompatRecipe("assembler/casing/%s".formatted(formatRecipePath(block, output)), new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.ASSEMBLER, 8, 100)
                .itemIn(itemOrTag(block), 1)
                .itemIn(itemOrTag(item), 1)
                .itemOut(itemInstance(output), 1));
    }

    public static class Runner extends RecipeProvider.Runner {
        public Runner(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> registries) {
            super(packOutput, registries);
        }

        @Override
        protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
            return new CreateCompatRecipes(registries, output);
        }

        @Override
        public String getName() {
            return "Create Compat Recipes";
        }
    }
}
