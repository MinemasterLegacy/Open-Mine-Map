package net.mmly.openminemap.config;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.mmly.openminemap.draw.UGraphics;
import net.mmly.openminemap.enums.ConfigOption;
import net.mmly.openminemap.enums.WebIcon;
import net.mmly.openminemap.gui.AnchorWidget;
import net.mmly.openminemap.util.ConfigFile;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.List;

public class ChoiceMultiSelectWidget extends AbstractWidget implements ConfigChoice {

    private final ArrayList<WebIcon> highlighted = new ArrayList<>();
    private final List<WebIcon> icons; //todo make this take a dynamic list of icons in some way (for context menu future usage)
    private final ConfigOption configOption;
    private AnchorWidget anchor;
    private int[] iconPositions;
    private int highlightedIcon = -1;

    public ChoiceMultiSelectWidget(List<WebIcon> icons, ConfigOption option) {
        super(0, -100, 200, 20, Component.nullToEmpty(""));
        this.icons = icons;
        this.configOption = option;

        for (String s : option.getAsString().split(",")) {
            WebIcon icon = WebIcon.getEnumFromName(s);
            if (icon != null) highlighted.add(icon);
        }
    }

    private void calculateIconPositions() {
        iconPositions = new int[icons.size()];

        int numIcons = icons.size();
        double spacePerIcon = (double) (width - 2) / numIcons;
        int margin = (int) ((spacePerIcon - 12) / 2);

        for (int i = 0; i < iconPositions.length; i++) {
            iconPositions[i] = (int) (1 + (i * spacePerIcon) + margin);
        }
    }

    private int getIconPosition(WebIcon icon) {
        return iconPositions[icons.indexOf(icon)];
    }

    @Override
    public void setAnchor(AnchorWidget anchor) {
        this.anchor = anchor;
    }

    @Override
    public void writeParameterToFile() {
        StringBuilder value = new StringBuilder();
        for (WebIcon icon : WebIcon.ORDERED_LIST) {
            if (highlighted.contains(icon)) value.append(icon.IMG_NAME).append(",");
        }
        if (!value.isEmpty()) value.deleteCharAt(value.length() - 1);
        ConfigFile.writeParameter(configOption, value.toString());
    }

    private void calculateHighlightedIcon(int mouseX, int mouseY) {
        for (int i = 0; i < icons.size(); i++) {
            if (getX() + iconPositions[i] < mouseX && getY() + 2 < mouseY && getX() + iconPositions[i] + 12 >= mouseX && getBottom() - 2 >= mouseY) {
                highlightedIcon = i;
                return;
            }
        }
        highlightedIcon = -1;
    }

    @Override
    public void onClick(@NonNull MouseButtonEvent click, boolean doubled) {
        if (highlightedIcon < 0) return;
        WebIcon icon = icons.get(highlightedIcon);
        if (highlighted.contains(icon)) highlighted.remove(icon);
        else highlighted.add(icon);
    }

    @Override
    protected void extractWidgetRenderState(@NonNull GuiGraphicsExtractor graphics) {
        if (!anchor.drawNow) return;
        this.setX(anchor.getX());
        this.setY(anchor.getY());
        this.width = anchor.getWidth();

        if (iconPositions == null) calculateIconPositions();
        calculateHighlightedIcon(graphics.mouseX(), graphics.mouseY());

        UGraphics.setGraphics(graphics);
        graphics.fill(getX(), getY(), getRight(), getBottom(), 0xFF000000);
        graphics.enableScissor(getX(), getY(), getRight(), getBottom());

        for (WebIcon icon : WebIcon.ORDERED_LIST) {
            if (highlighted.contains(icon)) {
                UGraphics.drawTexture(icon.TEX_HIGHLIGHT, getX() + getIconPosition(icon), getY() + 2, 12, 16);
            }
            if (icons.indexOf(icon) == highlightedIcon) {
                UGraphics.setTextureAlpha(0x7f);
                UGraphics.drawTexture(icon.TEX_HIGHLIGHT, getX() + getIconPosition(icon), getY() + 2, 12, 16);
                UGraphics.resetTextureAlpha();
            }
            UGraphics.drawTexture(icon.TEX_ICON, getX() + getIconPosition(icon) + 1, getY() + 3, 10, 14);
        }
        UGraphics.borderWidget(this, isFocused() ? 0xFFFFFFFF : 0xFF7f7f7f);
        graphics.disableScissor();

        if (highlightedIcon > -1) {
            graphics.setTooltipForNextFrame(Minecraft.getInstance().font, icons.get(highlightedIcon).TEXT, graphics.mouseX(), graphics.mouseY());
            graphics.requestCursor(CursorTypes.POINTING_HAND);
        }
    }

    @Override
    protected void updateWidgetNarration(@NonNull NarrationElementOutput builder) {
    }
}
