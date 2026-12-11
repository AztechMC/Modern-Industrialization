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

package aztech.modern_industrialization.client.machines;

import aztech.modern_industrialization.MITags;
import aztech.modern_industrialization.machines.MachineBlockEntity;
import aztech.modern_industrialization.machines.MachineOverlay;
import aztech.modern_industrialization.util.GeometryHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;

public class MachineOverlayClient {
    public static void onBlockOutline(ExtractBlockOutlineRenderStateEvent event) {
        var blockHitResult = event.getHitResult();
        var pos = blockHitResult.getBlockPos();
        var level = event.getLevel();
        if (level.getBlockEntity(pos) instanceof MachineBlockEntity machine
                && (machine.orientation.params.hasFacing || machine.orientation.params.hasOutput)
                && Minecraft.getInstance().player.getMainHandItem().is(MITags.WRENCHES)) {
            var posInBlock = MachineOverlay.getPosInBlock(blockHitResult);
            var face = blockHitResult.getDirection();
            var posOnFace = GeometryHelper.toFaceCoords(posInBlock, face);

            float offset = 3.5e-4f;
            double ox = pos.getX() + face.getStepX() * offset;
            double oy = pos.getY() + face.getStepY() * offset;
            double oz = pos.getZ() + face.getStepZ() * offset;

            // Colored face overlay
            for (int i = 0; i < 3; ++i) {
                for (int j = 0; j < 3; ++j) {
                    double minX = MachineOverlay.ZONES[i], maxX = MachineOverlay.ZONES[i + 1];
                    double minY = MachineOverlay.ZONES[j], maxY = MachineOverlay.ZONES[j + 1];
                    boolean insideQuad = minX <= posOnFace.x && posOnFace.x <= maxX && minY <= posOnFace.y && posOnFace.y <= maxY;
                    float r = 0;
                    float g = insideQuad ? 1 : 0;
                    float b = insideQuad ? 0 : 1;
                    renderFaceQuad(pos, face, (float) minX, (float) minY, (float) maxX, (float) maxY, r, g, b, 0.3f, ox, oy, oz);
                }
            }

            // Extra lines
            renderLine(pos, face, MachineOverlay.ZONES[1], MachineOverlay.ZONES[0], MachineOverlay.ZONES[1], MachineOverlay.ZONES[3], ox, oy, oz);
            renderLine(pos, face, MachineOverlay.ZONES[2], MachineOverlay.ZONES[0], MachineOverlay.ZONES[2], MachineOverlay.ZONES[3], ox, oy, oz);
            renderLine(pos, face, MachineOverlay.ZONES[0], MachineOverlay.ZONES[1], MachineOverlay.ZONES[3], MachineOverlay.ZONES[1], ox, oy, oz);
            renderLine(pos, face, MachineOverlay.ZONES[0], MachineOverlay.ZONES[2], MachineOverlay.ZONES[3], MachineOverlay.ZONES[2], ox, oy, oz);
        }
    }

    private static void renderFaceQuad(BlockPos pos, Direction face, float minX, float minY, float maxX, float maxY, float r, float g, float b, float a, double ox, double oy, double oz) {
        int color = ARGB.colorFromFloat(a, r, g, b);

        var c0 = GeometryHelper.toWorldCoords(new Vec3(minX, maxY, 0), face).add(ox, oy, oz);
        var c1 = GeometryHelper.toWorldCoords(new Vec3(minX, minY, 0), face).add(ox, oy, oz);
        var c2 = GeometryHelper.toWorldCoords(new Vec3(maxX, minY, 0), face).add(ox, oy, oz);
        var c3 = GeometryHelper.toWorldCoords(new Vec3(maxX, maxY, 0), face).add(ox, oy, oz);

        Gizmos.rect(c0, c1, c2, c3, GizmoStyle.fill(color));
    }

    private static void renderLine(BlockPos pos, Direction face, double x1, double y1, double x2, double y2, double ox, double oy, double oz) {
        Vec3 start = GeometryHelper.toWorldCoords(new Vec3(x1, y1, 0), face).add(ox, oy, oz);
        Vec3 end = GeometryHelper.toWorldCoords(new Vec3(x2, y2, 0), face).add(ox, oy, oz);
        Gizmos.line(start, end, ARGB.colorFromFloat(0.4f, 0f, 0f, 0f), Minecraft.getInstance().getWindow().getAppropriateLineWidth());
    }
}
