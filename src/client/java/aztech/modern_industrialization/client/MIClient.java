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

import aztech.modern_industrialization.MI;
import aztech.modern_industrialization.MIBlock;
import aztech.modern_industrialization.MIFluids;
import aztech.modern_industrialization.MIRegistries;
import aztech.modern_industrialization.MIText;
import aztech.modern_industrialization.MITooltips;
import aztech.modern_industrialization.blocks.storage.barrel.BarrelTooltipData;
import aztech.modern_industrialization.client.blocks.forgehammer.ForgeHammerScreen;
import aztech.modern_industrialization.client.blocks.storage.barrel.BarrelRenderer;
import aztech.modern_industrialization.client.blocks.storage.barrel.BarrelTooltipComponent;
import aztech.modern_industrialization.client.blocks.storage.tank.TankRenderer;
import aztech.modern_industrialization.client.datagen.MIDatagenClient;
import aztech.modern_industrialization.client.items.ClientConfigCardTooltip;
import aztech.modern_industrialization.client.items.SteamDrillHighlight;
import aztech.modern_industrialization.client.items.SteamDrillTooltipComponent;
import aztech.modern_industrialization.client.items.armor.ClientKeyHandler;
import aztech.modern_industrialization.client.items.armor.HudRenderer;
import aztech.modern_industrialization.client.items.armor.JetpackParticleAdder;
import aztech.modern_industrialization.client.machines.MachineBlockEntityRenderer;
import aztech.modern_industrialization.client.machines.MachineOverlayClient;
import aztech.modern_industrialization.client.machines.gui.MachineMenuClient;
import aztech.modern_industrialization.client.machines.gui.MachineScreen;
import aztech.modern_industrialization.client.machines.models.CasingModels;
import aztech.modern_industrialization.client.machines.models.MachineItemModel;
import aztech.modern_industrialization.client.machines.models.MachineUnbakedModel;
import aztech.modern_industrialization.client.machines.models.UseBlockModelBakedModel;
import aztech.modern_industrialization.client.machines.multiblocks.MultiblockHighlight;
import aztech.modern_industrialization.client.machines.multiblocks.MultiblockMachineBER;
import aztech.modern_industrialization.client.machines.multiblocks.MultiblockMemberTooltip;
import aztech.modern_industrialization.client.machines.multiblocks.MultiblockTankBER;
import aztech.modern_industrialization.client.misc.VersionEvents;
import aztech.modern_industrialization.client.pipes.MIPipesClient;
import aztech.modern_industrialization.client.pipes.fluid.FluidPipeScreen;
import aztech.modern_industrialization.client.pipes.impl.PipeItemModel;
import aztech.modern_industrialization.client.pipes.impl.PipeUnbakedModel;
import aztech.modern_industrialization.client.pipes.item.ItemPipeScreen;
import aztech.modern_industrialization.client.util.UseBlockEntityRenderer;
import aztech.modern_industrialization.compat.kubejs.MIDynamicRegisters;
import aztech.modern_industrialization.config.MIClientConfig;
import aztech.modern_industrialization.config.MIStartupConfig;
import aztech.modern_industrialization.datagen.MIDatagenServer;
import aztech.modern_industrialization.guidebook.MIGuide;
import aztech.modern_industrialization.items.ConfigCardItem;
import aztech.modern_industrialization.items.SteamDrillItem;
import aztech.modern_industrialization.machines.MachineBlock;
import aztech.modern_industrialization.machines.blockentities.multiblocks.LargeTankMultiblockBlockEntity;
import aztech.modern_industrialization.machines.components.FuelBurningComponent;
import aztech.modern_industrialization.machines.multiblocks.MultiblockMachineBlockEntity;
import aztech.modern_industrialization.machines.multiblocks.MultiblockMemberTooltipData;
import aztech.modern_industrialization.misc.runtime_datagen.RuntimeDataGen;
import aztech.modern_industrialization.pipes.MIPipes;
import aztech.modern_industrialization.util.TextHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLConstructModEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.client.event.RegisterBlockStateModels;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterItemModelsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterRenderBuffersEvent;
import net.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

@EventBusSubscriber(value = Dist.CLIENT, modid = MI.ID)
public class MIClient {
    @SubscribeEvent
    private static void init(FMLConstructModEvent ignored) {
        var modContainer = ModLoadingContext.get().getActiveContainer();
        var modBus = modContainer.getEventBus();
        Objects.requireNonNull(modBus);

        modContainer.registerConfig(ModConfig.Type.CLIENT, MIClientConfig.SPEC);
        modContainer.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);

        MIShaders.init(modBus);
        MIGuide.init();

        NeoForge.EVENT_BUS.addListener(SteamDrillHighlight::onBlockHighlight);
        NeoForge.EVENT_BUS.addListener(MachineOverlayClient::onBlockOutline);
        MultiblockHighlight.init(modBus);
        MIPipesClient.setupClient(modBus);
        VersionEvents.init(modContainer);
        NeoForge.EVENT_BUS.addListener(RecipesReceivedEvent.class, event -> {
            MIClientProxy.clientSideRecipes = event.getRecipeMap();
        });

        NeoForge.EVENT_BUS.addListener(RenderFrameEvent.Pre.class, event -> {
            JetpackParticleAdder.addJetpackParticles(Minecraft.getInstance());
        });
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> {
            ClientKeyHandler.onEndTick(Minecraft.getInstance());
        });
        NeoForge.EVENT_BUS.addListener(ItemTooltipEvent.class, event -> {
            MITooltips.attachTooltip(event.getContext(), event.getItemStack(), event.getToolTip());

            var level = event.getContext().level();
            if (level != null && MIClientConfig.INSTANCE.fuelTooltips.getAsBoolean()) {
                try {
                    int fuelTime = event.getItemStack().getBurnTime(null, level.fuelValues());
                    if (fuelTime > 0) {
                        long totalEu = fuelTime * FuelBurningComponent.EU_PER_BURN_TICK;
                        event.getToolTip().add(new MITooltips.Line(MIText.BaseEuTotalStored).arg(totalEu, MITooltips.EU_PARSER).build());
                    }
                } catch (Exception e) {
                    MI.LOGGER.warn("Could not show MI fuel tooltip.", e);
                }
            }

            if (event.getFlags().isAdvanced() && MIClientConfig.INSTANCE.itemTagTooltips.getAsBoolean()) {
                var ids = event.getItemStack().tags().map(TagKey::location).sorted().toList();
                for (Identifier id : ids) {
                    event.getToolTip().add(Component.literal("#" + id).setStyle(TextHelper.GRAY_TEXT));
                }
            }
        });

        modBus.addListener(GatherDataEvent.Client.class, event -> {
            MIDatagenClient.configure(
                    event.getGenerator(),
                    event.getLookupProvider(),
                    false);
        });

        modBus.addListener(RegisterRenderBuffersEvent.class, event -> {
            event.registerRenderBuffer(MIRenderTypes.cutoutHighlight());
            event.registerRenderBuffer(MIRenderTypes.translucentHighlight());
        });

        // Warn if neither JEI nor REI is present!
        if (!ModList.get().isLoaded("emi") && !ModList.get().isLoaded("jei")
                && !ModList.get().isLoaded("roughlyenoughitems")) {
            NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingIn.class, event -> {
                if (MIClientConfig.INSTANCE.missingRecipeViewerMessage.getAsBoolean()) {
                    event.getPlayer().sendSystemMessage(MIText.NoEmi.text().withStyle(ChatFormatting.GOLD));
                }
            });
        }

        if (MIStartupConfig.INSTANCE.datagenOnStartup.getAsBoolean()) {
            // This is kind of a hack, but it gets the datagen to load after models are registered and before resources load
            modBus.addListener(EventPriority.LOWEST, RegisterBlockStateModels.class, event -> {
                RuntimeDataGen.run(MIDatagenClient::configure, MIDatagenServer::configure);
            });
        }

        MI.LOGGER.info("Modern Industrialization client setup done!");
    }

    @SubscribeEvent
    private static void registerFluidModels(RegisterFluidModelsEvent event) {
        for (var fluidDefinition : MIFluids.FLUID_DEFINITIONS.values()) {
            var stillTexture = fluidDefinition.getId().withPath("fluid/%s_still"::formatted);
            var model = new FluidModel.Unbaked(
                    new Material(stillTexture),
                    new Material(Identifier.withDefaultNamespace("block/water_still")),
                    null, null);
            event.register(model, fluidDefinition.asFluid());
        }
    }

    @SubscribeEvent
    private static void registerMenuScreens(RegisterMenuScreensEvent event) {
        event.register(MIRegistries.FORGE_HAMMER_MENU.get(), ForgeHammerScreen::new);
        event.register((MenuType<MachineMenuClient>) MIRegistries.MACHINE_MENU.get(), MachineScreen::new);

        event.register(MIPipes.SCREEN_HANDLER_TYPE_ITEM_PIPE.get(), ItemPipeScreen::new);
        event.register(MIPipes.SCREEN_HANDLER_TYPE_FLUID_PIPE.get(), FluidPipeScreen::new);
    }

    @SubscribeEvent
    private static void registerBlockStateModels(RegisterBlockStateModels event) {
        event.registerModel(MachineUnbakedModel.LOADER_ID, MachineUnbakedModel.CODEC);
        event.registerModel(PipeUnbakedModel.TYPE_ID, PipeUnbakedModel.CODEC);
        event.registerModel(UseBlockModelBakedModel.Unbaked.TYPE_ID, UseBlockModelBakedModel.Unbaked.CODEC);
    }

    @SubscribeEvent
    private static void registerItemModels(RegisterItemModelsEvent event) {
        event.register(MachineItemModel.Unbaked.TYPE_ID, MachineItemModel.Unbaked.CODEC);
        event.register(PipeItemModel.Unbaked.TYPE_ID, PipeItemModel.Unbaked.CODEC);
    }

    @SubscribeEvent
    private static void registerSpecialRenderers(RegisterSpecialModelRendererEvent event) {
        event.register(UseBlockEntityRenderer.Unbaked.TYPE_ID, UseBlockEntityRenderer.Unbaked.CODEC);
    }

    @SubscribeEvent
    private static void registerStandaloneModels(ModelEvent.RegisterStandalone event) {
        CasingModels.loadModels(event);
    }

    private static final List<Runnable> blockEntityRendererRegistrations = new ArrayList<>();

    public static <T extends BlockEntity, S extends BlockEntityRenderState> void registerBlockEntityRenderer(
            Supplier<? extends BlockEntityType<? extends T>> bet,
            BlockEntityRendererProvider<T, S> renderer) {
        blockEntityRendererRegistrations.add(() -> BlockEntityRenderers.register(bet.get(), renderer));
    }

    private static void registerBlockEntityRenderer(DeferredHolder<Block, ? extends Block> blockDef) {
        if (blockDef.get() instanceof MachineBlock machine) {
            var blockEntity = machine.getBlockEntityInstance();
            BlockEntityType type = blockEntity.getType();

            if (blockEntity instanceof LargeTankMultiblockBlockEntity) {
                BlockEntityRenderers.register(type, MultiblockTankBER::new);
            } else if (blockEntity instanceof MultiblockMachineBlockEntity) {
                BlockEntityRenderers.register(type, MultiblockMachineBER::new);
            } else {
                BlockEntityRenderers.register(type, c -> new MachineBlockEntityRenderer(c));
            }
        }
    }

    @SubscribeEvent
    private static void registerBlockEntityRenderers(FMLClientSetupEvent event) {
        MIBlock.BLOCKS.getEntries().forEach(MIClient::registerBlockEntityRenderer);
        MIDynamicRegisters.BLOCKS.getEntries().forEach(MIClient::registerBlockEntityRenderer);

        BlockEntityRenderers.register(MIRegistries.CREATIVE_BARREL_BE.get(), context -> new BarrelRenderer(context.itemModelResolver(), 0x000000));
        BlockEntityRenderers.register(MIRegistries.CREATIVE_TANK_BE.get(), context -> new TankRenderer(0x000000));

        blockEntityRendererRegistrations.forEach(Runnable::run);
    }

    @SubscribeEvent
    private static void registerClientTooltipComponents(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(BarrelTooltipData.class, BarrelTooltipComponent::new);
        event.register(ConfigCardItem.TooltipData.class, ClientConfigCardTooltip::new);
        event.register(SteamDrillItem.SteamDrillTooltipData.class, SteamDrillTooltipComponent::new);
        event.register(MultiblockMemberTooltipData.class, MultiblockMemberTooltip::new);
    }

    @SubscribeEvent
    private static void registerGuiOverlays(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.SELECTED_ITEM_NAME, MI.id("activation_status"), HudRenderer::onRenderHud);
    }

    @SubscribeEvent
    private static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        MIKeybinds.init(event);
    }
}
