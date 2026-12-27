package net.mmly.openminemap.raster;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.mmly.openminemap.gui.AnchorWidget;
import org.jspecify.annotations.NonNull;

public class RasterList extends AbstractSelectionList<AnchorWidget> {

    public RasterList(Minecraft minecraftClient, int width, int height, int y, int itemHeight) {
        super(minecraftClient, width, height, y, itemHeight);
    }

    @Override
    public int addEntry(@NonNull AnchorWidget entry) {
        return super.addEntry(entry);
    }

    @Override
    protected void updateWidgetNarration(@NonNull NarrationElementOutput builder) {

    }

    @Override
    public void extractWidgetRenderState(@NonNull GuiGraphicsExtractor context) {
        super.extractWidgetRenderState(context);
    }

    @Override
    protected void extractSelection(@NonNull GuiGraphicsExtractor graphics, @NonNull AnchorWidget entry, int outlineColor) {
        //do nothing
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean mouseReleased(@NonNull MouseButtonEvent event) {
        for (AnchorWidget widget : children()) {
            if (widget.isMouseOver(event.x(), event.y())) {
                widget.mouseReleased(event);
                break;
            }
        }
        return super.mouseReleased(event);
    }
}
