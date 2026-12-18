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

package aztech.modern_industrialization.compat.kubejs;

import aztech.modern_industrialization.MI;
import aztech.modern_industrialization.MIBlock;
import aztech.modern_industrialization.MIFluids;
import aztech.modern_industrialization.MIItem;
import aztech.modern_industrialization.MIRegistries;
import aztech.modern_industrialization.config.MIStartupConfig;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public class MIDynamicRegisters {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(namespace());
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, namespace());
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(namespace());
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, namespace());
    public static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(NeoForgeRegistries.FLUID_TYPES, namespace());

    public static void init(IEventBus bus) {
        BLOCKS.register(bus);
        BLOCK_ENTITIES.register(bus);
        ITEMS.register(bus);
        FLUIDS.register(bus);
        FLUID_TYPES.register(bus);
    }

    public static boolean active = false;

    public static DeferredRegister.Blocks blocks() {
        return active ? BLOCKS : MIBlock.BLOCKS;
    }

    public static DeferredRegister<BlockEntityType<?>> blockEntities() {
        return active ? BLOCK_ENTITIES : MIRegistries.BLOCK_ENTITIES;
    }

    public static DeferredRegister.Items items() {
        return active ? ITEMS : MIItem.ITEMS;
    }

    public static DeferredRegister<Fluid> fluids() {
        return active ? FLUIDS : MIFluids.FLUIDS;
    }

    public static DeferredRegister<FluidType> fluidTypes() {
        return active ? FLUID_TYPES : MIFluids.FLUID_TYPES;
    }

    private static String namespace() {
        return MIStartupConfig.INSTANCE.kubejsRegisterIdentifier.get();
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(namespace(), path);
    }

    public static Identifier maybeId(String path) {
        return active ? id(path) : MI.id(path);
    }
}
