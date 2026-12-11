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

package aztech.modern_industrialization.client.blocks.storage.barrel;

import aztech.modern_industrialization.blocks.storage.barrel.BarrelBlockEntity;
import aztech.modern_industrialization.client.util.RenderHelper;
import aztech.modern_industrialization.config.MIClientConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class BarrelRenderer implements BlockEntityRenderer<BarrelBlockEntity, BarrelRenderState> {
    private static final ThreadLocal<Integer> barrelNesting = ThreadLocal.withInitial(() -> 0);

    private final ItemModelResolver itemModelResolver;
    private final int itemNameColor;

    public BarrelRenderer(ItemModelResolver itemModelResolver, int itemNameColor) {
        this.itemModelResolver = itemModelResolver;
        this.itemNameColor = itemNameColor;
    }

    @Override
    public BarrelRenderState createRenderState() {
        return new BarrelRenderState();
    }

    @Override
    public void extractRenderState(BarrelBlockEntity barrel, BarrelRenderState state, float partialTicks, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(barrel, state, partialTicks, cameraPosition, breakProgress);
        state.locked = barrel.isLocked();
        this.itemModelResolver.updateForTopItem(
                state.stackRenderState, barrel.getResource(0).toStack(), ItemDisplayContext.GUI, barrel.getLevel(), null, 0);

        state.sideMask = 0;
        state.itemNameText = null;
        state.amountText = null;
        if (!state.stackRenderState.isEmpty() && MIClientConfig.INSTANCE.barrelContentRendering.getAsBoolean()) {
            var level = barrel.getLevel();
            var pos = barrel.getBlockPos();
            var blockState = barrel.getBlockState();

            for (int i = 0; i != 4; i++) {
                var direction = Direction.from2DDataValue(i);
                if (level != null && !Block.shouldRenderFace(level, pos, blockState, level.getBlockState(pos.relative(direction)), direction)) {
                    continue;
                }
                state.sideMask |= Integer.rotateLeft(1, i);
            }

            var font = Minecraft.getInstance().font;
            String rawName = barrel.getResource(0).toStack().getHoverName().getString();
            final int maxWidth = 100;
            if (font.width(rawName) > maxWidth) {
                rawName = font.plainSubstrByWidth(rawName, maxWidth - font.width("...")) + "...";
            }
            state.itemNameText = Component.literal(rawName).getVisualOrderText();

            String amount = barrel.behaviour.isCreative() ? "∞" : String.valueOf(barrel.getAmountAsLong(0));
            state.amountText = Component.literal(amount).getVisualOrderText();
        }
    }

    @Override
    public void submit(BarrelRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        if (state.locked) {
            RenderHelper.drawLockedTexture(poseStack, submitNodeCollector, itemNameColor);
        }

        if (!MIClientConfig.INSTANCE.barrelContentRendering.getAsBoolean()) {
            return;
        }
        // TODO: this check is likely misplaced
        int nesting = barrelNesting.get();
        if (nesting >= 4) {
            return;
        }

        barrelNesting.set(nesting + 1);

        try {
            if (!state.stackRenderState.isEmpty()) {
                for (int i = 0; i < 4; i++) {
                    if ((state.sideMask & Integer.rotateLeft(1, i)) == 0) {
                        continue;
                    }

                    poseStack.pushPose();
                    poseStack.translate(0.5, 0, 0.5);
                    poseStack.mulPose(Axis.YP.rotationDegrees(-i * 90F));
                    poseStack.scale(0.5F, 0.5F, 0.5F);
                    poseStack.translate(0, 1.125, 1.01);

                    poseStack.last().pose().scale(1, 1, 0.01f);
                    poseStack.last().normal().rotate(Mth.HALF_PI / 2, -1, 0, 0);

                    state.stackRenderState.submit(
                            poseStack, submitNodeCollector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);

                    poseStack.popPose();

                    var font = Minecraft.getInstance().font;

                    if (state.itemNameText != null) {
                        poseStack.pushPose();
                        poseStack.translate(0.5, 1.14, 0.5);
                        poseStack.mulPose(Axis.YP.rotationDegrees((2 - i) * 90F));
                        poseStack.translate(0, 0.15, -0.505);
                        poseStack.scale(-0.01f, -0.01F, -0.01f);

                        float xPosition = (float) (-font.width(state.itemNameText) / 2);
                        submitNodeCollector.submitText(
                                poseStack, xPosition, 36f, state.itemNameText, false, Font.DisplayMode.NORMAL,
                                LightCoordsUtil.FULL_BRIGHT, itemNameColor | 0xFF000000, 0, 0);

                        poseStack.popPose();
                    }

                    if (state.amountText != null) {
                        poseStack.pushPose();
                        poseStack.translate(0.5, 0.5, 0.5);
                        poseStack.mulPose(Axis.YP.rotationDegrees((2 - i) * 90F));
                        poseStack.translate(0, 0.0875, -0.505);
                        poseStack.scale(-0.01f, -0.01F, -0.01f);

                        float xPosition = (float) (-font.width(state.amountText) / 2);
                        submitNodeCollector.submitText(
                                poseStack, xPosition, 36f, state.amountText, false, Font.DisplayMode.NORMAL,
                                LightCoordsUtil.FULL_BRIGHT, 0xFF000000, 0, 0);

                        poseStack.popPose();
                    }
                }
            }
        } finally {
            barrelNesting.set(nesting);
        }
    }
}
