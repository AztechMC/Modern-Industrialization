package aztech.modern_industrialization.items.armor;

import aztech.modern_industrialization.MI;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

public interface MIEquipmentAssets {
    ResourceKey<EquipmentAsset> RUBBER = createId("rubber");
    ResourceKey<EquipmentAsset> DIESEL_JETPACK = createId("diesel_jetpack");
    ResourceKey<EquipmentAsset> GRAVICHESTPLATE = createId("gravichestplate");
    ResourceKey<EquipmentAsset> QUANTUM = createId("quantum");

    static ResourceKey<EquipmentAsset> createId(String name) {
        return ResourceKey.create(EquipmentAssets.ROOT_ID, MI.id(name));
    }
}
