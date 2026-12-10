package aztech.modern_industrialization.client.pipes.impl;

import java.util.List;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.util.TriState;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

public record PipeCamouflagePart(
        BlockState blockState,
        QuadCollection quads,
        TriState ambientOcclusion,
        Material.Baked particleMaterial) implements BlockStateModelPart {
    @Override
    public List<BakedQuad> getQuads(@Nullable Direction direction) {
        return quads.getQuads(direction);
    }

    @Override
    public boolean useAmbientOcclusion() {
        return ambientOcclusion != TriState.FALSE;
    }

    @Override
    public @BakedQuad.MaterialFlags int materialFlags() {
        return quads.materialFlags();
    }

    // TODO 26.1 - should provide Iris compat but that needs to be verified
    public BlockState getBlockAppearance() {
        return blockState;
    }
}
