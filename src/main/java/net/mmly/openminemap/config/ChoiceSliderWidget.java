package net.mmly.openminemap.config;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.mmly.openminemap.enums.ConfigOption;
import net.mmly.openminemap.gui.AnchorWidget;
import net.mmly.openminemap.util.ConfigFile;
import org.jspecify.annotations.NonNull;

import java.util.List;

public class ChoiceSliderWidget extends AbstractSliderButton implements ConfigChoice {

    private final List<String> options;
    private final Component message;
    private final ConfigOption configOption;
    protected AnchorWidget anchor;
    private final boolean optionIsLiteral;
    protected int selection;

    public ChoiceSliderWidget(List<String> options, ConfigOption configOption, boolean optionIsLiteral) {
        super(0, -100, 200, 20, Component.empty(), 0);
        this.options = options;
        this.message = Component.translatable(configOption.message);
        this.configOption = configOption;
        selection = getSelectedOption();
        this.value = (1F / (options.size() - 1)) * selection;
        this.setTooltip(Tooltip.create(Component.translatable(configOption.tooltip)));
        this.optionIsLiteral = optionIsLiteral;
        updateMessage();
    }

    public ChoiceSliderWidget(List<String> options, ConfigOption configOption) {
        this(options, configOption, false);
    }

    @Override
    protected void updateMessage() {
        this.setMessage(Component.nullToEmpty(message.getString() + ": " + getTranslatedOption(options.get(selection))));
    }

    protected int getSelectedOption() {
        String selectedOption = configOption.getAsString();
        for (int i = 0; i < options.size(); i++) {
            if (selectedOption.equalsIgnoreCase(options.get(i))) return i;
        }
        return 0;
    }

    private String getTranslatedOption(String option) {
        if (optionIsLiteral) return option;
        else return Component.translatable("omm.config.state." + (option.toLowerCase())).getString();
    }

    @Override
    protected void applyValue() {
        selection = Math.max(0, (int) Math.ceil(this.value * options.size()) - 1);
    }

    @Override
    public void setAnchor(AnchorWidget anchor) {
        this.anchor = anchor;
    }

    public void writeParameterToFile() {
        ConfigFile.writeParameter(configOption, options.get(selection).toLowerCase());
    }

    @Override
    public void extractWidgetRenderState(@NonNull GuiGraphicsExtractor graphics) {
        if (!anchor.drawNow) return;
        this.setX(anchor.getX());
        this.setY(anchor.getY());
        this.width = anchor.getWidth();
        super.extractWidgetRenderState(graphics);
    }
}