package net.mmly.openminemap.gui;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.mmly.openminemap.draw.UGraphics;
import net.mmly.openminemap.enums.ConfigOption;
import net.mmly.openminemap.hud.HudMap;
import net.mmly.openminemap.map.DrawableClaim;
import net.mmly.openminemap.maps.OmmMap;
import net.mmly.openminemap.util.ColorUtil;
import net.mmly.openminemap.util.ConfigFile;
import org.jspecify.annotations.NonNull;

import java.util.function.BooleanSupplier;

public class ToggleButtonLayer extends AbstractWidget {

    private final Type TYPE;

    public ToggleButtonLayer(int x, int y, Type type) {
        super(x, y, 20, 20, Component.nullToEmpty(""));
        this.TYPE = type;
        setOwnTooltip();
    }

    public void draw() {
        if (MapScreen.semiTransparentUi) UGraphics.setTextureAlpha(UGraphics.SEMI_TRANSPARENT_UI_ALPHA);
        if (!ButtonLayer.texturedButtons) {
            UGraphics.drawButtonOnWidget(this, false, isHovered());
            UGraphics.drawTexture(TYPE.getShadowIdentifier(isOn()), getX() + 1, getY() + 1, getWidth(), getHeight());
        }
        UGraphics.drawTexture(TYPE.getIdentifier(isOn(), isHovered()), getX(), getY(), getWidth(), getHeight());
        UGraphics.resetTextureAlpha();
    }

    private boolean isOn() {
        if (TYPE == Type.CLAIM_RENDERING) return OmmMap.renderClaimsToggle;
        if (TYPE == Type.TOGGLE_HUDMAP) return HudMap.hudEnabled;
        return false;
    }

    @Override
    protected boolean isValidClickButton(MouseButtonInfo input) {
        return input.button() == InputConstants.MOUSE_BUTTON_LEFT || input.button() == InputConstants.MOUSE_BUTTON_RIGHT;
    }

    private void setOwnTooltip() {
        this.setTooltip(Tooltip.create(Component.nullToEmpty(
                Component.translatable(TYPE.topTooltipKey).getString() +
                        "\n" +
                        Component.translatable(TYPE.bottomTooltipKey).getString() +
                        "\n" +
                        (TYPE.isEnabled() ? Component.translatable("omm.fullscreen.hud-toggle.enabled").getString() : Component.translatable("omm.fullscreen.hud-toggle.disabled").getString())
        )));
    }

    @Override
    protected void extractWidgetRenderState(@NonNull GuiGraphicsExtractor context) {
        //context.fill(getX(), getY(), getX() + this.width, getY() + this.height, 0x00000000); //0x00000000
        if (this.isHovered()) context.requestCursor(CursorTypes.POINTING_HAND);
    }

    @Override
    public void onClick(@NonNull MouseButtonEvent event, boolean doubled) {
        if (TYPE == Type.CLAIM_RENDERING) {
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                OmmMap.renderClaimsToggle = !OmmMap.renderClaimsToggle;
                setOwnTooltip();
                ConfigFile.writeParameter(ConfigOption._CLAIMS_TOGGLE, Boolean.toString(OmmMap.renderClaimsToggle));
            }
            if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
                DrawableClaim.reloadClaimData(true, false, true);
            }
        }

        if (TYPE == Type.TOGGLE_HUDMAP) {
            HudMap.toggleEnabled();
            setOwnTooltip();
        }

    }

    @Override
    protected void updateWidgetNarration(@NonNull NarrationElementOutput builder) {
    }

    public enum Type {
        CLAIM_RENDERING(
                "omm.claims.toggle",
                "omm.claims.reload",
                () -> OmmMap.renderClaimsToggle,
                "claims"
        ),
        TOGGLE_HUDMAP(
                "omm.fullscreen.hud-toggle.name",
                "omm.fullscreen.hud-toggle.description",
                () -> HudMap.hudEnabled,
                "map"
        );

        public final String topTooltipKey;
        public final String bottomTooltipKey;
        private final BooleanSupplier stateDeterminer;
        private final String fileName;

        private final Identifier onGeneratedIdentifier;
        private final Identifier offGeneratedIdentifier;
        private final Identifier onGeneratedShadowIdentifier;
        private final Identifier offGeneratedShadowIdentifier;

        Type(String topTooltipKey, String bottomTooltipKey, BooleanSupplier stateDeterminer, String fileName) {
            this.topTooltipKey = topTooltipKey;
            this.bottomTooltipKey = bottomTooltipKey;
            this.stateDeterminer = stateDeterminer;
            this.fileName = fileName;

            onGeneratedIdentifier = Identifier.fromNamespaceAndPath("openminemap", "buttons/vanilla/generated/" + fileName + "on.png");
            offGeneratedIdentifier = Identifier.fromNamespaceAndPath("openminemap", "buttons/vanilla/generated/" + fileName + "off.png");
            onGeneratedShadowIdentifier = ColorUtil.getColoredIdentifier(onGeneratedIdentifier, 0x00003e);
            offGeneratedShadowIdentifier = ColorUtil.getColoredIdentifier(offGeneratedIdentifier, 0x00003e);

        }

        public Identifier getShadowIdentifier(boolean on) {
            return on ? onGeneratedShadowIdentifier : offGeneratedShadowIdentifier;
        }

        public Identifier getIdentifier(boolean on, boolean highlighted) {
            if (!ButtonLayer.texturedButtons) {
                if (on) return onGeneratedIdentifier;
                return offGeneratedIdentifier;
            }
            return Identifier.fromNamespaceAndPath("openminemap", "buttons/vanilla/" + (highlighted ? "hover" : "default") + "/" + fileName + (on ? "on" : "off") + ".png");
        }

        public boolean isEnabled() {
            return stateDeterminer.getAsBoolean();
        }
    }
}
