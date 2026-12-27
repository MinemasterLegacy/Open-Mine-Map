package net.mmly.openminemap.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.NonNull;

public class AnchorWidget extends ObjectSelectionList.Entry<AnchorWidget> {

    public AbstractWidget widget;
    public boolean drawNow = false;

    @Override
    public @NonNull Component getNarration() {
        return Component.nullToEmpty("");
    }

    public void setWidget(AbstractWidget widget) {
        this.widget = widget;
    }

    @Override
    public boolean mouseClicked(@NonNull MouseButtonEvent event, boolean doubled) {
        return widget.mouseClicked(event, doubled);
    }

    @Override
    public boolean mouseDragged(@NonNull MouseButtonEvent event, double offsetX, double offsetY) {
        return widget.mouseDragged(event, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(@NonNull MouseButtonEvent event) {
        return widget.mouseReleased(event);
    }

    @Override
    public boolean charTyped(@NonNull CharacterEvent event) {
        return widget.charTyped(event);
    }

    @Override
    public boolean keyPressed(@NonNull KeyEvent event) {
        return widget.keyPressed(event);
    }

    @Override
    public boolean keyReleased(@NonNull KeyEvent event) {
        return widget.keyReleased(event);
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        super.mouseMoved(mouseX, mouseY);
    }

    @Override
    public void setFocused(boolean focused) {
        widget.setFocused(focused);
    }

    @Override
    public void extractContent(@NonNull GuiGraphicsExtractor graphics, boolean hovered) {
        drawNow = true;
        widget.extractRenderState(graphics);
        drawNow = false;
    }
}
