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

package aztech.modern_industrialization.materials.part;

import aztech.modern_industrialization.MI;
import aztech.modern_industrialization.compat.kubejs.MIDynamicRegisters;
import aztech.modern_industrialization.materials.MaterialBuilder;
import java.util.function.Consumer;
import net.minecraft.core.HolderGetter;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import org.jspecify.annotations.Nullable;

/**
 * The unique implementation of {@link MaterialItemPart}, to keep impl details out of the interface.
 */
final class MaterialItemPartImpl implements MaterialItemPart {
    private final PartKey key;
    private final Identifier itemId;
    private final @Nullable TagKey<Item> tag;
    private final Consumer<MaterialBuilder.PartContext> registration;
    private final TextureGenParams textureGenParams;
    private final boolean internal;

    MaterialItemPartImpl(PartKey key, Identifier itemId, @Nullable TagKey<Item> tag,
            Consumer<MaterialBuilder.PartContext> registration, TextureGenParams textureGenParams, boolean internal) {
        this.key = key;
        this.itemId = itemId;
        this.tag = tag;
        this.registration = registration;
        this.textureGenParams = textureGenParams;
        this.internal = internal;
    }

    @Override
    public PartKey key() {
        return key;
    }

    @Override
    public Identifier getItemId() {
        return itemId;
    }

    @Override
    public Ingredient asIngredient(HolderGetter<Item> items) {
        return tag == null ? Ingredient.of(asItem()) : Ingredient.of(items.getOrThrow(tag));
    }

    @Override
    public void register(MaterialBuilder.PartContext partContext) {
        var before = MIDynamicRegisters.active;
        if (!itemId.getNamespace().equals(MI.ID)) {
            MIDynamicRegisters.active = true;
        }
        registration.accept(partContext);
        MIDynamicRegisters.active = before;
    }

    @Override
    public TextureGenParams getTextureGenParams() {
        return textureGenParams;
    }

    @Override
    public boolean isInternal() {
        return internal;
    }
}
