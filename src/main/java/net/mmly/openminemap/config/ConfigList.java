package net.mmly.openminemap.config;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.mmly.openminemap.gui.AnchorWidget;
import org.jspecify.annotations.NonNull;

public class ConfigList extends AbstractSelectionList<AnchorWidget> {

    private static double savedScrollAmount;

    public ConfigList(Minecraft minecraftClient, int width, int height, int y, int itemHeight) {
        super(minecraftClient, width, height, y, itemHeight);
    }

    public void restoreScroll() {
        setScrollAmount(savedScrollAmount);
    }

    @Override
    public int addEntry(@NonNull AnchorWidget entry) {
        return super.addEntry(entry);
    }

    public int getItemCount() {
        return super.getItemCount();
    }

    @Override
    public void extractWidgetRenderState(@NonNull GuiGraphicsExtractor graphics) {
        super.extractWidgetRenderState(graphics);
        savedScrollAmount = scrollAmount();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    protected void updateWidgetNarration(@NonNull NarrationElementOutput builder) {

    }

    @Override
    protected void extractSelection(@NonNull GuiGraphicsExtractor graphics, @NonNull AnchorWidget entry, int i) {
        /*do nothing*/
    }
}
