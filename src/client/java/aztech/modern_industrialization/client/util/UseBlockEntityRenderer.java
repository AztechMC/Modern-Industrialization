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

package aztech.modern_industrialization.client.util;

import aztech.modern_industrialization.MI;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

public record UseBlockEntityRenderer() implements SpecialModelRenderer<ItemResource> {
    @Override
    public void submit(@Nullable ItemResource resource, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, int overlayCoords, boolean hasFoil, int outlineColor) {
        Objects.requireNonNull(resource, "UseBlockEntityRenderer resource must not be null");
        if (!(resource.getItem() instanceof BlockItem blockItem)) {
            throw new IllegalArgumentException("Stack must be a block item!");
        }
        if (!(blockItem.getBlock() instanceof EntityBlock entityBlock)) {
            throw new IllegalArgumentException("Block must be an entity block!");
        }

        var fakeBlockEntity = entityBlock.newBlockEntity(BlockPos.ZERO, blockItem.getBlock().defaultBlockState());
        Objects.requireNonNull(fakeBlockEntity);
        fakeBlockEntity.applyComponentsFromItemStack(resource.toStack());

        // Render additional data using the block entity renderer
        var renderer = Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(fakeBlockEntity);
        var renderState = Objects.requireNonNull(renderer).createRenderState();
        renderer.extractRenderState(fakeBlockEntity, renderState, 0, Vec3.ZERO, null);
        renderState.lightCoords = lightCoords;
        renderer.submit(renderState, poseStack, submitNodeCollector, new CameraRenderState());
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {}

    @Override
    public ItemResource extractArgument(ItemStack stack) {
        return ItemResource.of(stack);
    }

    public record Unbaked() implements SpecialModelRenderer.Unbaked<ItemResource> {
        public static final Identifier TYPE_ID = MI.id("use_block_entity_renderer");

        public static final Unbaked INSTANCE = new Unbaked();
        public static final MapCodec<Unbaked> CODEC = MapCodec.unit(INSTANCE);

        @Override
        public SpecialModelRenderer<ItemResource> bake(BakingContext context) {
            return new UseBlockEntityRenderer();
        }

        @Override
        public MapCodec<? extends SpecialModelRenderer.Unbaked<ItemResource>> type() {
            return CODEC;
        }
    }
}
