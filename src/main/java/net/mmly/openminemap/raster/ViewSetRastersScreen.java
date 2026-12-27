package net.mmly.openminemap.raster;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.mmly.openminemap.draw.Justify;
import net.mmly.openminemap.draw.UGraphics;
import net.mmly.openminemap.gui.MapScreen;
import net.mmly.openminemap.util.ConfigFile;
import net.mmly.openminemap.util.RasterProvider;
import net.mmly.openminemap.util.TileUrl;
import net.mmly.openminemap.util.TileUrlFile;
import org.jspecify.annotations.NonNull;

public class ViewSetRastersScreen extends RasterScreen {

    private static ViewSetRastersScreen instance;

    public ViewSetRastersScreen(boolean updateReturnScreen) {
        super(0, updateReturnScreen);
        instance = this;
        if (updateReturnScreen) MapScreen.updateAltScreenMap(returnScreen, this);
    }

    public static ViewSetRastersScreen getInstance() {
        return instance;
    }

    @Override
    void populateRasterList() {
        if (!TileUrlFile.loadFailed)
            this.addRaster(new RasterLayerWidget(Component.nullToEmpty("Add Overlay"), null, null));

        for (TileUrl url : RasterProvider.getCurrentOverlays().reversed()) {
            if (url.layerType == LayerType.LOCAL_GEN)
                addRaster(new RasterLayerWidget(Component.nullToEmpty("OpenMineMap"), TileUrl.generatedLayerUrl, LayerType.LOCAL_GEN));
            else
                addRaster(new RasterLayerWidget(Component.nullToEmpty(url.name), url, LayerType.OVERLAY));
        }

        addRaster(new RasterLayerWidget(RasterProvider.getCurrentBaseRaster()));
    }

    @Override
    public void onClose() {
        super.onClose();
        RasterProvider.writeOverlayInfo();
        TileUrlFile.saveCustomRastersToFile();
        ConfigFile.writeToFile();
        MapScreen.updateAltScreenMap(this, returnScreen);
    }

    public void addOpacitySlider(OpacitySlider slider) {
        this.addRenderableWidget(slider);
    }

    @Override
    public void extractRenderState(@NonNull GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        if (TileUrlFile.loadFailed) UGraphics.drawJustifiedText(
                Component.translatable("omm.error.raster-load-failed").withStyle(ChatFormatting.RED).withStyle(ChatFormatting.ITALIC),
                Justify.CENTER,
                width / 2,
                height - 25,
                0xFFFFFFFF,
                true
        );
    }
}
