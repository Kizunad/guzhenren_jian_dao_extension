package dev.guzhenren.jian_dao_extension.gametest;

import dev.guzhenren.jian_dao_extension.GuzhenrenJianDaoExtensionMod;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(GuzhenrenJianDaoExtensionMod.MODID)
@PrefixGameTestTemplate(false)
public final class ModGameTests {
    private ModGameTests() {}

    @GameTest(templateNamespace = GuzhenrenJianDaoExtensionMod.MODID, template = "empty_3x4x3")
    public static void frameBlockCanBePlaced(GameTestHelper helper) {
        BlockPos center = new BlockPos(1, 1, 1);

        helper.setBlock(center, GuzhenrenJianDaoExtensionMod.FRAME_BLOCK.get());
        helper.assertBlock(center, block -> block == GuzhenrenJianDaoExtensionMod.FRAME_BLOCK.get(), "Expected the registered frame block at the center of the template");
        helper.succeed();
    }
}
