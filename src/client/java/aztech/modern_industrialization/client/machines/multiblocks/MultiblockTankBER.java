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

import aztech.modern_industrialization.client.compat.sodium.SodiumCompat;
import aztech.modern_industrialization.client.machines.MachineRenderState;
import aztech.modern_industrialization.client.util.ModelHelper;
import aztech.modern_industrialization.client.util.RenderHelper;
import aztech.modern_industrialization.machines.blockentities.multiblocks.LargeTankMultiblockBlockEntity;
import aztech.modern_industrialization.machines.multiblocks.MultiblockMachineBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.quad.BakedColors;
import net.neoforged.neoforge.client.model.quad.BakedNormals;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

public class MultiblockTankBER extends MultiblockMachineBER {
    public MultiblockTankBER(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void extractRenderState(MultiblockMachineBlockEntity be, MachineRenderState renderState, float partialTicks, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        super.extractRenderState(be, renderState, partialTicks, cameraPosition, breakProgress);

        var tankBlockEntity = (LargeTankMultiblockBlockEntity) be;
        var fluid = tankBlockEntity.getFluid();
        float fullness = (float) tankBlockEntity.getFullnessFraction();
        if (tankBlockEntity.shapeValid.shapeValid && !fluid.isEmpty() && fullness > 0) {
            renderState.fluid = fluid;
            renderState.fullness = fullness;
            renderState.cornerPosition = tankBlockEntity.getCornerPosition();
        } else {
            renderState.fluid = FluidResource.EMPTY;
            renderState.fullness = 0;
            renderState.cornerPosition = null;
        }
    }

    @Override
    public void submit(MachineRenderState renderState, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        super.submit(renderState, poseStack, submitNodeCollector, camera);

        var fluid = renderState.fluid;
        var cornerPosition = renderState.cornerPosition;
        float fullness = renderState.fullness;
        if (fluid.isEmpty() || cornerPosition == null || fullness <= 0) {
            return;
        }

        var sprite = RenderHelper.getFluidSprite(fluid);
        if (sprite == null) {
            return;
        }

        var level = Minecraft.getInstance().level;
        var blockPos = renderState.blockPos;

        submitNodeCollector.submitCustomGeometry(poseStack, Sheets.translucentBlockItemSheet(), (pose, vc) -> {
            SodiumCompat.markSpriteActive(sprite);

            int maxX = cornerPosition[0];
            int totalMaxY = cornerPosition[1];
            int maxZ = cornerPosition[2];

            int minX = cornerPosition[3];
            int totalMinY = cornerPosition[4];
            int minZ = cornerPosition[5];

            // Top and bottom positions of the fluid inside the tank
            float topHeight = fullness;
            float bottomHeight = 0;
            // Render gas from top to bottom
            if (fluid.getFluid().getFluidType().isLighterThanAir()) {
                topHeight = 1;
                bottomHeight = 1 - fullness;
            }

            int minY = (int) Math.floor(bottomHeight * (totalMaxY + 1 - totalMinY) + totalMinY);
            int maxY = (int) Math.floor(topHeight * (totalMaxY + 1 - totalMinY) + totalMinY);

            int[] mins = new int[] { minX, minY, minZ };
            int[] maxs = new int[] { maxX, maxY, maxZ };
            Vec3i[] dirs = new Vec3i[] { Direction.EAST.getUnitVec3i(), Direction.UP.getUnitVec3i(), Direction.SOUTH.getUnitVec3i() };

            var materialInfo = BakedQuad.MaterialInfo.of(
                    new Material.Baked(sprite, false),
                    sprite.transparency(), -1, true, 0, true);

            var quadInstance = new QuadInstance();
            quadInstance.setLightCoords(LightCoordsUtil.FULL_BRIGHT);

            for (Direction direction : Direction.values()) {
                int u_index = direction.getAxis() == Direction.Axis.X ? 2 : 0;
                int v_index = direction.getAxis() == Direction.Axis.Y ? 2 : 1;

                Vec3i offset_u = dirs[u_index];
                Vec3i offset_v = dirs[v_index];

                int dirAxis = direction.getAxis() == Direction.Axis.X ? 0 : direction.getAxis() == Direction.Axis.Z ? 2 : 1;
                int dirWays = direction.get3DDataValue() % 2;
                int offset_w = dirWays == 0 ? mins[dirAxis] : maxs[dirAxis];

                Vec3i origin = offset_u.multiply(mins[u_index]).offset(offset_v.multiply(mins[v_index])).offset(dirs[dirAxis].multiply(offset_w));

                float originX = origin.getX();
                float originY = origin.getY();
                float originZ = origin.getZ();

                if (direction == Direction.UP) {
                    originY = (topHeight * (totalMaxY + 1 - totalMinY)) - 1;
                } else if (direction == Direction.DOWN) {
                    originY = (bottomHeight * (totalMaxY + 1 - totalMinY));
                }

                int max_u = maxs[u_index] - mins[u_index];
                int max_v = maxs[v_index] - mins[v_index];

                var normals = BakedNormals.of(BakedNormals.pack(direction.getUnitVec3f()));

                for (int u = 0; u <= max_u; u++) {
                    for (int v = 0; v <= max_v; v++) {
                        float bottom = 0;
                        float top = 1;

                        if (!direction.getAxis().isVertical()) {
                            if (v == 0) {
                                bottom = (bottomHeight * (totalMaxY + 1 - totalMinY)) % 1.0f;
                            }
                            if (v == max_v) {
                                top = (topHeight * (totalMaxY + 1 - totalMinY)) % 1.0f;
                            }
                        }

                        float tx = originX + offset_u.getX() * u + offset_v.getX() * v;
                        float ty = originY + offset_u.getY() * u + offset_v.getY() * v;
                        float tz = originZ + offset_u.getZ() * u + offset_v.getZ() * v;

                        Vector3f[] pos = new Vector3f[] { new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f() };
                        ModelHelper.square(pos, direction, 0, bottom, 1, top, 0);
                        long[] uv = ModelHelper.bakeUvs(pos, sprite, direction);

                        for (int i = 0; i < 4; i++) {
                            pos[i].add(tx, ty, tz);
                        }

                        var quad = new BakedQuad(
                                pos[0], pos[1], pos[2], pos[3],
                                uv[0], uv[1], uv[2], uv[3],
                                direction, materialInfo,
                                normals, BakedColors.DEFAULT);

                        var colorPos = BlockPos.containing(blockPos.getX() + tx, blockPos.getY() + ty, blockPos.getZ() + tz);
                        int color = RenderHelper.getFluidColor(fluid, level, colorPos);

                        quadInstance.setColor(ARGB.opaque(color));
                        vc.putBakedQuad(pose, quad, quadInstance);
                    }
                }
            }
        });
    }
}
