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

import aztech.modern_industrialization.MITags;
import aztech.modern_industrialization.client.machines.MachineBlockEntityRenderer;
import aztech.modern_industrialization.config.MIClientConfig;
import aztech.modern_industrialization.machines.MachineBlock;
import aztech.modern_industrialization.machines.multiblocks.HatchBlockEntity;
import aztech.modern_industrialization.machines.multiblocks.HatchFlags;
import aztech.modern_industrialization.machines.multiblocks.HatchType;
import aztech.modern_industrialization.machines.multiblocks.MultiblockMachineBlockEntity;
import aztech.modern_industrialization.machines.multiblocks.ShapeMatcher;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

public class MultiblockMachineBER extends MachineBlockEntityRenderer<MultiblockMachineBlockEntity> {
    public MultiblockMachineBER(BlockEntityRendererProvider.Context ctx) {
        super(ctx);
    }

    // TODO 26.1
//    @Override
//    public void render(MultiblockMachineBlockEntity be, float tickDelta, PoseStack matrices, MultiBufferSource vcp, int light, int overlay) {
//        super.render(be, tickDelta, matrices, vcp, light, overlay);
//
//        int maxHighlightDistance = MIClientConfig.INSTANCE.maxMultiblockHighlightOverlayRange.getAsInt();
//        if (maxHighlightDistance == 0) {
//            return;
//        }
//
//        // Only render if holding a wrench AND if the shape is not valid.
//        boolean drawHighlights = isHoldingWrench() && !be.isShapeValid();
//        HatchType hatchType = getHeldHatchType();
//        if (drawHighlights || hatchType != null) {
//            ShapeMatcher matcher = be.createShapeMatcher();
//            var player = Minecraft.getInstance().player;
//
//            for (BlockPos pos : matcher.getPositions()) {
//                if (player != null && player.distanceToSqr(pos.getX(), pos.getY(), pos.getZ()) > maxHighlightDistance * maxHighlightDistance) {
//                    // Skip blocks that are far from the player to mitigate FPS drops.
//                    continue;
//                }
//
//                boolean visible = false;
//                HatchFlags hatchFlag = matcher.getHatchFlags(pos);
//                if (hatchType != null) {
//                    if (MIClientConfig.INSTANCE.hatchPlacementOverlay.getAsBoolean() && hatchFlag != null && hatchFlag.allows(hatchType)) {
//                        // Highlight placeable hatches in green
//                        MultiblockHighlight.enqueueHatchHighlight(pos);
//                        visible = true;
//                    }
//                }
//                if (drawHighlights) {
//                    if (!matcher.matches(pos, be.getLevel())) {
//                        var existingState = be.getLevel().getBlockState(pos);
//                        if (existingState.isAir() || /* approximate check for e.g. grass and snow */ existingState.canBeReplaced()) {
//                            // Enqueue state preview
//                            var member = matcher.getSimpleMember(pos);
//                            var state = ShapeMatcher.toWorldState(be.getLevel(), pos, member.getPreviewState(), matcher.controllerDirection);
//                            var blockEntity = member.newBlockEntity(be.getLevel().registryAccess(), be.getLevel(), pos, state);
//                            MultiblockHighlight.enqueueErrorHighlight(pos, state, blockEntity);
//                        } else {
//                            // Enqueue red cube
//                            MultiblockHighlight.enqueueErrorHighlight(pos, null, null);
//                        }
//                        visible = true;
//                    }
//                }
//                if (MIClientConfig.INSTANCE.multiblockTooltipOverlay.getAsBoolean() && visible && isTargetingPos(pos, !drawHighlights)) {
//                    MultiblockHighlight.enqueueHighlightTargetPos(pos, matcher.getSimpleMember(pos), matcher.getHatchFlags(pos));
//                }
//            }
//        }
//    }

    private static boolean isTargetingPos(BlockPos pos, boolean isForHatch) {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return false;
        }
        var eyePos = player.getEyePosition();
        var view = player.getViewVector(1).scale(player.blockInteractionRange());
        var endPos = eyePos.add(view);
        var bounds = new AABB(pos);
        if (!isForHatch) {
            bounds = bounds.contract(0.5, 0.5, 0.5).move(0.25, 0.25, 0.25);
        }
        return bounds.clip(eyePos, endPos).isPresent();
    }

    private static boolean isHoldingWrench() {
        Player player = Minecraft.getInstance().player;
        return player != null && (player.getMainHandItem().is(MITags.WRENCHES) || player.getOffhandItem().is(MITags.WRENCHES));
    }

    @Nullable
    private static HatchType getHeldHatchType() {
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return null;
        }
        HatchType mainHand = getHatchType(player.getMainHandItem());
        HatchType offHand = getHatchType(player.getOffhandItem());
        return mainHand == null ? offHand : mainHand;
    }

    @Nullable
    private static HatchType getHatchType(ItemStack stack) {
        Item item = stack.getItem();
        if (item instanceof BlockItem) {
            BlockItem blockItem = (BlockItem) item;
            if (blockItem.getBlock() instanceof MachineBlock) {
                MachineBlock block = (MachineBlock) blockItem.getBlock();
                BlockEntity be = block.getBlockEntityInstance();
                if (be instanceof HatchBlockEntity hatch) {
                    return hatch.getHatchType();
                }
            }
        }
        return null;
    }

    // TODO 26.1
//    @Override
//    public boolean shouldRenderOffScreen(MultiblockMachineBlockEntity pBlockEntity) {
//        return true;
//    }

    @Override
    public AABB getRenderBoundingBox(MultiblockMachineBlockEntity blockEntity) {
        return AABB.INFINITE;
    }
}
