package aztech.modern_industrialization.client.datagen.model;

import aztech.modern_industrialization.items.armor.MIEquipmentAssets;
import java.util.function.BiConsumer;
import net.minecraft.client.data.models.EquipmentAssetProvider;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.equipment.EquipmentAsset;

public class MIEquipmentAssetProvider extends EquipmentAssetProvider {
    public MIEquipmentAssetProvider(PackOutput output) {
        super(output);
    }

    @Override
    protected void registerModels(BiConsumer<ResourceKey<EquipmentAsset>, EquipmentClientInfo> output) {
        simpleOnlyHumanoid(output, MIEquipmentAssets.RUBBER);
        simpleOnlyHumanoid(output, MIEquipmentAssets.DIESEL_JETPACK);
        simpleOnlyHumanoid(output, MIEquipmentAssets.GRAVICHESTPLATE);
        simpleOnlyHumanoid(output, MIEquipmentAssets.QUANTUM);
    }

    private static void simpleOnlyHumanoid(BiConsumer<ResourceKey<EquipmentAsset>, EquipmentClientInfo> output, ResourceKey<EquipmentAsset> asset) {
        output.accept(asset, onlyHumanoid(asset.identifier().toString()));
    }
}
