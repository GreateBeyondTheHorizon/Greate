package electrolyte.greate;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.client.renderer.machine.DynamicRenderManager;
import com.gregtechceu.gtceu.utils.lang.FormattingUtil;
import com.mojang.logging.LogUtils;
import com.simibubi.create.AllRecipeTypes;
import com.tterrag.registrate.providers.ProviderType;
import com.tterrag.registrate.util.entry.ItemProviderEntry;
import com.tterrag.registrate.util.entry.RegistryEntry;
import dev.toma.configuration.Configuration;
import dev.toma.configuration.config.ConfigHolder;
import dev.toma.configuration.config.format.ConfigFormats;
import electrolyte.greate.compat.gtceu.client.renderer.machine.KineticBoxShaftRender;
import electrolyte.greate.compat.gtceu.client.renderer.machine.MillstoneCogRender;
import electrolyte.greate.compat.gtceu.client.renderer.machine.SawRender;
import electrolyte.greate.compat.gtceu.common.data.GreateRecipeTypes;
import electrolyte.greate.content.kinetics.fan.processing.GreateFanProcessingTypes;
import electrolyte.greate.foundation.advancement.GreateAdvancements;
import electrolyte.greate.foundation.data.GreateTagGen.GreateBlockTagGen;
import electrolyte.greate.foundation.data.GreateTagGen.GreateItemTagGen;
import electrolyte.greate.foundation.data.recipe.datagen.GreateItemApplicationRecipeGen;
import electrolyte.greate.infrastructure.config.GreateConfigs;
import electrolyte.greate.infrastructure.config.GreateRecipeConfig;
import electrolyte.greate.infrastructure.ponder.GreatePonderPlugin;
import electrolyte.greate.registry.GreateLang;
import electrolyte.greate.registry.ModRecipeTypes;
import it.unimi.dsi.fastutil.objects.ReferenceArrayList;
import it.unimi.dsi.fastutil.objects.ReferenceLinkedOpenHashSet;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.CreativeModeTab.DisplayItemsGenerator;
import net.minecraft.world.item.CreativeModeTab.ItemDisplayParameters;
import net.minecraft.world.item.CreativeModeTab.Output;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
import org.slf4j.Logger;

import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import static electrolyte.greate.compat.gtceu.common.data.machines.GreateMachines.MILLSTONES;

@Mod(Greate.MOD_ID)
public class Greate {

    public static final String MOD_ID = "greate";
    public static final Logger LOGGER = LogUtils.getLogger();
    public static GreateRecipeConfig CONFIG;
    public static RegistryEntry<CreativeModeTab> GREATE_TAB = GreateRegistries.REGISTRATE.defaultCreativeTab("greate",
            b -> b
                    .title(Component.translatable("itemGroup.greate"))
                    .icon(() -> MILLSTONES[GTValues.UHV].asStack())
                    .displayItems(new GreateRegistrateDisplayItemsGenerator())
                    .build())
                .register();

    public Greate(FMLJavaModLoadingContext context) {
        MinecraftForge.EVENT_BUS.register(this);
        context.getModEventBus().addListener(this::gatherData);
        context.getModEventBus().addListener(this::onRegister);
        context.getModEventBus().addListener(this::commonSetup);

        if(FMLLoader.getDist().isClient()) {
            DynamicRenderManager.register(Greate.id("millstone_cog"), MillstoneCogRender.TYPE);
            DynamicRenderManager.register(Greate.id("mechanical_saw_blade"), SawRender.TYPE);
            DynamicRenderManager.register(Greate.id("kinetic_box_shaft"), KineticBoxShaftRender.TYPE);
        }

        GreateRegistries.REGISTRATE.registerEventListeners(context.getModEventBus());

        context.getModEventBus().addGenericListener(MachineDefinition.class, GreateRegistries::registerMachines);
        context.getModEventBus().addGenericListener(GTRecipeType.class, GreateRegistries::registerRecipeTypes);
        context.getModEventBus().addGenericListener(TagPrefix.class, GreateRegistries::registerTagPrefixes);
        context.getModEventBus().addGenericListener(RecipeCapability.class, GreateRegistries::registerRecipeCapabilities);

        ModRecipeTypes.register(context.getModEventBus());

        GreateRegistries.REGISTRATE.addRegisterCallback(ForgeRegistries.BLOCKS.getRegistryKey(), () -> GreateConfigs.register(context));
        ConfigHolder<GreateRecipeConfig> configHolder = Configuration.registerConfig(GreateRecipeConfig.class, ConfigFormats.YAML);
        CONFIG = configHolder.getConfigInstance();
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, FormattingUtil.toLowerCaseUnderscore(path));
    }

    private void onRegister(RegisterEvent event) {
        GreateFanProcessingTypes.register();
    }

    private void gatherData(GatherDataEvent event) {
        GreateRegistries.REGISTRATE.addDataGenerator(ProviderType.LANG, p -> {
            PonderIndex.addPlugin(new GreatePonderPlugin());
            PonderIndex.getLangAccess().provideLang(Greate.MOD_ID, p::add);
            GreateAdvancements.provideLang(p::add);
            GreateLang.register(p);
        });
        if(event.includeServer()) {
            event.getGenerator().addProvider(true, new GreateAdvancements(event.getGenerator().getPackOutput()));
            GreateBlockTagGen blockTags = new GreateBlockTagGen(event.getGenerator().getPackOutput(), event.getLookupProvider(), Greate.MOD_ID, event.getExistingFileHelper());
            event.getGenerator().addProvider(true, blockTags);
            event.getGenerator().addProvider(true, new GreateItemTagGen(event.getGenerator().getPackOutput(), event.getLookupProvider(), blockTags.contentsGetter(), Greate.MOD_ID, event.getExistingFileHelper()));
            event.getGenerator().addProvider(true, new GreateItemApplicationRecipeGen(event.getGenerator().getPackOutput(), Greate.MOD_ID));
        }
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            GreateRecipeTypes.MILLING.addProxyRecipeType(AllRecipeTypes.MILLING.getType());
        });
    }

    public record GreateRegistrateDisplayItemsGenerator() implements DisplayItemsGenerator {

        @Override
        public void accept(ItemDisplayParameters itemDisplayParameters, Output output) {
            Predicate<Item> exclusionPredicate = excludedItems();
            List<Item> items = new LinkedList<>();
            items.addAll(collectBlocks(exclusionPredicate));
            items.addAll(collectItems(exclusionPredicate));
            for(Item item : items) {
                output.accept(new ItemStack(item));
            }
        }

        private static Predicate<Item> excludedItems() {
            Set<Item> exclusions = new ReferenceOpenHashSet<>();
            List<ItemProviderEntry<?>> simpleExclusions = List.of();
            for(ItemProviderEntry<?> entry : simpleExclusions) {
                exclusions.add(entry.asItem());
            }
            return exclusions::contains;
        }

        private List<Item> collectBlocks(Predicate<Item> exclusionPredicate) {
            List<Item> items = new ReferenceArrayList<>();
            for(RegistryEntry<Block> entry : GreateRegistries.REGISTRATE.getAll(Registries.BLOCK)) {
                if(!GreateRegistries.REGISTRATE.isInCreativeTab(entry, GREATE_TAB)) continue;
                Item item = entry.get().asItem();
                if(item == Items.AIR) continue;
                if(!exclusionPredicate.test(item)) items.add(item);
            }
            items = new ReferenceArrayList<>(new ReferenceLinkedOpenHashSet<>(items));
            return items;
        }

        private List<Item> collectItems(Predicate<Item> exclusionPredicate) {
            List<Item> items = new ReferenceArrayList<>();
            for(RegistryEntry<Item> entry : GreateRegistries.REGISTRATE.getAll(Registries.ITEM)) {
                if(!GreateRegistries.REGISTRATE.isInCreativeTab(entry, GREATE_TAB)) continue;
                if(entry.get() instanceof BlockItem) continue;
                if(!exclusionPredicate.test(entry.get())) items.add(entry.get());
            }
            items = new ReferenceArrayList<>(new ReferenceLinkedOpenHashSet<>(items));
            return items;
        }
    }
}
