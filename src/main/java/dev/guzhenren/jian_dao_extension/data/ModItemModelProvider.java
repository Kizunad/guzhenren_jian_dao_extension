package dev.guzhenren.jian_dao_extension.data;

import dev.guzhenren.jian_dao_extension.GuzhenrenJianDaoExtensionMod;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public final class ModItemModelProvider extends ItemModelProvider {
    public ModItemModelProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, GuzhenrenJianDaoExtensionMod.MODID, existingFileHelper);
    }

    @Override
    protected void registerModels() {
        withExistingParent("frame_block", modLoc("block/frame_block"));

        getBuilder("frame_probe")
                .parent(new ModelFile.UncheckedModelFile("item/generated"))
                .texture("layer0", mcLoc("item/echo_shard"));
    }
}
