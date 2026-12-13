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

package aztech.modern_industrialization.client.machines.models;

import aztech.modern_industrialization.client.util.ModelHelper;
import aztech.modern_industrialization.machines.models.MachineCasing;
import aztech.modern_industrialization.machines.models.MachineModelClientData;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import org.jspecify.annotations.Nullable;

public class MachineBlockStateModel implements DynamicBlockStateModel {
    public static float Z_OFFSET = 5e-4f; // Cannot be lower due to Embeddium compact vertex format

    private final MachineCasing baseCasing;
    private final Material.@Nullable Baked[] defaultOverlays;
    private final Map<MachineCasing, Material.@Nullable Baked[]> tieredOverlays;
    private final boolean noOverlayOnOutputSide;
    private final MachineModelClientData defaultData;

    MachineBlockStateModel(MachineCasing baseCasing,
            Material.@Nullable Baked[] defaultOverlays,
            Map<MachineCasing, Material.@Nullable Baked[]> tieredOverlays,
            boolean noOverlayOnOutputSide) {
        this.baseCasing = baseCasing;
        this.defaultOverlays = defaultOverlays;
        this.tieredOverlays = tieredOverlays;
        this.noOverlayOnOutputSide = noOverlayOnOutputSide;
        this.defaultData = new MachineModelClientData(baseCasing, Direction.NORTH);
    }

    public MachineCasing getBaseCasing() {
        return baseCasing;
    }

    public Material.@Nullable Baked[] getSprites(@Nullable MachineCasing casing) {
        if (casing == null) {
            return defaultOverlays;
        }
        return tieredOverlays.getOrDefault(casing, defaultOverlays);
    }

    /**
     * Returns null if nothing should be rendered.
     */
    public static Material.@Nullable Baked getSprite(Material.@Nullable Baked[] sprites, Direction side, Direction facingDirection, boolean isActive) {
        int spriteId;
        if (side.getAxis().isHorizontal()) {
            spriteId = (facingDirection.get2DDataValue() - side.get2DDataValue() + 4) % 4 * 2;
        } else {
            spriteId = (facingDirection.get2DDataValue() + 4) * 2;

            if (side == Direction.DOWN) {
                spriteId += 8;
            }
        }
        if (isActive) {
            spriteId++;
        }
        return sprites[spriteId];
    }

    public QuadCollection assembleOverlayQuads(MachineModelClientData data) {
        MachineCasing casing = Objects.requireNonNullElse(data.casing, baseCasing);
        var sprites = getSprites(casing);

        QuadCollection.Builder quads = new QuadCollection.Builder();

        // Machine overlays
        for (var side : Direction.values()) {
            if (!noOverlayOnOutputSide || side != data.outputDirection) {
                // Draw the "front" texture on the north side if the machine has no facing
                var facingDirection = Objects.requireNonNullElse(data.frontDirection, Direction.NORTH);
                var material = getSprite(sprites, side, facingDirection, false);
                if (material != null) {
                    int uvRotation = side.getAxis().isVertical() ? facingDirection.get2DDataValue() : 0;
                    if (side == Direction.DOWN) {
                        uvRotation = (4 - uvRotation) % 4;
                    }
                    quads.addCulledFace(side, ModelHelper.bakeSprite(side, material.sprite(), -Z_OFFSET, uvRotation));
                }
            }
        }

        // Output overlays
        if (data.outputDirection != null) {
            if (sprites[24] != null) {
                quads.addCulledFace(data.outputDirection, ModelHelper.bakeSprite(data.outputDirection, sprites[24].sprite(), -3 * Z_OFFSET));
            }
            if (data.itemAutoExtract) {
                quads.addCulledFace(data.outputDirection, ModelHelper.bakeSprite(data.outputDirection, sprites[25].sprite(), -3 * Z_OFFSET));
            }
            if (data.fluidAutoExtract) {
                quads.addCulledFace(data.outputDirection, ModelHelper.bakeSprite(data.outputDirection, sprites[26].sprite(), -3 * Z_OFFSET));
            }
        }

        return quads.build();
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
        var data = level.getModelData(pos).get(MachineModelClientData.KEY);
        if (data == null) {
            data = defaultData;
        }

        var casing = Objects.requireNonNullElse(data.casing, baseCasing);
        CasingModels.getCasingModel(casing).model().collectParts(level, pos, state, random, parts);

        var overlayQuads = assembleOverlayQuads(data);
        parts.add(new SimpleModelWrapper(overlayQuads, true, particleMaterial()));
    }

    @SuppressWarnings("deprecation")
    @Override
    public Material.Baked particleMaterial() {
        return CasingModels.getCasingModel(baseCasing).model().particleMaterial();
    }

    @Override
    @BakedQuad.MaterialFlags
    public int materialFlags() {
        return BakedQuad.FLAG_TRANSLUCENT | BakedQuad.FLAG_ANIMATED;
    }
}
