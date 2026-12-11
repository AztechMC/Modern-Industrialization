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

package aztech.modern_industrialization.items.armor;

import aztech.modern_industrialization.MI;
import aztech.modern_industrialization.MIRegistries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.Equippable;
import net.neoforged.neoforge.common.NeoForgeMod;

public class QuantumArmorItem extends Item {
    public QuantumArmorItem(ArmorType type, Properties properties) {
        super(properties
                .component(DataComponents.EQUIPPABLE,
                        Equippable.builder(type.getSlot())
                                .setEquipSound(SoundEvents.ARMOR_EQUIP_NETHERITE)
                                .setAsset(MIEquipmentAssets.QUANTUM)
                                .build())
                .stacksTo(1)
                .rarity(Rarity.EPIC)
                .attributes(buildModifiers(type))
                .setNoCombineRepair());
    }

    private static ItemAttributeModifiers buildModifiers(ArmorType type) {
        var builder = ItemAttributeModifiers.builder()
                .add(
                        MIRegistries.QUANTUM_ARMOR,
                        // This needs a unique name for each armor piece or else the value of one piece will override the others
                        new AttributeModifier(MI.id("quantum_armor_%s".formatted(type.getName())), 1, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.bySlot(type.getSlot()));
        if (type == ArmorType.CHESTPLATE) {
            builder.add(
                    NeoForgeMod.CREATIVE_FLIGHT,
                    new AttributeModifier(MI.id("quantum_flight"), 1, AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.CHEST);
        }
        return builder.build();
    }
}
