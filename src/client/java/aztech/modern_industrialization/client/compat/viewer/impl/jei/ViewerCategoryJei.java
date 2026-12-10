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

package aztech.modern_industrialization.client.compat.viewer.impl.jei;

import aztech.modern_industrialization.MI;
import aztech.modern_industrialization.client.compat.viewer.abstraction.ViewerCategory;
import aztech.modern_industrialization.client.machines.gui.MachineScreen;
import aztech.modern_industrialization.thirdparty.fabrictransfer.api.fluid.FluidVariant;
import aztech.modern_industrialization.thirdparty.fabrictransfer.api.item.ItemVariant;
import aztech.modern_industrialization.thirdparty.fabrictransfer.api.storage.TransferVariant;
import aztech.modern_industrialization.util.TextHelper;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Stream;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.placement.HorizontalAlignment;
import mezz.jei.api.gui.placement.VerticalAlignment;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.crafting.FluidIngredient;
import net.neoforged.neoforge.fluids.crafting.display.FluidStackContentsFactory;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.resource.Resource;
import org.jspecify.annotations.Nullable;

class ViewerCategoryJei<D> extends AbstractRecipeCategory<D> {
    private final IJeiHelpers helpers;
    public final ViewerCategory<D> wrapped;
    public final IRecipeType<D> recipeType;
    private final IDrawable fluidSlot;

    public ViewerCategoryJei(IJeiHelpers helpers, ViewerCategory<D> wrapped) {
        super(
                IRecipeType.create(wrapped.id.getNamespace(), wrapped.id.getPath(), wrapped.dataClass),
                wrapped.title,
                DrawableIcon.create(helpers.getGuiHelper(), wrapped.icon),
                wrapped.width - 8,
                wrapped.height - 8);

        this.helpers = helpers;
        this.wrapped = wrapped;
        this.recipeType = IRecipeType.create(wrapped.id.getNamespace(), wrapped.id.getPath(), wrapped.dataClass);

        var guiHelper = helpers.getGuiHelper();
        this.fluidSlot = guiHelper.createDrawable(MachineScreen.SLOT_ATLAS, 18, 0, 18, 18);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, D recipe, IFocusGroup focuses) {
        wrapped.buildLayout(recipe, new ViewerCategory.LayoutBuilder() {
            @Override
            public ViewerCategory.SlotBuilder inputSlot(int x, int y) {
                return slot(RecipeIngredientRole.INPUT, x, y);
            }

            @Override
            public ViewerCategory.SlotBuilder outputSlot(int x, int y) {
                return slot(RecipeIngredientRole.OUTPUT, x, y);
            }

            @Override
            public void invisibleInput(Ingredient ingredient, int count) {
                builder.addInvisibleIngredients(RecipeIngredientRole.INPUT)
                        .add(stack);
            }

            @Override
            public void invisibleOutput(Ingredient ingredient, int count) {
                builder.addInvisibleIngredients(RecipeIngredientRole.OUTPUT)
                        .add(stack);
            }

            @Override
            public void scrollableSlots(int cols, int rows, List<ItemStack> stacks) {
                for (var stack : stacks) {
                    builder.addInputSlot().add(stack);
                }
            }

            private ViewerCategory.SlotBuilder slot(RecipeIngredientRole role, int x, int y) {
                var slotBuilder = builder.addSlot(role, x - 4, y - 4)
                        .setStandardSlotBackground();

                return new ViewerCategory.SlotBuilder() {
                    @Override
                    public ViewerCategory.SlotBuilder resource(Resource resource) {
                        if (resource instanceof ItemResource item) {
                            item(item.toStack());
                        } else if (resource instanceof FluidResource fluid) {
                            if (!fluid.isEmpty()) {
                                // Use 1000 as the amount to make JEI render the full sprite
                                slotBuilder.add(fluid.getFluid(), FluidType.BUCKET_VOLUME, fluid.getComponentsPatch());
                            }
                            slotBuilder.setBackground(fluidSlot, -1, -1);
                        } else {
                            throw new IllegalArgumentException("Unknown resource type: " + resource.getClass());
                        }
                        return this;
                    }

                    private static void addProbability(IRecipeSlotBuilder slot, float probability) {
                        slot.addRichTooltipCallback((recipeSlotView, tooltip) -> {
                            var input = recipeSlotView.getRole() == RecipeIngredientRole.INPUT;
                            var probabilityLine = TextHelper.getProbabilityTooltip(probability, input);
                            if (probabilityLine != null) {
                                tooltip.add(probabilityLine);
                            }
                        });
                    }

                    @Override
                    public ViewerCategory.SlotBuilder fluid(FluidResource fluid, long amount, float probability) {
                        slotBuilder.add(fluid.getFluid(), amount, fluid.getComponentsPatch());
                        // This call displays the full sprite (instead of JEI's partial rendering)
                        slotBuilder.setFluidRenderer(1, false, 16, 16);
                        addProbability(slotBuilder, probability);
                        slotBuilder.setBackground(fluidSlot, -1, -1);
                        return this;
                    }

                    @Override
                    public ViewerCategory.SlotBuilder fluid(FluidIngredient ingredient, long amount, float probability) {
                        var context = SlotDisplayContext.fromLevel(Objects.requireNonNull(Minecraft.getInstance().level));
                        ingredient.display().resolve(context, FluidStackContentsFactory.INSTANCE).forEach(fs -> {
                            slotBuilder.add(fs.getFluid(), amount, fs.getComponentsPatch());
                        });
                        // This call displays the full sprite (instead of JEI's partial rendering)
                        slotBuilder.setFluidRenderer(1, false, 16, 16);
                        addProbability(slotBuilder, probability);
                        slotBuilder.setBackground(fluidSlot, -1, -1);
                        return this;
                    }

                    private ViewerCategory.SlotBuilder items(List<ItemStack> stacks, float probability) {
                        slotBuilder.addItemStacks(stacks);
                        addProbability(slotBuilder, probability);
                        return this;
                    }

                    @Override
                    public ViewerCategory.SlotBuilder item(ItemStack stack, float probability) {
                        return items(List.of(stack), probability);
                    }

                    @Override
                    public ViewerCategory.SlotBuilder ingredient(Ingredient ingredient, long amount, float probability) {
                        var context = SlotDisplayContext.fromLevel(Objects.requireNonNull(Minecraft.getInstance().level));
                        return items(ingredient.display().resolve(context, SlotDisplay.ItemStackContentsFactory.INSTANCE).map(i -> {
                            var cp = i.copy();
                            cp.setCount((int) amount);
                            return cp;
                        }).toList(), probability);
                    }

                    @Override
                    public ViewerCategory.SlotBuilder removeBackground() {
                        slotBuilder.setBackground(helpers.getGuiHelper().createBlankDrawable(0, 0), 0, 0);
                        return this;
                    }

                    @Override
                    public ViewerCategory.SlotBuilder markCatalyst() {
                        return this;
                    }
                };
            }
        });
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, D recipe, IFocusGroup focuses) {
        wrapped.buildLayout(recipe, new ViewerCategory.LayoutBuilder() {
            @Override
            public ViewerCategory.SlotBuilder inputSlot(int x, int y) {
                return new ViewerCategory.SlotBuilder.NoOp();
            }

            @Override
            public ViewerCategory.SlotBuilder outputSlot(int x, int y) {
                return new ViewerCategory.SlotBuilder.NoOp();
            }

            @Override
            public void invisibleInput(Ingredient ingredient, int count) {}

            @Override
            public void invisibleOutput(Ingredient ingredient, int count) {}

            @Override
            public void scrollableSlots(int cols, int rows, List<SizedIngredient> ingredients) {
                var slots = builder.getRecipeSlots().getSlots(RecipeIngredientRole.INPUT);
                var scrollWidget = builder.addScrollGridWidget(slots, cols, rows);
                scrollWidget.setPosition(0, 0, getWidth(), getHeight(), HorizontalAlignment.CENTER, VerticalAlignment.BOTTOM);
            }
        });
    }

    @Override
    public void draw(D recipe, IRecipeSlotsView recipeSlotsView, GuiGraphicsExtractor guiGraphics, double mouseX, double mouseY) {
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(-4, -4);

        wrapped.buildWidgets(recipe, new ViewerCategory.WidgetList() {
            @Override
            public void text(Component text, float x, float y, ViewerCategory.TextAlign align, boolean shadow, boolean overrideColor,
                    @Nullable Component tooltip) {
                var font = Minecraft.getInstance().font;
                var width = font.width(text);
                var alignedX = switch (align) {
                    case LEFT -> x;
                    case CENTER -> x - width / 2f;
                    case RIGHT -> x - width;
                };

                guiGraphics.text(font, text, (int) alignedX, (int) y, overrideColor ? 0xFF404040 : -1, shadow);
            }

            @Override
            public void arrow(int x, int y) {
                texture(MI.id("textures/gui/jei/arrow.png"), x, y, 0, 17, 24, 17);
            }

            @Override
            public void texture(Identifier loc, int x, int y, int u, int v, int width, int height) {
                IDrawableStatic drawable = helpers.getGuiHelper().createDrawable(loc, u, v, width, height);
                drawable.draw(guiGraphics, x, y);
            }

            @Override
            public void drawable(Consumer<GuiGraphicsExtractor> widget) {
                widget.accept(guiGraphics);
            }

            @Override
            public void tooltip(int x, int y, int w, int h, List<Component> tooltip) {}

            @Override
            public void scrollableSlots(int cols, int rows, List<SizedIngredient> ingredients) {}
        });

        guiGraphics.pose().popMatrix();
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltips, D recipe, IRecipeSlotsView recipeSlotsView, double jeiMouseX, double jeiMouseY) {
        double mouseX = jeiMouseX + 4;
        double mouseY = jeiMouseY + 4;

        wrapped.buildWidgets(recipe, new ViewerCategory.WidgetList() {
            @Override
            public void text(Component text, float x, float y, ViewerCategory.TextAlign align, boolean shadow, boolean overrideColor,
                    @Nullable Component tooltip) {
                if (tooltip != null) {
                    var font = Minecraft.getInstance().font;
                    // TOOD: should use alignedX
                    if (x <= mouseX && y <= mouseY && mouseX <= x + font.width(text) && mouseY <= y + font.lineHeight) {
                        tooltips.add(tooltip);
                    }
                }
            }

            @Override
            public void arrow(int x, int y) {}

            @Override
            public void texture(Identifier loc, int x, int y, int u, int v, int width, int height) {}

            @Override
            public void drawable(Consumer<GuiGraphicsExtractor> widget) {}

            @Override
            public void tooltip(int x, int y, int w, int h, List<Component> tooltip) {
                if (x <= mouseX && y <= mouseY && mouseX <= x + w && mouseY <= y + h) {
                    tooltips.addAll(tooltip);
                }
            }

            @Override
            public void scrollableSlots(int cols, int rows, List<SizedIngredient> ingredients) {}
        });
    }

    @Override
    public Identifier getIdentifier(D recipe) {
        return wrapped.getRecipeId(recipe);
    }
}
