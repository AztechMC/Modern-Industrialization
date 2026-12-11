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
import aztech.modern_industrialization.client.pipes.MIPipesClient;
import aztech.modern_industrialization.client.pipes.api.PipeRenderer;
import aztech.modern_industrialization.config.MIStartupConfig;
import com.mojang.serialization.MapCodec;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;

public class PipeUnbakedModel implements CustomUnbakedBlockStateModel {
    public static final Identifier TYPE_ID = MI.id("pipe");

    public static final PipeUnbakedModel INSTANCE = new PipeUnbakedModel();
    public static final MapCodec<PipeUnbakedModel> CODEC = MapCodec.unit(INSTANCE);

    private static final Identifier ME_WIRE_CONNECTOR_MODEL = MI.id("part/me_wire_connector");
    private static final Material PARTICLE_SPRITE = new Material(Identifier.parse("minecraft:block/iron_block"));

    @Override
    public MapCodec<? extends CustomUnbakedBlockStateModel> codec() {
        return CODEC;
    }

    public static PipeBlockStateModel getOrBakeBlockModel(ModelBaker modelBakery) {
        return modelBakery.compute(SharedBlockModel.INSTANCE);
    }

    @Override
    public PipeBlockStateModel bake(ModelBaker modelBaker) {
        return getOrBakeBlockModel(modelBaker);
    }

    @Override
    public void resolveDependencies(Resolver resolver) {
        resolver.markDependency(ME_WIRE_CONNECTOR_MODEL);
    }

    private static class SharedBlockModel implements ModelBaker.SharedOperationKey<PipeBlockStateModel> {
        private static final SharedBlockModel INSTANCE = new SharedBlockModel();

        @Override
        public PipeBlockStateModel compute(ModelBaker modelBakery) {
            Map<PipeRenderer.Factory, PipeRenderer> renderers = new IdentityHashMap<>();
            for (PipeRenderer.Factory rendererFactory : MIPipesClient.RENDERERS) {
                renderers.put(rendererFactory, rendererFactory.create(modelBakery));
            }

            BlockStateModelPart[] meWireConnectors = null;
            if (MIStartupConfig.INSTANCE.loadAe2Compat()) {
                meWireConnectors = RotatedModelHelper.loadRotatedModels(ME_WIRE_CONNECTOR_MODEL, modelBakery);
            }

            return new PipeBlockStateModel(
                    modelBakery.materials().get(PARTICLE_SPRITE, () -> "pipe model"),
                    renderers,
                    meWireConnectors);
        }
    }
}
