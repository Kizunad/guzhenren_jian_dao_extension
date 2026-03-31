package dev.guzhenren.jian_dao_extension.client;

import dev.guzhenren.jian_dao_extension.GuzhenrenJianDaoExtensionMod;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

@Mod(value = GuzhenrenJianDaoExtensionMod.MODID, dist = Dist.CLIENT)
public final class GuzhenrenJianDaoExtensionClient {
    private static final KeyMapping OPEN_OWO_DEMO = new KeyMapping(
            "key." + GuzhenrenJianDaoExtensionMod.MODID + ".open_owo_demo",
            GLFW.GLFW_KEY_O,
            "key.categories.misc");

    public GuzhenrenJianDaoExtensionClient(IEventBus modEventBus) {
        modEventBus.addListener(this::onRegisterKeyMappings);
        NeoForge.EVENT_BUS.addListener(this::onClientTick);
    }

    private void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(OPEN_OWO_DEMO);
    }

    private void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }

        while (OPEN_OWO_DEMO.consumeClick()) {
            minecraft.setScreen(new OwoDemoScreen());
        }
    }
}
