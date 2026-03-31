package dev.guzhenren.jian_dao_extension.data;

import dev.guzhenren.jian_dao_extension.GuzhenrenJianDaoExtensionMod;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;

public final class ModBlockLootProvider extends BlockLootSubProvider {
    public ModBlockLootProvider(HolderLookup.Provider provider) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), provider);
    }

    @Override
    protected void generate() {
        dropSelf(GuzhenrenJianDaoExtensionMod.FRAME_BLOCK.get());
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return BuiltInRegistries.BLOCK.entrySet().stream()
                .filter(entry -> entry.getKey().location().getNamespace().equals(GuzhenrenJianDaoExtensionMod.MODID))
                .map(Map.Entry::getValue)
                .collect(Collectors.toList());
    }
}
