package dev.guzhenren.jian_dao_extension.client;

import dev.guzhenren.jian_dao_extension.GuzhenrenJianDaoExtensionMod;
import io.wispforest.owo.ui.base.BaseOwoScreen;
import io.wispforest.owo.ui.component.Components;
import io.wispforest.owo.ui.container.Containers;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.core.HorizontalAlignment;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.OwoUIAdapter;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.Surface;
import io.wispforest.owo.ui.core.VerticalAlignment;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

public final class OwoDemoScreen extends BaseOwoScreen<FlowLayout> {
    public OwoDemoScreen() {
        super(Component.translatable("screen." + GuzhenrenJianDaoExtensionMod.MODID + ".owo_demo.title"));
    }

    @Override
    protected @NotNull OwoUIAdapter<FlowLayout> createAdapter() {
        return OwoUIAdapter.create(this, Containers::verticalFlow);
    }

    @Override
    protected void build(FlowLayout rootComponent) {
        rootComponent
                .surface(Surface.VANILLA_TRANSLUCENT)
                .horizontalAlignment(HorizontalAlignment.CENTER)
                .verticalAlignment(VerticalAlignment.CENTER);

        var panel = Containers.verticalFlow(Sizing.fixed(248), Sizing.content());
        panel.surface(Surface.DARK_PANEL);
        panel.padding(Insets.of(12));
        panel.gap(6);
        panel.horizontalAlignment(HorizontalAlignment.CENTER);

        panel.child(Components.label(Component.translatable("screen." + GuzhenrenJianDaoExtensionMod.MODID + ".owo_demo.title"))
                .horizontalTextAlignment(HorizontalAlignment.CENTER));
        panel.child(Components.label(Component.translatable("screen." + GuzhenrenJianDaoExtensionMod.MODID + ".owo_demo.body"))
                .horizontalTextAlignment(HorizontalAlignment.CENTER));

        var actions = Containers.horizontalFlow(Sizing.content(), Sizing.content()).gap(6);
        actions.child(Components.button(Component.translatable("screen." + GuzhenrenJianDaoExtensionMod.MODID + ".owo_demo.ping"), button -> {
            if (this.minecraft != null && this.minecraft.player != null) {
                this.minecraft.player.displayClientMessage(
                        Component.translatable("message." + GuzhenrenJianDaoExtensionMod.MODID + ".owo_demo.ping"),
                        true);
            }
        }));
        actions.child(Components.button(Component.translatable("screen." + GuzhenrenJianDaoExtensionMod.MODID + ".owo_demo.close"), button -> this.onClose()));
        panel.child(actions);

        panel.child(Components.label(Component.translatable("screen." + GuzhenrenJianDaoExtensionMod.MODID + ".owo_demo.hint"))
                .horizontalTextAlignment(HorizontalAlignment.CENTER));

        rootComponent.child(panel);
    }
}
