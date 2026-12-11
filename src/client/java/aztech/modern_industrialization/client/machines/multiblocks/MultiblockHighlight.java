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

package aztech.modern_industrialization.client.machines.multiblocks;

import aztech.modern_industrialization.MI;
import aztech.modern_industrialization.client.MIRenderTypes;
import aztech.modern_industrialization.client.util.RenderHelper;
import aztech.modern_industrialization.machines.multiblocks.HatchFlags;
import aztech.modern_industrialization.machines.multiblocks.MultiblockMemberTooltipData;
import aztech.modern_industrialization.machines.multiblocks.SimpleMember;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import org.jspecify.annotations.Nullable;

public class MultiblockHighlight {
    private static final Map<BlockPos, Highlight> highlightQueue = new HashMap<>();
    private static final MultiBufferSource.BufferSource immediate = MultiBufferSource.immediate(new ByteBufferBuilder(128));
    private static final BlockDisplayContext BLOCK_DISPLAY_CONTEXT = BlockDisplayContext.create();
    private static final BlockModelRenderState BLOCK_MODEL_RENDER_STATE = new BlockModelRenderState();
    @Nullable
    private static HighlightTargetPos highlightTargetPos;

    public static void init(IEventBus bus) {
        NeoForge.EVENT_BUS.addListener(MultiblockHighlight::end);
        bus.addListener((RegisterGuiLayersEvent event) -> event.registerAbove(VanillaGuiLayers.HOTBAR, MI.id("multiblock_highlight_tooltip"), MultiblockHighlight::renderTooltipOverlay));
    }

    public static void enqueueErrorHighlight(BlockPos pos, @Nullable BlockState state, @Nullable BlockEntity blockEntity) {
        highlightQueue.put(pos.immutable(), new ErrorHighlight(state != null ? Pair.of(state, blockEntity) : null));
    }

    public static void enqueueHatchHighlight(BlockPos pos) {
        highlightQueue.put(pos.immutable(), new HatchHighlight());
    }

    public static BlockPos enqueueHighlightTargetPos(BlockPos pos, SimpleMember member, @Nullable HatchFlags hatchFlags) {
        if (highlightTargetPos != null) {
            // Use the nearest highlight target position enqueued
            var player = Minecraft.getInstance().player;
            var eyePos = player.getEyePosition();
            double currentDistance = highlightTargetPos.pos().distToCenterSqr(eyePos);
            double newDistance = pos.distToCenterSqr(eyePos);
            if (newDistance > currentDistance) {
                return highlightTargetPos.pos();
            }
        }
        highlightTargetPos = new HighlightTargetPos(pos, member, hatchFlags);
        return pos;
    }

    private static void end(RenderLevelStageEvent.AfterLevel event) {
        if (!highlightQueue.isEmpty()) {
            var minecraft = Minecraft.getInstance();
            var depthTexture = minecraft.getMainRenderTarget().getDepthTexture();
            if (depthTexture != null) {
                RenderSystem.getDevice().createCommandEncoder().clearDepthTexture(depthTexture, 1);
            }
            var poseStack = event.getPoseStack();
            if (poseStack == null) {
                poseStack = new PoseStack();
            }

            poseStack.pushPose();
            poseStack.mulPose(event.getModelViewMatrix());

            if (highlightTargetPos != null) {
                var pos = highlightTargetPos.pos();
                var entry = highlightQueue.get(pos);
                if (entry != null) {
                    poseStack.pushPose();
                    prepareForPos(poseStack, pos);
                    entry.prepare(poseStack);
                    ShapeRenderer.renderShape(poseStack, immediate.getBuffer(RenderTypes.lines()), Shapes.block(), 0, 0, 0, -1, 1);
                    poseStack.popPose();
                }
                highlightTargetPos = null;
            }

            var cameraPos = minecraft.gameRenderer.getMainCamera().position();
            var sortedEntries = new ArrayList<>(highlightQueue.entrySet());
            sortedEntries.sort(Comparator.comparingDouble(e -> e.getKey().distToCenterSqr(cameraPos)));
            var submitStorage = minecraft.gameRenderer.getSubmitNodeStorage();
            var cameraRenderState = event.getLevelRenderState().cameraRenderState;
            for (var entry : sortedEntries) {
                poseStack.pushPose();
                prepareForPos(poseStack, entry.getKey());
                entry.getValue().prepare(poseStack);
                entry.getValue().render(poseStack, submitStorage, cameraRenderState);
                poseStack.popPose();
            }

            poseStack.popPose();
            immediate.endBatch(MIRenderTypes.cutoutHighlight());
            minecraft.gameRenderer.getFeatureRenderDispatcher().renderAllFeatures();
            immediate.endBatch(MIRenderTypes.translucentHighlight());
            immediate.endBatch(RenderTypes.lines());
            highlightQueue.clear();
        }
    }

    private static void prepareForPos(PoseStack poseStack, BlockPos pos) {
        var cameraPos = Minecraft.getInstance().gameRenderer.getMainCamera().position();
        double x = pos.getX() - cameraPos.x;
        double y = pos.getY() - cameraPos.y;
        double z = pos.getZ() - cameraPos.z;
        poseStack.translate(x, y, z);
    }

    private static void renderTooltipOverlay(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        if (!Minecraft.getInstance().options.hideGui &&
                highlightTargetPos != null) {
            var image = new MultiblockMemberTooltipData(
                    Minecraft.getInstance().level.registryAccess(),
                    highlightTargetPos.member(),
                    highlightTargetPos.hatchFlags());
            graphics.tooltip(Minecraft.getInstance().font, List.of(ClientTooltipComponent.create(image)), graphics.guiWidth() / 2, graphics.guiHeight() / 2, DefaultTooltipPositioner.INSTANCE, null);
        }
    }

    private record HighlightTargetPos(BlockPos pos, SimpleMember member, @Nullable HatchFlags hatchFlags) {}

    private interface Highlight {
        void prepare(PoseStack poseStack);

        void render(PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraRenderState);
    }

    private record ErrorHighlight(@Nullable Pair<BlockState, @Nullable BlockEntity> value) implements Highlight {
        @Override
        public void prepare(PoseStack poseStack) {
            poseStack.translate(0.25, 0.25, 0.25);
            poseStack.scale(0.5f, 0.5f, 0.5f);
        }

        @Override
        public void render(PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraRenderState) {
            if (value == null) {
                RenderHelper.drawCube(poseStack, immediate, 1, 50f / 256, 50f / 256, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            } else {
                var state = value.getFirst();
                var blockEntity = value.getSecond();
                var berDispatcher = Minecraft.getInstance().getBlockEntityRenderDispatcher();
                if (blockEntity != null) {
                    var renderer = berDispatcher.getRenderer(blockEntity);
                    if (renderer != null) {
                        var renderState = renderer.createRenderState();
                        renderer.extractRenderState(blockEntity, renderState, 0, cameraRenderState.pos, null);
                        renderer.submit(renderState, poseStack, collector, cameraRenderState);
                        return;
                    }
                }
                BLOCK_MODEL_RENDER_STATE.clear();
                Minecraft.getInstance().getBlockModelResolver().update(BLOCK_MODEL_RENDER_STATE, state, BLOCK_DISPLAY_CONTEXT);
                BLOCK_MODEL_RENDER_STATE.submitMultiLayer(poseStack, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
            }
        }
    }

    private record HatchHighlight() implements Highlight {
        @Override
        public void prepare(PoseStack poseStack) {
            poseStack.translate(-0.005, -0.005, -0.005);
            poseStack.scale(1.01f, 1.01f, 1.01f);
        }

        @Override
        public void render(PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraRenderState) {
            RenderHelper.drawOverlay(poseStack, immediate, OverlayTexture.NO_OVERLAY);
        }
    }
}
