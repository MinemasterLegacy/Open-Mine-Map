package net.mmly.openminemap.raster;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.Layout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.WarningScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.mmly.openminemap.OpenMineMap;
import net.mmly.openminemap.enums.ConfigOption;
import net.mmly.openminemap.util.ConfigFile;
import org.jspecify.annotations.NonNull;

public class RasterWarningScreen extends WarningScreen {

    protected final Screen parent;

    protected RasterWarningScreen() {
        super(
                Component.translatable("omm.raster.warning.title").withStyle(ChatFormatting.BOLD),
                Component.translatable("omm.raster.warning.body")
                        .append(Component.translatable("omm.raster.warning.disclaimer").withStyle(ChatFormatting.BOLD)),
                Component.translatable("multiplayerWarning.check"), Component.literal(""));
        parent = Minecraft.getInstance().gui.screen();
    }

    @Override
    protected @NonNull Layout addFooterButtons() {
        LinearLayout directionalLayoutWidget = LinearLayout.horizontal().spacing(8);
        directionalLayoutWidget.addChild(Button.builder(CommonComponents.GUI_PROCEED, (_) -> {
            if (this.stopShowing == null) {
                OpenMineMap.LOGGER.error("Could not determine stop showing preference: Checkbox is null!");
            } else {
                if (this.stopShowing.selected()) {
                    ConfigOption._RASTER_WARNING_ACCEPTED.write("true");
                    ConfigFile.writeToFile();
                }
            }

            this.minecraft.gui.setScreen(new CreateRasterScreen(null));
        }).build());
        directionalLayoutWidget.addChild(Button.builder(CommonComponents.GUI_BACK, (_) -> this.onClose()).build());
        return directionalLayoutWidget;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().gui.setScreen(parent);
    }
}
