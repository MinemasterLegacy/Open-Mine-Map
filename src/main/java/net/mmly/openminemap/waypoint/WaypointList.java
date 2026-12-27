package net.mmly.openminemap.waypoint;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.mmly.openminemap.gui.AnchorWidget;
import org.jspecify.annotations.NonNull;

public class WaypointList extends AbstractSelectionList<AnchorWidget> {

    private static double savedScrollAmount;

    public WaypointList(Minecraft minecraftClient, int width, int height, int y, int itemHeight) {
        super(minecraftClient, width, height, y, itemHeight);
    }

    public void restoreScroll() { //todo use this
        setScrollAmount(savedScrollAmount);
    }

    @Override
    public boolean mouseClicked(@NonNull MouseButtonEvent event, boolean doubled) {
        this.setFocused(null);
        return super.mouseClicked(event, doubled);
    }

    @Override
    public int addEntry(@NonNull AnchorWidget entry) {
        return super.addEntry(entry);
    }

    @Override
    protected void updateWidgetNarration(@NonNull NarrationElementOutput builder) {

    }

    @Override
    protected void extractSelection(@NonNull GuiGraphicsExtractor graphics, @NonNull AnchorWidget entry, int i) {
        //do nothing
    }

    @Override
    public void extractWidgetRenderState(@NonNull GuiGraphicsExtractor context) {
        super.extractWidgetRenderState(context);
        savedScrollAmount = scrollAmount();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }
}