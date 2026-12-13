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

package aztech.modern_industrialization.client.pipes.impl;

import aztech.modern_industrialization.MI;
import aztech.modern_industrialization.client.pipes.api.PipeRenderer;
import aztech.modern_industrialization.pipes.api.PipeEndpointType;
import aztech.modern_industrialization.pipes.api.PipeNetworkType;
import aztech.modern_industrialization.pipes.impl.PipeItem;
import com.mojang.serialization.MapCodec;
import java.util.function.Consumer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

public record PipeItemModel(ItemTransforms transforms, PipeBlockStateModel blockModel) implements ItemModel {
    @SuppressWarnings("deprecation")
    @Override
    public void update(ItemStackRenderState output, ItemStack item, ItemModelResolver resolver, ItemDisplayContext displayContext, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        if (item.getItem() instanceof PipeItem pipe) {
            PipeNetworkType type = pipe.type;
            output.appendModelIdentityElement(type);
            int color = type.getColor();

            var layer = output.newLayer();
            layer.setUsesBlockLight(true);
            layer.setParticleMaterial(blockModel.particleMaterial());
            layer.setItemTransform(transforms.getTransform(displayContext));
            Consumer<BakedQuad> quadConsumer = quad -> {
                layer.prepareQuadList().add(new BakedQuad(
                        scalePos(quad.position0()), scalePos(quad.position1()), scalePos(quad.position2()), scalePos(quad.position3()),
                        quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(),
                        quad.direction(), quad.materialInfo(), quad.bakedNormals(), quad.bakedColors()));
            };

            PipeEndpointType[][] connections = new @Nullable PipeEndpointType[][] {
                    { null, null, null, null, PipeEndpointType.BLOCK, PipeEndpointType.BLOCK } };
            blockModel.renderers.get(PipeRenderer.get(type)).draw(
                    quadConsumer, q -> {},
                    BlockAndTintGetter.EMPTY, BlockPos.ZERO,
                    0, connections, color, null);
        }
    }

    /**
     * Scale pipe to make items look better.
     */
    private static Vector3fc scalePos(Vector3fc pos) {
        return new Vector3f(pos.x(), pos.y() * 2 - 0.5f, pos.z() * 2 - 0.5f);
    }

    public record Unbaked() implements ItemModel.Unbaked {
        public static final Identifier TYPE_ID = MI.id("pipe");

        public static final Unbaked INSTANCE = new Unbaked();
        public static final MapCodec<Unbaked> CODEC = MapCodec.unit(INSTANCE);

        private static final Identifier BLOCK_BLOCK = Identifier.withDefaultNamespace("block/block");

        @Override
        public MapCodec<? extends ItemModel.Unbaked> type() {
            return CODEC;
        }

        @Override
        public ItemModel bake(BakingContext context, Matrix4fc transformation) {
            return new PipeItemModel(
                    context.blockModelBaker().getModel(BLOCK_BLOCK).getTopTransforms(),
                    PipeUnbakedModel.getOrBakeBlockModel(context.blockModelBaker()));
        }

        @Override
        public void resolveDependencies(Resolver resolver) {
            resolver.markDependency(BLOCK_BLOCK);
        }
    }
}
