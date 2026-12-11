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

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;

import java.util.concurrent.CompletableFuture;

public class CreateCompatRecipes extends CompatRecipesProvider {
    public CreateCompatRecipes(HolderLookup.Provider registries, RecipeOutput recipeOutput) {
        super(registries, recipeOutput, "create");
    }

    @Override
    protected void generate() {
        // TODO 26.1: create mod
//        addMiRecipe(MIMachineRecipeTypes.PACKER, "#c:nuggets/zinc", 9, "create:zinc_ingot", 1, 2, 200);
//        addMiRecipe(MIMachineRecipeTypes.PACKER, "#c:ingots/zinc", 9, "create:zinc_block", 1, 2, 200);
//        addMiRecipe(MIMachineRecipeTypes.PACKER, "#c:raw_materials/zinc", 9, "create:raw_zinc_block", 1, 2, 200);
//        addMiRecipe(MIMachineRecipeTypes.PACKER, "create:andesite_alloy", 9, "create:andesite_alloy_block", 1, 2, 200);
//        addMiRecipe(MIMachineRecipeTypes.UNPACKER, "#c:ingots/zinc", "create:zinc_nugget", 9, 2, 200);
//        addMiRecipe(MIMachineRecipeTypes.UNPACKER, "#c:storage_blocks/zinc", "create:zinc_ingot", 9, 2, 200);
//        addMiRecipe(MIMachineRecipeTypes.UNPACKER, "#c:storage_blocks/raw_zinc", "create:raw_zinc", 9, 2, 200);
//        addMiRecipe(MIMachineRecipeTypes.UNPACKER, "#c:storage_blocks/andesite_alloy", "create:andesite_alloy", 9, 2, 200);
//
//        addMiRecipe(MIMachineRecipeTypes.MACERATOR, "#c:ores/zinc", "create:raw_zinc", 3, 2, 200);
//        addCompatRecipe("macerator/raw_zinc_to_crushed_raw_zinc", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.MACERATOR, 2, 100)
//                .itemIn("#c:raw_materials/zinc", 1)
//                .itemOut("create:crushed_raw_zinc", 1)
//                .itemOut("create:crushed_raw_zinc", 1, 0.5f));
//
//        addCompatRecipe("mixer/andesite_alloy/iron", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.MIXER, 2, 100)
//                .itemIn("minecraft:andesite", 1)
//                .itemIn("#c:nuggets/iron", 1)
//                .itemOut("create:andesite_alloy", 1));
//        addCompatRecipe("mixer/andesite_alloy/zinc", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.MIXER, 2, 100)
//                .itemIn("minecraft:andesite", 1)
//                .itemIn("#c:nuggets/zinc", 1)
//                .itemOut("create:andesite_alloy", 1));
//
//        addMiRecipe(MIMachineRecipeTypes.COMPRESSOR, "#c:ingots/brass", "create:brass_sheet", 1, 2, 100);
//
//        addCompatRecipe("macerator/wheat_to_wheat_flour", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.MACERATOR, 2, 100)
//                .itemIn("minecraft:wheat", 1)
//                .itemOut("create:wheat_flour", 1)
//                .itemOut("create:wheat_flour", 2, 0.25f)
//                .itemOut("minecraft:wheat_seeds", 1, 0.25f));
//        addCompatRecipe("mixer/dough", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.MIXER, 2, 100)
//                .itemIn("create:wheat_flour", 1)
//                .fluidIn(Fluids.WATER, 1000)
//                .itemOut("create:dough", 1));
//
//        addCompatRecipe("macerator/netherrack_to_cinder_flour", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.MACERATOR, 2, 100)
//                .itemIn("minecraft:netherrack", 1)
//                .itemOut("create:cinder_flour", 1)
//                .itemOut("create:cinder_flour", 1, 0.5f));
//
//        addCompatRecipe("macerator/obsidian_to_powdered_obsidian", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.MACERATOR, 2, 100)
//                .itemIn("minecraft:obsidian", 1)
//                .itemOut("create:powdered_obsidian", 1)
//                .itemOut("minecraft:obsidian", 1, 0.75f));
//
//        addCompatRecipe("macerator/asurine", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.MACERATOR, 8, 100)
//                .itemIn("#create:stone_types/asurine", 1)
//                .itemOut("create:crushed_raw_zinc", 1, 0.3f)
//                .itemOut("create:zinc_nugget", 1, 0.3f));
//        addCompatRecipe("macerator/crimsite", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.MACERATOR, 8, 100)
//                .itemIn("#create:stone_types/crimsite", 1)
//                .itemOut("modern_industrialization:iron_dust", 1, 0.4f)
//                .itemOut("modern_industrialization:iron_tiny_dust", 1, 0.4f));
//        addCompatRecipe("macerator/ochrum", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.MACERATOR, 8, 100)
//                .itemIn("#create:stone_types/ochrum", 1)
//                .itemOut("modern_industrialization:gold_dust", 1, 0.2f)
//                .itemOut("modern_industrialization:gold_tiny_dust", 1, 0.2f));
//        addCompatRecipe("macerator/veridium", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.MACERATOR, 8, 100)
//                .itemIn("#create:stone_types/veridium", 1)
//                .itemOut("modern_industrialization:copper_dust", 1, 0.8f)
//                .itemOut("modern_industrialization:copper_tiny_dust", 1, 0.8f));
//
//        addCompatRecipe("mixer/pulp", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.MIXER, 2, 100)
//                .itemIn("#create:pulpifiable", 4)
//                .fluidIn(Fluids.WATER, 250)
//                .itemOut("create:pulp", 1));
//        addMiRecipe(MIMachineRecipeTypes.COMPRESSOR, "create:pulp", "create:cardboard", 1, 2, 100);
//        addMiRecipe(MIMachineRecipeTypes.COMPRESSOR, "create:cardboard", 4, "create:cardboard_block", 1, 2, 100);
//        addMiRecipe(MIMachineRecipeTypes.UNPACKER, "create:cardboard_block", "create:cardboard", 4, 2, 200);
//
//        casing("#c:stripped_logs", "create:andesite_alloy", "create:andesite_casing");
//        casing("#c:stripped_woods", "create:andesite_alloy", "create:andesite_casing");
//        casing("#c:stripped_logs", "#c:ingots/brass", "create:brass_casing");
//        casing("#c:stripped_woods", "#c:ingots/brass", "create:brass_casing");
//        casing("#c:stripped_logs", "#c:ingots/copper", "create:copper_casing");
//        casing("#c:stripped_woods", "#c:ingots/copper", "create:copper_casing");
//        casing("create:brass_casing", "create:sturdy_sheet", "create:railway_casing");
//
//        addCompatRecipe("chemical_reactor/rose_quartz", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.CHEMICAL_REACTOR, 8, 100)
//                .itemIn("#c:gems/quartz", 1)
//                .fluidIn(MIFluids.MOLTEN_REDSTONE, 90 * 8)
//                .itemOut("create:rose_quartz", 1));
//        addCompatRecipe("chemical_reactor/polished_rose_quartz", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.CHEMICAL_REACTOR, 8, 100)
//                .itemIn("create:rose_quartz", 1)
//                .itemIn("modern_industrialization:wax", 1)
//                .itemOut("create:polished_rose_quartz", 1));
//        addCompatRecipe("craft/polished_rose_quartz", new ShapelessRecipeBuilder("create:polished_rose_quartz", 1)
//                .requires("create:rose_quartz").requires(MIItem.WAX));
//        addCompatRecipe("assembler/electron_tube", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.ASSEMBLER, 8, 100)
//                .itemIn("#c:plates/iron", 1)
//                .itemIn("create:polished_rose_quartz", 1)
//                .itemOut("create:electron_tube", 1));
//
//        addMiRecipe(MIMachineRecipeTypes.COMPRESSOR, "minecraft:dried_kelp", 6, "create:belt_connector", 1, 2, 100);
//        addMiRecipe(MIMachineRecipeTypes.COMPRESSOR, "modern_industrialization:rubber_sheet", 6, "create:belt_connector", 1, 2, 100);
//        addCompatRecipe("craft/belt", new ShapedRecipeJson("create:belt_connector", 1, "rrr", "rrr")
//                .addInput('r', "modern_industrialization:rubber_sheet"));
//
//        addCuttingRecipe("create:andesite_alloy", "create:shaft", 6);
//
//        addCompatRecipe("assembler/cogwheel", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.ASSEMBLER, 8, 100)
//                .itemIn("create:shaft", 1)
//                .itemIn("#minecraft:planks", 1)
//                .itemOut("create:cogwheel", 1));
//        addCompatRecipe("assembler/large_cogwheel", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.ASSEMBLER, 8, 100)
//                .itemIn("create:cogwheel", 1)
//                .itemIn("#minecraft:planks", 1)
//                .itemOut("create:large_cogwheel", 1));
//
//        addCompatRecipe("assembler/precision_mechanism", new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.ASSEMBLER, 8, 500)
//                .itemIn("#c:plates/gold", 1)
//                .itemIn("create:cogwheel", 5)
//                .itemIn("create:large_cogwheel", 5)
//                .itemIn("modern_industrialization:iron_bolt", 5)
//                .itemOut("create:precision_mechanism", 1, 0.8f));
    }

//    private void casing(String block, String item, String output) {
//        addCompatRecipe("assembler/casing/%s".formatted(formatRecipePath(block, output)), new MachineRecipeBuilder(fluids, items, MIMachineRecipeTypes.ASSEMBLER, 8, 100)
//                .itemIn(block, 1)
//                .itemIn(item, 1)
//                .itemOut(output, 1));
//    }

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
