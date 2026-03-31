package dev.guzhenren.jian_dao_extension.data;

import dev.guzhenren.jian_dao_extension.GuzhenrenJianDaoExtensionMod;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

public final class ModLanguageProvider extends LanguageProvider {
    public ModLanguageProvider(PackOutput output) {
        super(output, GuzhenrenJianDaoExtensionMod.MODID, "en_us");
    }

    @Override
    protected void addTranslations() {
        add("itemGroup." + GuzhenrenJianDaoExtensionMod.MODID, "Guzhenren Jian Dao Extension");

        add(GuzhenrenJianDaoExtensionMod.FRAME_BLOCK.get(), "Frame Block");
        add(GuzhenrenJianDaoExtensionMod.FRAME_PROBE.get(), "Frame Probe");

        add("key." + GuzhenrenJianDaoExtensionMod.MODID + ".open_owo_demo", "Open Owo Demo");

        add("screen." + GuzhenrenJianDaoExtensionMod.MODID + ".owo_demo.title", "Owo UI is wired");
        add("screen." + GuzhenrenJianDaoExtensionMod.MODID + ".owo_demo.body", "This proof screen is code-driven, centered, and ready for future client tooling.");
        add("screen." + GuzhenrenJianDaoExtensionMod.MODID + ".owo_demo.ping", "Ping chat");
        add("screen." + GuzhenrenJianDaoExtensionMod.MODID + ".owo_demo.close", "Close");
        add("screen." + GuzhenrenJianDaoExtensionMod.MODID + ".owo_demo.hint", "Press O in-game to reopen this screen.");
        add("message." + GuzhenrenJianDaoExtensionMod.MODID + ".owo_demo.ping", "Owo UI responded from Guzhenren Jian Dao Extension.");
    }
}
