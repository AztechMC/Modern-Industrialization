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

package aztech.modern_industrialization.client;

import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.OutputTarget;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.jspecify.annotations.Nullable;

public class MIRenderTypes {
    private static @Nullable RenderType MACHINE_WRENCH_OVERLAY;
    private static @Nullable RenderType CUTOUT_HIGHLIGHT;
    private static @Nullable RenderType TRANSLUCENT_HIGHLIGHT;

    public static RenderType machineOverlay() {
        if (MACHINE_WRENCH_OVERLAY == null) {
            MACHINE_WRENCH_OVERLAY = RenderType.create("machine_overlay",
                    RenderSetup.builder(RenderPipelines.DEBUG_QUADS)
                            .setOutputTarget(OutputTarget.MAIN_TARGET)
                            .createRenderSetup());
        }
        return MACHINE_WRENCH_OVERLAY;
    }

    @SuppressWarnings("deprecation")
    public static RenderType cutoutHighlight() {
        if (CUTOUT_HIGHLIGHT == null) {
            CUTOUT_HIGHLIGHT = RenderType.create("cutout_highlight",
                    RenderSetup.builder(RenderPipelines.SOLID_BLOCK)
                            .withTexture("Sampler0", TextureAtlas.LOCATION_BLOCKS)
                            .useLightmap()
                            .setOutputTarget(OutputTarget.MAIN_TARGET)
                            .createRenderSetup());
        }
        return CUTOUT_HIGHLIGHT;
    }

    @SuppressWarnings("deprecation")
    public static RenderType translucentHighlight() {
        if (TRANSLUCENT_HIGHLIGHT == null) {
            TRANSLUCENT_HIGHLIGHT = RenderType.create("translucent_highlight",
                    RenderSetup.builder(MIShaders.TRANSLUCENT_HIGHLIGHT)
                            .withTexture("Sampler0", TextureAtlas.LOCATION_BLOCKS)
                            .useLightmap()
                            .setOutputTarget(OutputTarget.MAIN_TARGET)
                            .createRenderSetup());
        }
        return TRANSLUCENT_HIGHLIGHT;
    }
}
