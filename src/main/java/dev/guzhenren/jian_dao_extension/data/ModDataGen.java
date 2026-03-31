package dev.guzhenren.jian_dao_extension.data;

import dev.guzhenren.jian_dao_extension.GuzhenrenJianDaoExtensionMod;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;

public final class ModDataGen {
    private ModDataGen() {}

    public static void onGatherData(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();
        ExistingFileHelper existingFileHelper = event.getExistingFileHelper();
        CompletableFuture<HolderLookup.Provider> lookupProvider = event.getLookupProvider();

        generator.addProvider(true, new ModLanguageProvider(output));
        generator.addProvider(true, new ModBlockStateProvider(output, existingFileHelper));
        generator.addProvider(true, new ModItemModelProvider(output, existingFileHelper));

        generator.addProvider(true, new ModRecipeProvider(output, lookupProvider));
        generator.addProvider(true, new LootTableProvider(output, lookupProvider));

        GuzhenrenJianDaoExtensionMod.LOGGER.info("Registered datagen providers for {}", GuzhenrenJianDaoExtensionMod.MODID);
    }

    private static final class LootTableProvider extends net.minecraft.data.loot.LootTableProvider {
        private LootTableProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
            super(output, Set.of(), List.of(new SubProviderEntry(ModBlockLootProvider::new, LootContextParamSets.BLOCK)), lookupProvider);
        }
    }
}
