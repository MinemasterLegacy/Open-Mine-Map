package net.mmly.openminemap.raster;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.mmly.openminemap.draw.UContext;
import net.mmly.openminemap.enums.ButtonFunction;
import net.mmly.openminemap.gui.AnchorWidget;
import net.mmly.openminemap.gui.ButtonLayer;
import net.mmly.openminemap.map.RegisterableTile;
import net.mmly.openminemap.util.TileUrl;
import net.mmly.openminemap.util.TileUrlFile;
import net.mmly.openminemap.util.nameSupplier;

import java.io.IOException;
import java.util.*;

public abstract class RasterScreen extends Screen {
    //TODO disallow modification if load failed
    public static final int ITEM_HEIGHT = 40;
    public final int BOTTOM_PADDING;
    RasterList rasterList;
    ArrayList<RasterLayerWidget> rasterWidgets = new ArrayList<>();
    ArrayList<AnchorWidget> anchorWidgets = new ArrayList<>();
    public static RasterScreen instance;
    public static LinkedList<RegisterableTile> tileRegisteringQueue = new LinkedList<>();
    public static HashMap<String, Identifier> backgroundTiles = new HashMap<>();
    protected Screen returnScreen;
    protected ButtonLayer exitButton;

    public RasterScreen(int bottomPadding, boolean updateReturnScreen) {
        super(Component.nullToEmpty(""));
        instance = this;
        this.BOTTOM_PADDING = bottomPadding;
        if (updateReturnScreen) returnScreen = Minecraft.getInstance().gui.screen();
        else returnScreen = ((RasterScreen) Minecraft.getInstance().gui.screen()).returnScreen;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().gui.setScreen(returnScreen);
    }

    private static void registerQueue() {
        for (int i = 0; i < tileRegisteringQueue.size(); i++) {
            RegisterableTile tile;
            try {
                tile = tileRegisteringQueue.getFirst();
            } catch (NoSuchElementException e) {
                return;
            }
            try {
                //System.out.println("Registering Tile: " + tile.key);
                NativeImage nImage = NativeImage.read(tile.image);
                //register new dynamic texture and store it again to be referenced later
                Identifier identifier = Identifier.fromNamespaceAndPath("openminemap-tile", tile.raster.identifierString);
                TextureResources resources = TextureProvider2d.INSTANCE.createTexture(new TextureContents(nImage, null), identifier);
                Minecraft.getInstance().getTextureManager().registerProvider(identifier, new ExternalTextureProvider(resources));
                backgroundTiles.put(tile.raster.identifierString, identifier);
                //System.out.println("New Dynamic tile");

                tile.image.close();
                nImage.close();
            } catch (IOException ignored) {

            } finally {
                tileRegisteringQueue.removeFirst();
            }

        }
    }

    public static void registerBackgroundTile(RegisterableTile tile) {
        TileUrl url = TileUrlFile.getUrlByName(tile.raster.name);
        if (url == null) return;
        try {
            NativeImage nImage = NativeImage.read(tile.image);
            Identifier identifier = Identifier.fromNamespaceAndPath("openminemap-btile", tile.raster.identifierString);
            //Identifier identifier = Identifier.of("openminemap-btile", "testimage.png");
            TextureProvider2d.INSTANCE.createTexture(new TextureContents(nImage, null), identifier);
            backgroundTiles.put(url.identifierString, identifier);

            tile.image.close();
            nImage.close();
        } catch (IOException e) {
            //TODO
        }

    }

    public static RasterScreen getInstance() {
        return instance;
    }

    public RasterLayerWidget getSelectedLayerWidget() {
        try {
            return (RasterLayerWidget) Objects.requireNonNull(rasterList.getFocused()).widget;
        } catch (NullPointerException e) {
            return null;
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (exitButton.isMouseOver(click.x(), click.y())) exitButton.onClick(click, doubled);
        return super.mouseClicked(click, doubled);
    }

    abstract void populateRasterList();

    /*
    public void purgeRasterList() {
        System.out.println("purge");
        this.remove(rasterList);
        rasterWidgets.clear();
        anchorWidgets.clear();
        rasterList = new RasterList(MinecraftClient.getInstance(), 0, 0, 0, ITEM_HEIGHT + 4);
        this.addDrawableChild(rasterList);
    }

     */

    @Override
    protected void init() {
        super.init();

        rasterList = new RasterList(Minecraft.getInstance(), 0, 0, 0, ITEM_HEIGHT + 4);
        exitButton = new ButtonLayer(ButtonFunction.EXIT);

        updateWidgetPositions();
        this.addRenderableWidget(rasterList);

        //purgeRasterList();
        populateRasterList();

        exitButton.setY(4);
        this.addRenderableWidget(exitButton);

    }

    protected void updateWidgetPositions() {
        rasterList.setWidth(width);
        rasterList.setHeight(height - BOTTOM_PADDING);
        exitButton.setX(width - exitButton.getWidth() - 4);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        UContext.setContext(context);
        updateWidgetPositions();
        registerQueue();

        super.extractRenderState(context);

    }

    protected final void addRaster(RasterLayerWidget widget) {
        rasterWidgets.add(widget);
        AnchorWidget anchor = new AnchorWidget();
        this.addRenderableWidget(widget);

        rasterList.addEntry(anchor);
        anchorWidgets.add(anchor);
        widget.setAnchor(anchor);
        anchor.setWidget(widget);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        boolean b = super.mouseReleased(click);
        for (RasterLayerWidget widget : rasterWidgets) {
            widget.releaseSlider(click.x(), click.y());
        }
        return b;
    }

}
