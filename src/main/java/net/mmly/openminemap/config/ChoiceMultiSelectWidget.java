package net.mmly.openminemap.config;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.mmly.openminemap.draw.UContext;
import net.mmly.openminemap.enums.ConfigOptions;
import net.mmly.openminemap.enums.WebIcon;
import net.mmly.openminemap.gui.AnchorWidget;
import net.mmly.openminemap.util.ConfigFile;

import java.util.ArrayList;
import java.util.List;

public class ChoiceMultiSelectWidget extends AbstractWidget implements ConfigChoice{

    AnchorWidget anchor;
    private final ArrayList<WebIcon> highlighted = new ArrayList<>();
    private int[] iconPositions;
    List<WebIcon> options;
    int highlightedIcon = -1;

    public ChoiceMultiSelectWidget(List<WebIcon> options, ConfigOptions configOptions) {
        super(0, -100, 200, 20, Component.nullToEmpty(""));

        this.options = options;

        for (String s : ConfigOptions.WEB_OPTIONS.getAsString().split(",")) {
            WebIcon icon = WebIcon.getEnumFromName(s);
            if (icon != null) highlighted.add(icon);
        }

    }

    private void calculateIconPositions() {
        iconPositions = new int[options.size()];

        int numIcons = options.size();
        double spacePerIcon = (double) (width - 2) / numIcons;
        int margin = (int) ((spacePerIcon - 12) / 2);

        for (int i = 0; i < iconPositions.length; i++) {
            iconPositions[i] = (int) (1 + (i * spacePerIcon) + margin);
        }
    }

    private int getIconPosition(WebIcon icon) {
        return iconPositions[options.indexOf(icon)];
    }

    @Override
    public void setAnchor(AnchorWidget anchor) {
        this.anchor = anchor;
    }

    @Override
    public void writeParameterToFile() {
        StringBuilder value = new StringBuilder();
        for (WebIcon icon : WebIcon.ORDERED_LIST) {
            if (highlighted.contains(icon)) value.append(icon.imageName).append(",");
        }
        if (!value.isEmpty()) value.deleteCharAt(value.length()-1);
        ConfigFile.writeParameter(ConfigOptions.WEB_OPTIONS, value.toString());
    }

    private void calculateHighlightedIcon(int mouseX, int mouseY) {
        for (int i = 0; i < options.size(); i++) {
            if (getX() + iconPositions[i] < mouseX && getY() + 2 < mouseY && getX() + iconPositions[i] + 12 >= mouseX && getBottom() - 2 >= mouseY) {
                highlightedIcon = i;
                return;
            }
        }
        highlightedIcon = -1;
    }

    @Override
    public void onClick(MouseButtonEvent click, boolean doubled) {
        if (highlightedIcon < 0) return;
        WebIcon icon = options.get(highlightedIcon);
        if (highlighted.contains(icon)) highlighted.remove(icon);
        else highlighted.add(icon);
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor context) {
        if (!anchor.drawNow) return;
        this.setX(anchor.getX());
        this.setY(anchor.getY());
        this.width = anchor.getWidth();

        if (iconPositions == null) calculateIconPositions();
        calculateHighlightedIcon(context.mouseX(), context.mouseY());

        UContext.setContext(context);
        context.fill(getX(), getY(), getRight(), getBottom(), 0xFF000000);
        context.enableScissor(getX(), getY(), getRight(), getBottom());

        for (WebIcon icon : WebIcon.ORDERED_LIST) {
            if (highlighted.contains(icon)) {
                UContext.drawTexture(icon.highlight, getX() + getIconPosition(icon), getY() + 2, 12, 16);
            }
            if (options.indexOf(icon) == highlightedIcon) {
                UContext.setTextureAlpha(0x7f);
                UContext.drawTexture(icon.highlight, getX() + getIconPosition(icon), getY() + 2, 12, 16);
                UContext.resetTextureAlpha();
            }
            UContext.drawTexture(icon.icon, getX() + getIconPosition(icon) + 1, getY() + 3, 10, 14);
        }
        UContext.borderWidget(this, isFocused() ? 0xFFFFFFFF : 0xFF7f7f7f);
        context.disableScissor();

        if (highlightedIcon > -1) {
            context.setTooltipForNextFrame(Minecraft.getInstance().font, options.get(highlightedIcon).tooltipText, context.mouseX(), context.mouseY());
            context.requestCursor(CursorTypes.POINTING_HAND);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput builder) {

    }
}
