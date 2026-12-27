package net.mmly.openminemap.draw;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2f;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;

import static net.mmly.openminemap.draw.UGraphics.sortTriangleToDrawOrder;

public class PolygonsGuiElementRenderState implements GuiElementRenderState {

    private final ScreenRectangle scissorArea;
    private final Matrix3x2f pose;
    private final int color;
    private final ArrayList<float[][][]> polygons = new ArrayList<>();

    public PolygonsGuiElementRenderState(GuiGraphicsExtractor graphics, int color) {
        this.scissorArea = graphics.scissorStack.peek();
        this.pose = graphics.pose();
        this.color = color;
    }

    public void addPolygon(float[][][] polygon) {
        polygons.add(polygon);
    }

    @Override
    public void buildVertices(@NonNull VertexConsumer vertexConsumer) {
        for (float[][][] polygon : polygons) {
            for (float[][] triangle : polygon) {
                triangle = sortTriangleToDrawOrder(triangle);
                if (triangle == null) continue;

                vertexConsumer.addVertexWith2DPose(pose, triangle[0][0], triangle[0][1]).setColor(color);
                vertexConsumer.addVertexWith2DPose(pose, triangle[1][0], triangle[1][1]).setColor(color);
                vertexConsumer.addVertexWith2DPose(pose, triangle[2][0], triangle[2][1]).setColor(color);
                vertexConsumer.addVertexWith2DPose(pose, triangle[1][0], triangle[1][1]).setColor(color);
            }
        }
    }

    @Override
    public @NonNull GuiPipeline pipeline() {
        return GuiPipeline.DEFAULT;
    }

    @Override
    public @NonNull TextureSetup textureSetup() {
        return TextureSetup.noTexture();
    }

    @Override
    public @Nullable ScreenRectangle scissorArea() {
        return scissorArea;
    }

    @Override
    public @Nullable ScreenRectangle bounds() {
        ScreenRectangle screenRect = (new ScreenRectangle(0, 0, 0x7FFFFFFF, 0x7FFFFFFF)).transformMaxBounds(pose);
        return scissorArea != null ? scissorArea.intersection(screenRect) : screenRect;
    }
}
