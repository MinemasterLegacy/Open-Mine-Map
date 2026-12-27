package net.mmly.openminemap.config;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.mmly.openminemap.OpenMineMapClient;
import net.mmly.openminemap.enums.ConfigOption;
import net.mmly.openminemap.gui.AnchorWidget;
import net.mmly.openminemap.util.ConfigFile;
import org.jspecify.annotations.NonNull;

import java.util.List;

public class ChoiceButtonWidget extends Button implements ConfigChoice {

    private final List<String> options;
    private final ConfigOption configOption;
    private final Component message;
    private AnchorWidget anchor;
    private int selection;
    private final boolean optionIsLiteral;

    protected ChoiceButtonWidget(List<String> options, ConfigOption configOption, boolean optionIsLiteral) {
        super(0, -100, 120, 20, Component.empty(), (buttonWidget) -> buttonWidget.onPress(OpenMineMapClient.NULL_EVENT), Button.DEFAULT_NARRATION);
        this.options = options;
        this.message = Component.translatable(configOption.message);
        this.setTooltip(Tooltip.create(Component.translatable(configOption.tooltip)));
        this.configOption = configOption;
        selection = getSelectedOption();
        this.optionIsLiteral = optionIsLiteral;
        refreshMessage();
    }

    protected ChoiceButtonWidget(List<String> options, ConfigOption configOption) {
        this(options, configOption, false);
    }

    private int getSelectedOption() {
        String selectedOption = configOption.getAsString();
        for (int i = 0; i < options.size(); i++) {
            if (selectedOption.equals(options.get(i).toLowerCase())) return i;
        }
        return 0;
    }

    private String getTranslatedOption(String option) {
        if (optionIsLiteral) return option;
        return Component.translatable("omm.config.state." + (option.toLowerCase())).getString();
    }

    @Override
    public void onPress(@NonNull InputWithModifiers input) {
        cycleOption();
    }

    private void refreshMessage() {
        this.setMessage(Component.nullToEmpty(message.getString() + ": " + getTranslatedOption(options.get(selection))));
    }

    private void cycleOption() {
        selection++;
        selection %= options.size();
        refreshMessage();
    }

    @Override
    public void setAnchor(AnchorWidget anchor) {
        this.anchor = anchor;
    }

    public void writeParameterToFile() {
        ConfigFile.writeParameter(configOption, options.get(selection).toLowerCase());
    }

    @Override
    protected void extractContents(@NonNull GuiGraphicsExtractor graphics) {
        if (!anchor.drawNow) return;
        this.setX(anchor.getX());
        this.setY(anchor.getY());
        this.width = anchor.getWidth();
        this.extractDefaultSprite(graphics);
        this.extractDefaultLabel(graphics.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE));
    }

}
