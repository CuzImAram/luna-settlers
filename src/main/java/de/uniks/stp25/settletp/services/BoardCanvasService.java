package de.uniks.stp25.settletp.services;

import static de.uniks.stp25.settletp.model.enums.Resources.getHarborTexture;
import static de.uniks.stp25.settletp.util.HexTopologyUtil.BORDER_WIDTH_PX;
import static java.lang.Math.max;

import de.uniks.stp25.settletp.controller.ingame.InGameController;
import de.uniks.stp25.settletp.model.Harbor;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.enums.TileType;
import de.uniks.stp25.settletp.util.HexCoordUtil;
import de.uniks.stp25.settletp.util.HexCoordUtil.Axial;
import java.io.InputStream;
import java.util.List;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.geometry.VPos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.effect.BlurType;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javax.inject.Inject;

public class BoardCanvasService {

    // Lazy loaded tile textures
    private static final java.util.Map<TileType, Image> TILE_TEXTURES = new java.util.EnumMap<>(
        TileType.class);
    public Canvas boardCanvas;
    private Pane boardPane;
    private List<Tile> tiles;
    private List<Harbor> harbors;
    private double offsetX = 0;
    private double offsetY = 0;

    @Inject
    public BoardCanvasService() {
    }

    /* ---------------------------------------------------------------------
     *  Canvas-based tile drawing
     * ------------------------------------------------------------------ */

    private static Image textureFor(TileType type) {
        return TILE_TEXTURES.computeIfAbsent(type, t -> {
            String path = "/de/uniks/stp25/settletp/assets/map/tiles/" + t.getAssetFileName();
            InputStream in = InGameController.class.getResourceAsStream(path);
            if (in == null) {
                return null;
            }
            return new Image(in);
        });
    }

    private static double calcNumber(int number) {
        double p = Math.min(number - 1, 13 - number) / 36.0;
        double pMin = 1.0 / 36.0;
        double pMax = 5.0 / 36.0;
        return 0.5 + (p - pMin) / (pMax - pMin) * 0.5;
    }

    public void setOffset(double x, double y) {
        this.offsetX = x;
        this.offsetY = y;
    }

    public void init(Pane parent) {
        destroy();
        this.boardPane = parent;
        // Store initial data so the first redraw shows the board immediately
        updateTiles(tiles);
        updateHarbors(harbors);

        boardCanvas = new Canvas();

        // Keep canvas at the back so dynamic nodes render on top
        this.boardPane.getChildren().addFirst(boardCanvas);

        // Ensure the Canvas expands with its parent so window resizing immediately reflects
        // on the drawing surface size.
        if (this.boardPane instanceof javafx.scene.layout.VBox vbox) {
            javafx.scene.layout.VBox.setVgrow(boardCanvas, javafx.scene.layout.Priority.ALWAYS);
        } else if (this.boardPane instanceof javafx.scene.layout.HBox hbox) {
            javafx.scene.layout.HBox.setHgrow(boardCanvas, javafx.scene.layout.Priority.ALWAYS);
            javafx.scene.layout.VBox.setVgrow(boardCanvas, javafx.scene.layout.Priority.ALWAYS);
        } else if (this.boardPane instanceof javafx.scene.layout.BorderPane bp) {
            javafx.scene.layout.BorderPane.setAlignment(boardCanvas, javafx.geometry.Pos.CENTER);
        }
    }

    public void updateTiles(List<Tile> tiles) {
        this.tiles = tiles;
    }

    /* ---------------------------------------------------------------------
     *  Cached harbour assets
     * ------------------------------------------------------------------ */

    public void updateHarbors(List<Harbor> harbors) {
        this.harbors = harbors;
    }

    public void redrawCanvas(double hexSize) {
        if (tiles == null || tiles.isEmpty()) {
            return;
        }

        Bounds localBoardCanvas = this.boardCanvas.getBoundsInLocal();
        Bounds screenBoardCanvas = this.boardCanvas.localToScreen(localBoardCanvas);

        if (screenBoardCanvas == null) {
            return;
        }

        double maxXScreenBoardCanvas = screenBoardCanvas.getMaxX();
        double maxYScreenBoardCanvas = screenBoardCanvas.getMaxY();

        Bounds localBoardPane = this.boardPane.getBoundsInLocal();
        Bounds screenBoardPane = this.boardPane.localToScreen(localBoardPane);

        if (screenBoardPane == null) {
            return;
        }

        double maxXScreenBoardPane = screenBoardPane.getMaxX();
        double maxYScreenBoardPane = screenBoardPane.getMaxY();

        double xSlack = maxXScreenBoardPane - maxXScreenBoardCanvas;
        double ySlack = maxYScreenBoardPane - maxYScreenBoardCanvas;

        if (xSlack > 0) {
            this.boardCanvas.setWidth(this.boardCanvas.getWidth() + xSlack);
        }

        if (ySlack > 0) {
            this.boardCanvas.setHeight(this.boardCanvas.getHeight() + ySlack);
        }

        GraphicsContext gc = boardCanvas.getGraphicsContext2D();
        gc.clearRect(0, 0, boardCanvas.getWidth(), boardCanvas.getHeight());
        tiles.forEach(t -> {
            drawTile(t, gc, hexSize);
            drawNumber(t, gc, hexSize);
        });
        // ------------------------------------------------------------------
        // Draw harbor edges. Loading the PNG on every render pass quickly
        // exhausts the Java heap for large maps because every Image keeps its
        // pixel buffer until the next GC cycle.  Cache the decoded Image so
        // we only pay the allocation cost once per application session.
        // ------------------------------------------------------------------

        harbors.forEach(h -> h.getCorners().forEach(c -> {
            Point2D center = c.getRenderPosition(hexSize,
                new Point2D(offsetX, offsetY));
            double imgW = Harbor.EDGE_IMAGE.getWidth();
            double imgH = Harbor.EDGE_IMAGE.getHeight();
            if (imgW > 0 && imgH > 0) {
                double box = hexSize / 4;
                double scale = max(box / imgW, box / imgH);
                double drawW = imgW * scale;
                double drawH = imgH * scale;
                double drawY = center.getY() - drawH / 2;
                double drawX = center.getX() - drawW / 2;
                gc.drawImage(Harbor.EDGE_IMAGE, drawX, drawY, drawW, drawH);
            }
        }));
        harbors.forEach(h -> drawHarbor(h, gc, hexSize));
    }

    private void drawHarbor(Harbor harbor, GraphicsContext gc, double hexSize) {
        Point2D center = harbor.getRenderPosition(hexSize, new Point2D(offsetX, offsetY));
        center = new Point2D(center.getX(), center.getY() - hexSize / 4);
        // Hex corners in screen space
        Point2D[] corners = HexCoordUtil.getHexCorners(center, hexSize);

        double[] xs = new double[6];
        double[] ys = new double[6];
        for (int i = 0; i < 6; i++) {
            ys[i] = corners[i].getY();
            xs[i] = corners[i].getX();
        }

        // ---- draw textured fill --------------------------------------
        gc.setLineWidth(0);
        gc.save();
        gc.beginPath();
        gc.moveTo(xs[0], ys[0]);
        for (int i = 1; i < 6; i++) {
            gc.lineTo(xs[i], ys[i]);
        }
        gc.closePath();
        gc.clip();

        Image tex = getHarborTexture(harbor.type());
        if (tex != null) {
            double imgW = tex.getWidth();
            double imgH = tex.getHeight();
            if (imgW > 0 && imgH > 0) {
                double box = hexSize * 1.5;
                double scale = max(box / imgW, box / imgH);
                double drawW = imgW * scale;
                double drawX = center.getX() - drawW / 2;
                double drawH = imgH * scale;
                double drawY = center.getY() - drawH / 2;
                gc.drawImage(tex, drawX, drawY, drawW, drawH);
            }
        }
        gc.restore();

    }

    private void drawTile(Tile tile, GraphicsContext gc, double hexSize) {
        Point2D hexCoords = HexCoordUtil.axialToPixel(new Axial(tile.x(), tile.z()), hexSize);
        Point2D center = new Point2D(hexCoords.getX() + offsetX, hexCoords.getY() + offsetY);
        // Hex corners in screen space
        Point2D[] corners = HexCoordUtil.getHexCorners(center, hexSize);

        double[] xs = new double[6];
        double[] ys = new double[6];
        for (int i = 0; i < 6; i++) {
            xs[i] = corners[i].getX();
            ys[i] = corners[i].getY();
        }

        // ---- draw textured fill --------------------------------------
        gc.setLineWidth(BORDER_WIDTH_PX);
        gc.setStroke(Color.web("#354351"));
        gc.save();
        gc.beginPath();
        gc.moveTo(xs[0], ys[0]);
        for (int i = 1; i < 6; i++) {
            gc.lineTo(xs[i], ys[i]);
        }
        gc.closePath();
        gc.clip();

        Image tex = textureFor(tile.type());
        if (tex != null) {
            double imgW = tex.getWidth();
            double imgH = tex.getHeight();
            if (imgW > 0 && imgH > 0) {
                double box = hexSize * 2;
                double scale = max(box / imgW, box / imgH);
                double drawW = imgW * scale;
                double drawH = imgH * scale;
                double drawX = center.getX() - drawW / 2;
                double drawY = center.getY() - drawH / 2;
                gc.drawImage(tex, drawX, drawY, drawW, drawH);
            }
        }
        gc.restore();

        // stroke border
        gc.strokePolygon(xs, ys, 6);
    }

    private void drawNumber(Tile t, GraphicsContext gc, double hexSize) {
        Point2D hexCoords = HexCoordUtil.axialToPixel(new Axial(t.x(), t.z()), hexSize);
        Point2D center = new Point2D(hexCoords.getX() + offsetX, hexCoords.getY() + offsetY);
        if (t.numberToken() > 0 && t.numberToken() != 7) {
            // Draw the number token value with white fill and a thin black outline so the
            // text remains legible on every texture.  Stroke width scales with the font size.

            // Font size scales with the size of the hexagon as before, however we switch from
            // the regular BOLD weight to EXTRA_BOLD to gain a little more thickness of the
            // glyphs themselves.  Together with the now slightly thicker stroke (below) this
            // improves readability, especially for the small "2" and "12" tokens that are
            // rendered with the smallest font size.

            double scale = calcNumber(t.numberToken()) * 0.6D * hexSize;
            gc.setFont(javafx.scene.text.Font.font("Orbitron", FontWeight.BLACK, scale));
            gc.setTextAlign(TextAlignment.CENTER);
            gc.setTextBaseline(VPos.CENTER);

            /* -------------------------- Outline --------------- */
            String numStr = String.valueOf(t.numberToken());

            double outlinePx = max(scale * 0.06, 0.8); //

            gc.setFill(Color.BLACK);
            gc.setFont(Font.font("Orbitron", FontWeight.BLACK, scale));

            for (int deg = 0; deg < 360; deg += 15) { // 24 Samples
                double rad = Math.toRadians(deg);
                double dx = Math.cos(rad) * outlinePx;
                double dy = Math.sin(rad) * outlinePx;
                gc.fillText(numStr, center.getX() + dx, center.getY() + dy);
            }

            /* -------------------------- Drop-Shadow ------------------------------- */
            DropShadow ds = new DropShadow();

            double dsRadius = scale * 0.22;
            if (dsRadius < 1.5) {
                dsRadius = 1.5;
            }
            ds.setRadius(dsRadius);
            ds.setOffsetX(scale * 0.12);
            ds.setOffsetY(scale * 0.12);
            ds.setColor(Color.color(0, 0, 0, 1.0));
            ds.setBlurType(BlurType.GAUSSIAN);
            gc.setEffect(ds);

            /* -------------------------- white text --------------------------- */
            gc.setFill(Color.WHITE);
            gc.setFont(Font.font("Orbitron", FontWeight.BLACK, scale));
            gc.fillText(numStr, center.getX(), center.getY());

            gc.setEffect(null);
            gc.setLineWidth(1.0);
        }
    }

    public void destroy() {
        if (boardPane != null) {
            this.boardPane.getChildren().remove(boardCanvas);
        }
        if (boardCanvas != null) {
            this.boardCanvas.getGraphicsContext2D()
                .clearRect(0, 0, boardCanvas.getWidth(), boardCanvas.getHeight());
            this.boardCanvas = null;
        }
        this.boardPane = null;
        this.tiles = null;
        this.harbors = null;
    }

    public Canvas getBoardCanvas() {
        return boardCanvas;
    }
}
